package com.opentune

import android.app.Notification
import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList

/** Keep the platform MediaStyle/token/actions intact for OEM music surfaces.
 * Origin Island, Now bar and other system players own their display and permissions;
 * there is deliberately no second notification or draw-over-other-apps service. */
@UnstableApi
class EchoMediaNotification(private val context: Context) : MediaNotification.Provider {
    private val base = DefaultMediaNotificationProvider(context).apply {
        setSmallIcon(R.drawable.media3_notification_small_icon)
    }

    override fun createNotification(
        mediaSession: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification = adapt(base.createNotification(
        mediaSession, mediaButtonPreferences, actionFactory,
        object : MediaNotification.Provider.Callback {
            override fun onNotificationChanged(notification: MediaNotification) {
                onNotificationChangedCallback.onNotificationChanged(adapt(notification))
            }
        },
    ))

    internal fun adapt(made: MediaNotification): MediaNotification = MediaNotification(
        made.notificationId,
        NotificationCompat.Builder(context, made.notification)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .build(),
    )

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo = base.notificationChannelInfo
    override fun handleCustomCommand(session: MediaSession, action: String, extras: Bundle): Boolean =
        base.handleCustomCommand(session, action, extras)
}
