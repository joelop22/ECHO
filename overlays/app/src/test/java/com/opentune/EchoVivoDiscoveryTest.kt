package com.opentune

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.opentune.playback.VivoMusic
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EchoVivoDiscoveryTest {
    @Test fun nativeVivoDiscoveryFindsTheExportedPlaybackProvider() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val found = app.packageManager.queryIntentServices(Intent(VivoMusic.ACTION), PackageManager.MATCH_DEFAULT_ONLY)
        assertTrue(found.any { it.serviceInfo.name == "com.opentune.playback.PlaybackService" && it.serviceInfo.exported })
    }
}
