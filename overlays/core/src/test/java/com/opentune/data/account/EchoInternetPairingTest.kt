package com.opentune.data.account

import org.junit.Assert.*
import org.junit.Test
import java.security.interfaces.ECPublicKey
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import com.opentune.data.together.RoomTransport
import com.opentune.data.together.NostrEvent
import com.opentune.data.together.Schnorr
import kotlinx.serialization.json.*

class EchoInternetPairingTest {
    private val cookie = "SAPISID=echo-test; HSID=another-test"

    @Test fun phoneAndComputerCompleteYouTubeHandoffOverRelays() = runBlocking {
        val pc = ShareCrypto.keyPair()
        val pcPublic = ShareCrypto.raw(pc.public as ECPublicKey)
        val payload = PairingCrypto.encode("w1|${System.currentTimeMillis() + 120_000}|${PairingCrypto.encode(pcPublic)}|youtube".toByteArray())
        val offer = WebShareOffer.parse(payload)
        val events = MutableSharedFlow<NostrEvent>(extraBufferCapacity = 16)
        var received: String? = null
        var closed = false
        val relays = object : RoomTransport {
            override val events = events
            override val connected = MutableStateFlow(1)
            override fun start() {}
            override fun publish(event: NostrEvent): Boolean {
                val packet = Json.parseToJsonElement(event.content).jsonObject
                val phonePublic = PairingCrypto.decode(packet.getValue("k").jsonPrimitive.content)
                val key = ShareCrypto.sharedKey(pc.private, phonePublic, pcPublic, phonePublic)
                received = PairingExtras.decode(ShareCrypto.open(key, PairingCrypto.decode(packet.getValue("s").jsonPrimitive.content), "extras")).youtube
                val answer = ShareCrypto.seal(key, "youtube".toByteArray(), "ack")
                events.tryEmit(NostrEvent.signed(Schnorr.newPrivateKey(), WebShare.KIND, event.tags, buildJsonObject { put("a", PairingCrypto.encode(answer)) }.toString()))
                return true
            }
            override fun close() { closed = true }
        }
        assertEquals(setOf("youtube"), WebShare.send(offer, PairingExtras(youtube = cookie)) { relays })
        assertEquals(cookie, received)
        assertTrue(closed)
    }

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
