package com.opentune.tv

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.opentune.data.EchoAutoUpdate
import com.opentune.data.UpdateCheck
import com.opentune.data.Updater
import com.opentune.data.settings.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun EchoTvUpdates(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val options by EchoAutoUpdate.options.collectAsState()
    val ui by AppSettings.ui.collectAsState()
    val pending by UpdateCheck.pending.collectAsState()
    val status by EchoAutoUpdate.status.collectAsState()
    var message by remember { mutableStateOf("Current version: ${com.opentune.core.BuildConfig.VERSION_NAME}") }
    var busy by remember { mutableStateOf(false) }
    EchoTvSettingsPage("Updates", "Updates keep your account, library and settings.", onBack) {
        item { TvRowButton(if(busy) "Checking…" else "Check for updates", {
            if(!busy) scope.launch { busy=true
                try { message=when(val result=UpdateCheck.checkNow(context)) {
                    is UpdateCheck.Result.Newer -> "${result.release.version} is available"
                    is UpdateCheck.Result.Failed -> result.reason
                    UpdateCheck.Result.UpToDate -> "ECHO is up to date"
                    UpdateCheck.Result.NoReleases -> "No compatible release published yet"
                } } finally {busy=false}
            }
        }, Modifier.safeSides(), icon=Icons.Rounded.SystemUpdate, value=message, entryFocus=true) }
        if(pending != null) item { TvRowButton(if(busy) "Preparing…" else "Install ${pending!!.version}", {
            if(!busy) scope.launch { busy=true
                try {
                    if(!Updater.canInstall(context)) { message="Allow ECHO to install its updates, then return here.";context.startActivity(Updater.allowInstallsIntent(context)) }
                    else if(EchoAutoUpdate.musicBusy(context)) message="Pause music before installing the update"
                    else { val apk=Updater.download(context,pending!!) {message="Downloading: ${(it*100).toInt()}%"};kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {Updater.install(context,apk)};message="Handed to Android's installer" }
                } catch(cancel:CancellationException){throw cancel}
                catch(error:Exception){message=error.message?:"Update failed; try again"}
                finally {busy=false}
            }
        },Modifier.safeSides(),icon=Icons.Rounded.Download) }
        item { TvToggleRow("Automatic updates",ui.checkForUpdates,{v->AppSettings.updateUi {it.copy(checkForUpdates=v)};UpdateCheck.schedule(context)},Modifier.safeSides(),subtitle="Checks on opening and every few hours") }
        item { TvToggleRow("Download automatically",options.download,{v->EchoAutoUpdate.update(context){it.copy(download=v)}},Modifier.safeSides(),subtitle=status) }
        item { TvToggleRow("Unmetered networks only",options.wifiOnly,{v->EchoAutoUpdate.update(context){it.copy(wifiOnly=v)}},Modifier.safeSides(),subtitle="Wi-Fi or Ethernet; waits on metered connections") }
        item { TvToggleRow("Install while idle",options.installIdle,{v->EchoAutoUpdate.update(context){it.copy(installIdle=v)}},Modifier.safeSides(),subtitle="While ECHO is open and music has stopped. Android may ask for confirmation.") }
    }
}
