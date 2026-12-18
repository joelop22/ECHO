package com.opentune.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.opentune.ui.theme.AppIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** No Android API reports whether an OEM will promote a particular music app.
 * Discover an actual accessible system settings entry instead of guessing from
 * the manufacturer or asking for overlay/accessibility permissions. MediaSession
 * integration itself is automatic on every phone, including unknown future ROMs. */
internal object EchoSystemMusic {
    data class Surface(val title: String, val component: ComponentName, val vivo: Boolean = false)
    private val markers = listOf("originisland", "atomicisland", "atomisland", "musiccapsule",
        "notificationcapsule", "supercapsule", "nowbar", "fluidcloud", "liveisland", "dynamicisland",
        "livealerts", "原子岛", "流体云", "实况窗")

    internal fun surface(info: ActivityInfo, label: String, hasPermission: (String) -> Boolean): Surface? {
        if (!info.enabled || !info.exported || !info.applicationInfo.enabled) return null
        if (info.applicationInfo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0) return null
        if (info.permission?.let { !hasPermission(it) } == true) return null
        val key = (info.name + " " + label).lowercase().filter { it.isLetterOrDigit() }
        if (markers.none { it in key }) return null
        val title = when {
            "nowbar" in key -> "Now bar"
            "originisland" in key || "atomicisland" in key || "atomisland" in key || "原子岛" in key -> "Origin Island"
            "fluidcloud" in key || "流体云" in key -> "Fluid Cloud"
            else -> "System music island"
        }
        return Surface(title, ComponentName(info.packageName, info.name))
    }

    @Suppress("DEPRECATION")
    fun find(context: Context): Surface? {
        val pm = context.packageManager
        val vivo = runCatching { pm.getApplicationInfo("com.vivo.musicwidgetmix", 0) }.getOrNull()
        if (vivo != null && vivo.enabled && vivo.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0) {
            val entry = pm.getLaunchIntentForPackage("com.vivo.musicwidgetmix")?.component
                ?: Intent(Settings.ACTION_SETTINGS).resolveActivity(pm)
            if (entry != null) return Surface("Origin Island setup", entry, vivo = true)
        }
        val packages = listOfNotNull(Intent(Settings.ACTION_SETTINGS).resolveActivity(pm)?.packageName,
            "com.android.settings", "com.vivo.settings", "com.oplus.notification", "com.coloros.notification")
        return packages.distinct().asSequence().flatMap { pkg ->
            runCatching { pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES).activities?.asSequence() ?: emptySequence() }
                .getOrDefault(emptySequence())
        }.mapNotNull { info -> surface(info, runCatching { info.loadLabel(pm).toString() }.getOrDefault("")) {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        } }.firstOrNull()
    }

    fun open(context: Context, surface: Surface): Boolean = runCatching {
        context.startActivity(Intent().setComponent(surface.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess
}

@Composable
internal fun EchoSystemMusicOption() {
    val context = LocalContext.current
    val surface by produceState<EchoSystemMusic.Surface?>(null, context) {
        value = withContext(Dispatchers.IO) { EchoSystemMusic.find(context) }
    }
    surface?.let { target ->
        var unavailable by remember { mutableStateOf(false) }
        var guide by remember { mutableStateOf(false) }
        Column {
            EchoLine(target.title, AppIcons.MusicNote,
                if (unavailable) "Open your phone's system settings to enable music controls."
                else if (target.vivo) "Choose ECHO in Origin Player's audio sources. Some firmware needs one-time computer setup."
                else "Enable music in your phone's island settings. ECHO shares artwork, track details and playback controls.",
                onClick = { if (target.vivo) guide = true else unavailable = !EchoSystemMusic.open(context, target) })
            EchoDivider()
        }
        if (guide) AlertDialog(onDismissRequest = { guide = false }, title = { Text("Origin Island setup") },
            text = { Text("Open Origin Player and find Audio sources or All apps. Enable ECHO, play a song in ECHO, then return to the home screen.\n\nIf ECHO is missing from that list, this firmware controls which apps may appear. Use ECHO's one-time Windows setup to check and add it. Registration alone cannot confirm that the island is displaying.") },
            confirmButton = { TextButton({ unavailable = !EchoSystemMusic.open(context, target); guide = false }) { Text("Open system settings") } },
            dismissButton = { TextButton({ guide = false }) { Text("Done") } })
    }
}
