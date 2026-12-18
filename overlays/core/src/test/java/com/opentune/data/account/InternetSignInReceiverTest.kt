package com.opentune.data.account

import com.opentune.data.together.NostrEvent
import com.opentune.data.together.RoomTransport
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test

class InternetSignInReceiverTest {
    private class Hub {
        val events=MutableSharedFlow<NostrEvent>(extraBufferCapacity=64)
        var closed=0
        fun endpoint()=object:RoomTransport {
            override val events=this@Hub.events
            override val connected=MutableStateFlow(1)
            override fun start() {}
            override fun publish(event:NostrEvent):Boolean { events.tryEmit(event);return true }
            override fun close() { closed++ }
        }
    }
    @Test fun aPhone041SignsTheTvInAcrossRelaysAndReceivesAnEncryptedAnswer()=runBlocking {
        val hub=Hub()
        val tv=InternetSignInReceiver(answerEveryMs=1,transport={filter->assertFalse(filter.containsKey("since"));hub.endpoint()})
        val offer=WebShareOffer.parse(tv.link.substringAfter('#'))
        var calls=0
        val served=async(start=CoroutineStart.UNDISPATCHED) { tv.receive { cookie->assertEquals("SAPISID=fixture; HSID=fixture",cookie);calls++;true } }
        val took=WebShare.send(offer,PairingExtras(youtube="SAPISID=fixture; HSID=fixture"),transport={hub.endpoint()})
        served.await()
        assertEquals(setOf("youtube"),took)
        assertEquals(1,calls)
        assertEquals(2,hub.closed)
    }
    @Test fun anExpiredOrCancelledCodeClosesItsRelayTransport()=runBlocking {
        val hub=Hub()
        val expired=InternetSignInReceiver(lifetimeMs=25,transport={hub.endpoint()})
        try { expired.receive { fail("Expired code adopted a session");true };fail("Expected expiry") }
        catch (_:TimeoutCancellationException) {}
        assertFalse(expired.valid())
        assertEquals(1,hub.closed)
        val tv=InternetSignInReceiver(transport={hub.endpoint()})
        val job=launch(start=CoroutineStart.UNDISPATCHED) { tv.receive { fail("Cancelled code adopted a session");true } }
        job.cancelAndJoin()
        assertEquals(2,hub.closed)
    }
}
