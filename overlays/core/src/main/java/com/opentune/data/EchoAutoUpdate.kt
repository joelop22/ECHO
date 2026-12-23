package com.opentune.data

import android.app.Activity
import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.core.content.edit
import com.opentune.data.settings.AppSettings
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Update preferences are local to this installation, never account-synced. */
object EchoAutoUpdate {
    data class Options(val download: Boolean = true, val wifiOnly: Boolean = true, val installIdle: Boolean = true)
    private val _options = MutableStateFlow(Options())
    val options = _options.asStateFlow()
    private val _status = MutableStateFlow("Checks ECHO releases automatically")
    val status = _status.asStateFlow()
    private lateinit var app: Application
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foreground: Activity? = null
    private var applying = false
    private var initialized = false
    @Volatile var playbackBusy: () -> Boolean = { false }
    private fun prefs(context: Context) = context.getSharedPreferences("echo-auto-update-v1", Context.MODE_PRIVATE)

    fun init(application: Application) {
        if (initialized) return
        initialized = true; app = application
        val p = prefs(app)
        if (!p.getBoolean("migrated", false)) {
            // Older ECHO builds forced upstream updates off. Opt into ECHO's own feed once.
            AppSettings.updateUi { it.copy(checkForUpdates = true) }
            p.edit { putBoolean("migrated", true) }
        }
        _options.value = Options(p.getBoolean("download", true), p.getBoolean("wifiOnly", true), p.getBoolean("installIdle", true))
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) { foreground = activity }
            override fun onActivityPaused(activity: Activity) { if (foreground === activity) foreground = null }
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityStarted(a: Activity) = Unit
            override fun onActivityStopped(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) { if (foreground === a) foreground = null }
        })
        scope.launch {
            delay(30_000)
            var idleSince=0L
            while (isActive) {
                if (foreground != null && !applying && options.value.installIdle && AppSettings.ui.value.checkForUpdates && !musicBusy(app)) {
                    val now=android.os.SystemClock.elapsedRealtime()
                    if(idleSince==0L)idleSince=now
                    val release = UpdateCheck.pending.value?.takeUnless { app.getSharedPreferences("updates",Context.MODE_PRIVATE).getString("skipped",null)==it.version }
                    val apk = release?.apk?.let { File(app.cacheDir, "updates/${it.name}") }
                    if (now-idleSince>=30_000 && apk?.isFile == true && Updater.canInstall(app)) {
                        applying = true
                        runCatching { withContext(Dispatchers.IO) { Updater.install(app, apk) } }.onFailure { _status.value = it.message ?: "Could not install update" }
                        // Do not keep reopening a cancelled installer for this app session.
                    }
                } else idleSince=0L
                delay(30_000)
            }
        }
    }

    fun update(context: Context, change: (Options) -> Options) {
        val next = change(_options.value); _options.value = next
        prefs(context).edit { putBoolean("download", next.download); putBoolean("wifiOnly", next.wifiOnly); putBoolean("installIdle", next.installIdle) }
        UpdateCheck.schedule(context)
    }

    fun musicBusy(context: Context): Boolean = playbackBusy() || context.getSystemService(AudioManager::class.java).isMusicActive

    fun allowedNetwork(context: Context): Boolean {
        if (!options.value.wifiOnly) return true
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return !manager.isActiveNetworkMetered && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    }

    suspend fun prepare(context: Context, release: UpdateCheck.Release) {
        if (!options.value.download) { _status.value = "Update available: ${release.version}"; return }
        if (!allowedNetwork(context)) { _status.value = "Update available; waiting for Wi-Fi or unmetered Ethernet"; return }
        try {
            Updater.download(context, release) { progress -> _status.value = "Downloading ${release.version}: ${(progress * 100).toInt()}%" }
            _status.value = "${release.version} ready. Applies while idle; Android may ask for confirmation."
        } catch (cancel: CancellationException) { throw cancel }
        catch (error: Exception) { _status.value = error.message ?: "Update download failed; will retry"; throw error }
    }
}
