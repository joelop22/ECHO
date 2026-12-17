package com.opentune.data.account

import org.junit.Assert.*
import org.junit.Test

class EchoInternetPairingTest {
    private val cookie = "SAPISID=echo-test; HSID=another-test"

    @Test fun computerOfferRequestsYouTubeAndConsentFiltersEverythingElse() {
        val extras = PairingExtras(youtube = cookie)
        assertEquals(setOf("youtube"), PairingExtras.kinds("youtube,unknown"))
        assertTrue(extras.only(setOf("lastfm")).isEmpty)
        assertEquals(cookie, PairingExtras.decode(extras.only(setOf("youtube")).encode()).youtube)
        assertFalse(extras.toString().contains(cookie))
        assertFalse(extras.toString().contains("echo-test"))
    }

    @Test fun malformedOrUnsignedCookiesAreDropped() {
        for (value in listOf("HSID=missing", "SAPISID=x\r\nInjected=y", "SAPISID=x\u0000", "x".repeat(16001))) {
            assertNull(PairingExtras.decode(PairingExtras(youtube = value).encode()).youtube)
        }
    }

    @Test fun youtubeCanBeSentAloneWithoutChangingOtherIntegrationPayloads() {
        val extras = PairingExtras(youtube = cookie)
        val back = PairingExtras.decode(extras.encode())
        assertEquals(setOf("youtube"), back.kinds)
        assertNull(back.discord)
        assertNull(back.lastFm)
        assertEquals(cookie, back.youtube)
    }
}
