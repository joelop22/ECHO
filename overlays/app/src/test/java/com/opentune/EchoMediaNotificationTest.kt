package com.opentune

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.session.MediaSession
import androidx.media3.session.MediaNotification
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class EchoMediaNotificationTest {
    @Test fun nativeMediaTokenArtworkActionsAndPauseDismissalSurvive() {
        val context = RuntimeEnvironment.getApplication()
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("music", "Music", NotificationManager.IMPORTANCE_LOW))
        val session = MediaSession(context, "echo-test")
        try {
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val art = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
            val provider = EchoMediaNotification(context)
            for (playing in listOf(true, false)) {
                val original = Notification.Builder(context, "music")
                    .setSmallIcon(R.drawable.media3_notification_small_icon)
                    .setContentTitle("Blue Hour").setContentText("Northline").setLargeIcon(art)
                    .setContentIntent(open).setOngoing(playing)
                    .addAction(Notification.Action.Builder(null, "Pause", open).build())
                    .setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0))
                    .build()
                val made = provider.adapt(MediaNotification(42, original))
                assertEquals(42, made.notificationId)
                val n = made.notification
                assertEquals(Notification.CATEGORY_TRANSPORT, n.category)
                assertEquals(Notification.VISIBILITY_PUBLIC, n.visibility)
                assertEquals("Blue Hour", n.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
                assertEquals("Northline", n.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
                assertEquals(session.sessionToken, n.extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION))
                assertNotNull(n.getLargeIcon())
                assertEquals(open, n.contentIntent)
                assertEquals("Pause", n.actions.single().title)
                assertEquals(playing, n.flags and Notification.FLAG_ONGOING_EVENT != 0)
            }
        } finally { session.release() }
    }
}
