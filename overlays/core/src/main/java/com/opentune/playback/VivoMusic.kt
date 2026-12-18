package com.opentune.playback

import android.content.Intent
import android.os.Bundle

/** Origin Player's discoverable provider, carried by the existing Media3 session.
 * OEM admission/selection is separate; declaring this service cannot grant it.
 * Only basic controls are advertised: no placeholder lyrics/library/like buttons. */
object VivoMusic {
    const val ACTION = "com.vivo.musicwidgetmix.support.service"
    const val LEGACY_BROWSER = "android.media.browse.MediaBrowserService"
    const val SUPPORT_EVENT = "vivomusicmix.media.metadata.support_event"
    const val BASIC_CONTROLS = 23L // play (1), previous (2), next (4), seek (16)

    fun bindingIntent(intent: Intent?): Intent? =
        if (intent?.action == ACTION) Intent(intent).setAction(LEGACY_BROWSER) else intent

    fun metadataExtras(original: Bundle?): Bundle = Bundle(original ?: Bundle()).apply {
        putLong(SUPPORT_EVENT, BASIC_CONTROLS)
    }
}
