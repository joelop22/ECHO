package com.opentune.playback

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class VivoMusicTest {
    @Test fun vivoDiscoveryGetsARealLegacyBrowserBinder() {
        val controller = Robolectric.buildService(TestService::class.java).create()
        val service = controller.get()
        try {
            val request = Intent(VivoMusic.ACTION).setComponent(ComponentName(service, TestService::class.java)).putExtra("test", "keep")
            val normal = VivoMusic.bindingIntent(request)!!
            assertEquals(VivoMusic.ACTION, request.action)
            assertEquals(VivoMusic.LEGACY_BROWSER, normal.action)
            assertEquals(request.component, normal.component)
            assertEquals("keep", normal.getStringExtra("test"))
            assertNotNull(service.onBind(request))
            assertNull(service.onBind(Intent("not.a.media.service")))
        } finally { controller.destroy() }
    }

    @Test fun standardMediaBindingAndMetadataArePreserved() {
        val intent = Intent(VivoMusic.LEGACY_BROWSER)
        assertSame(intent, VivoMusic.bindingIntent(intent))
        assertNull(VivoMusic.bindingIntent(null))
        val old = Bundle().apply { putString("albumId", "existing"); putBoolean("explicit", true) }
        val extras = VivoMusic.metadataExtras(old)
        assertEquals("existing", extras.getString("albumId"))
        assertTrue(extras.getBoolean("explicit"))
        assertFalse(old.containsKey(VivoMusic.SUPPORT_EVENT))
        assertEquals(23L, extras.getLong(VivoMusic.SUPPORT_EVENT))
    }

    class TestService : MediaLibraryService() {
        private val player = object : SimpleBasePlayer(Looper.getMainLooper()) {
            override fun getState(): State = State.Builder()
                .setAvailableCommands(Player.Commands.Builder().addAllCommands().build()).build()
            override fun handleRelease(): com.google.common.util.concurrent.ListenableFuture<*> =
                com.google.common.util.concurrent.Futures.immediateVoidFuture()
        }
        private var session: MediaLibrarySession? = null
        override fun onCreate() {
            super.onCreate()
            session = MediaLibrarySession.Builder(this, player, object : MediaLibrarySession.Callback {}).build()
        }
        override fun onBind(intent: Intent?): IBinder? = super.onBind(VivoMusic.bindingIntent(intent))
        override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session
        override fun onDestroy() { session?.let { removeSession(it); it.release() }; player.release(); super.onDestroy() }
    }
}
