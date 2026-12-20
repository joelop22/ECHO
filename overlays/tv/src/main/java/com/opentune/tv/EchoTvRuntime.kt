package com.opentune.tv

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import com.opentune.data.CrashLog

/** Only attached controls are retained; disposing a lazy card releases its requester. */
internal class EchoShelfFocus {
    val mounted=HashSet<FocusRequester>()
    var last:FocusRequester?=null
    fun restore():Boolean {
        val target=last?.takeIf {it in mounted} ?: return false
        // A node can detach during a lazy layout update before its disposal effect runs.
        return runCatching {target.requestFocus()}.getOrDefault(false)
    }
    fun remove(requester:FocusRequester) {
        mounted.remove(requester)
        if(last===requester) last=null
    }
}
internal val LocalEchoShelfFocus=androidx.compose.runtime.staticCompositionLocalOf<EchoShelfFocus?> {null}

/** Restore a mounted control directly, without lazy-item pinning or recycled-node hashes. */
@Composable
internal fun Modifier.echoShelfFocus(): Modifier {
    val shelf=LocalEchoShelfFocus.current
    return focusProperties {
        onEnter = {
            if(requestedFocusDirection!=FocusDirection.Enter && shelf?.restore()==true) cancelFocusChange()
        }
    }.focusGroup()
}

/** Safe to photograph: exception types and source frames, without exception messages or URLs. */
internal fun echoCrashSummary(trace: String?): String {
    if (trace.isNullOrBlank()) return "No Java crash report saved. Android may have stopped the process."
    return trace.lineSequence().map { it.trim() }.mapNotNull { line ->
        val type = line.removePrefix("Caused by: ").substringBefore(':')
        when {
            type.matches(Regex("[A-Za-z0-9_.$]+(?:Exception|Error)")) -> type
            line.matches(Regex("at [A-Za-z0-9_.$<>]+\\([A-Za-z0-9_. :+-]+\\)")) -> line
            else -> null
        }
    }.take(10).joinToString("\n").ifBlank { "A crash was recorded; its text was omitted for privacy." }
}

internal fun echoTvDiagnostics(context: Context): List<String> {
    val runtime = Runtime.getRuntime()
    val mb = 1024L * 1024
    val memory = context.getSystemService(ActivityManager::class.java)
    val exit = if (Build.VERSION.SDK_INT >= 30) runCatching {
        memory?.getHistoricalProcessExitReasons(context.packageName, 0, 1)?.firstOrNull()?.let {
            val reason = when (it.reason) {
                ApplicationExitInfo.REASON_LOW_MEMORY -> "Low memory"
                ApplicationExitInfo.REASON_ANR -> "App not responding"
                ApplicationExitInfo.REASON_CRASH -> "Java crash"
                ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native crash"
                ApplicationExitInfo.REASON_USER_REQUESTED -> "Stopped by user or system"
                ApplicationExitInfo.REASON_EXIT_SELF -> "App exited"
                else -> "System reason ${it.reason}"
            }
            "Last process exit: $reason · ${java.util.Date(it.timestamp)}"
        }
    }.getOrNull() else null
    return listOf(
        "Heap: ${(runtime.totalMemory()-runtime.freeMemory())/mb} MB used / ${runtime.maxMemory()/mb} MB limit",
        "Performance mode: ${if(EchoTvPreferences.state.value.performance) "On" else "Off"}",
        exit ?: "Last process exit: unavailable",
        "Last saved Java crash:\n${echoCrashSummary(CrashLog.last())}",
    )
}
