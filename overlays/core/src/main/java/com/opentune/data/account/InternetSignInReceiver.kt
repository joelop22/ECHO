package com.opentune.data.account

import com.opentune.data.together.NostrEvent
import com.opentune.data.together.RelayPool
import com.opentune.data.together.RoomTransport
import com.opentune.data.together.Schnorr
import com.opentune.data.together.Together
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import java.security.interfaces.ECPublicKey
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.*

/** The TV's private half of the same internet handoff as ECHO desktop.
 * Only the public key enters the QR; only an approved phone session is adopted. */
class InternetSignInReceiver internal constructor(
    private val lifetimeMs: Long = 120_000,
    private val answerEveryMs: Long = 250,
    private val transport: (JsonObject) -> RoomTransport,
) {
    constructor() : this(transport = { RelayPool(Together.RELAYS, it) })

    private val mine = ShareCrypto.keyPair()
    private val publicKey = ShareCrypto.raw(mine.public as ECPublicKey)
    private val encodedKey = PairingCrypto.encode(publicKey)
    private val tag = MessageDigest.getInstance("SHA-256").digest("opentune/share/$encodedKey".toByteArray(UTF_8))
        .joinToString("") { "%02x".format(it) }.take(32)
    private val deadline = System.nanoTime() / 1_000_000 + lifetimeMs
    private val started = AtomicBoolean(false)
    val link = "opentune://pair/web#" + PairingCrypto.encode("w2|${lifetimeMs.coerceIn(1_000, 120_000)}|$encodedKey|youtube".toByteArray(UTF_8))

    class Rejected : Exception("The account session was not accepted")
    fun valid(): Boolean = System.nanoTime() / 1_000_000 < deadline

    suspend fun receive(adopt: suspend (String) -> Boolean) {
        check(started.compareAndSet(false, true))
        val filter = buildJsonObject {
            put("kinds", JsonArray(listOf(JsonPrimitive(WebShare.KIND))))
            put("#t", JsonArray(listOf(JsonPrimitive(tag))))
        }
        val pool = transport(filter)
        var shared: ByteArray? = null
        try {
            pool.start()
            val candidate = withTimeout((deadline - System.nanoTime() / 1_000_000).coerceAtLeast(1)) {
                pool.events.mapNotNull { event ->
                    if (event.kind != WebShare.KIND || event.content.length > 48_000 || event.tags.none { it.size == 2 && it[0] == "t" && it[1] == tag }) return@mapNotNull null
                    runCatching {
                        val packet = Json.parseToJsonElement(event.content).jsonObject
                        val phone = PairingCrypto.decode(packet.getValue("k").jsonPrimitive.content)
                        val key = ShareCrypto.sharedKey(mine.private, phone, publicKey, phone)
                        try {
                            val plain = ShareCrypto.open(key, PairingCrypto.decode(packet.getValue("s").jsonPrimitive.content), "extras")
                            val cookie = try { PairingExtras.decode(plain).only(setOf(PairingExtras.YOUTUBE)).youtube } finally { plain.fill(0) }
                            if (cookie == null) { key.fill(0); null } else cookie to key
                        } catch (e: Exception) { key.fill(0); throw e }
                    }.getOrNull()
                }.first()
            }
            shared = candidate.second
            if (!valid() || !adopt(candidate.first)) throw Rejected()
            val answer = ShareCrypto.seal(candidate.second, "youtube".toByteArray(UTF_8), "ack")
            val event = NostrEvent.signed(Schnorr.newPrivateKey(), WebShare.KIND, listOf(listOf("t", tag)), buildJsonObject { put("a", PairingCrypto.encode(answer)) }.toString())
            // Keep the transport open briefly so the phone can hear the answer.
            repeat(5) { pool.publish(event); if (it < 4) delay(answerEveryMs) }
        } finally {
            shared?.fill(0)
            pool.close()
        }
    }
}
