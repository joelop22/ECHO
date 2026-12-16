package com.opentune.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** ECHO has its own version history. Upstream versions must never block playback. */
object UpdateLock {
    const val MAX_BEHIND = 2
    private val mutableRequired = MutableStateFlow<UpdateCheck.Release?>(null)
    val required: StateFlow<UpdateCheck.Release?> = mutableRequired.asStateFlow()
    private val mutableBehind = MutableStateFlow(0)
    val behind: StateFlow<Int> = mutableBehind.asStateFlow()

    // Retained for source compatibility; it does not decide whether ECHO may open.
    internal fun behind(published: List<String>, current: String): Int =
        published.distinct().count { UpdateCheck.isNewer(it, current) }

    fun init(context: Context) {
        context.getSharedPreferences("update-lock", Context.MODE_PRIVATE).edit().clear().apply()
        mutableRequired.value = null
        mutableBehind.value = 0
    }

    suspend fun refresh(context: Context, force: Boolean = false) { init(context) }
}
