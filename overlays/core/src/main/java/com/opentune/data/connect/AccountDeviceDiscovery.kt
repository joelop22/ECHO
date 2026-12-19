package com.opentune.data.connect

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

/** Account discovery only. The existing Connect transport and message formats are unchanged. */
internal class AccountDeviceDiscovery(
    private val scope: CoroutineScope,
    private val current: () -> String?,
    private val fresh: () -> String,
    private val read: suspend (String) -> String?,
    private val write: suspend (String, Boolean, String) -> Unit,
    private val adopt: (String, String) -> Unit,
    private val pollMs: Long = 60_000,
    private val retryMs: Long = 2_000,
    private val settleMs: Long = 1_000,
) {
    private var owner: String? = null
    private var generation = 0L
    private var job: Job? = null
    private val serial = Mutex()
    private val _status = MutableStateFlow("Sign in to the same YouTube Music account on your devices.")
    val status = _status.asStateFlow()

    fun start(identity: String?, idle: String = "Sign in to the same YouTube Music account on your devices.") {
        if (identity == owner && job?.isActive == true) return
        generation++
        job?.cancel()
        owner = identity
        job = null
        if (identity == null) { _status.value = idle; return }
        run(identity, false)
    }

    fun refresh(push: Boolean = false) {
        val identity = owner ?: return
        generation++
        job?.cancel()
        run(identity, push)
    }

    private fun run(identity: String, push: Boolean) {
        val epoch = generation
        fun valid() = owner == identity && generation == epoch
        job = scope.launch {
            var replace = push
            var attempts = 0
            var successes = 0
            while (isActive && valid()) {
                try {
                    _status.value = "Finding your account's devices…"
                    serial.withLock {
                        withTimeout(60_000) {
                            val kept = if (replace) null else read(identity)
                            if (!valid()) return@withTimeout
                            val group = kept ?: run {
                                val candidate = if (replace) current() ?: fresh() else fresh()
                                write(candidate, replace, identity)
                                // A simultaneous first sign-in can create another account record.
                                // Re-read the canonical record rather than assuming our write won.
                                delay(settleMs)
                                if (!valid()) return@withTimeout
                                read(identity) ?: error("Account discovery is not visible yet")
                            }
                            if (!valid()) return@withTimeout
                            adopt(group, identity)
                            _status.value = "Account connected. Open ECHO on your other devices."
                        }
                    }
                    replace = false
                    attempts = 0
                    // Reconcile simultaneous first logins before the normal background poll.
                    delay(if (successes++ < 2) maxOf(settleMs * 3, retryMs) else pollMs)
                } catch (e: Exception) {
                    if (e is CancellationException && e !is kotlinx.coroutines.TimeoutCancellationException) throw e
                    if (!valid()) return@launch
                    _status.value = "Couldn't reach your account. Retrying automatically…"
                    delay(minOf(pollMs, retryMs * (1L shl minOf(attempts++, 5))))
                }
            }
        }
    }
}
