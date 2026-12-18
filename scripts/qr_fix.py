"""Clock-independent desktop QR offers and specific Android validation errors."""
from pathlib import Path
import sys,shutil
root=Path(sys.argv[1])
p=root/'core/src/main/java/com/opentune/data/account/WebShare.kt';s=p.read_text();a=s.index('class WebShareOffer private constructor');b=s.index('\n/**',a)
s=s[:a]+'''class WebShareOffer private constructor(
    val expires: Long,
    internal val publicKey: ByteArray,
    val take: Set<String>,
    private val deadline: Long,
    private val elapsed: () -> Long,
) {
    val tag: String get() = MessageDigest.getInstance("SHA-256")
        .digest("opentune/share/${PairingCrypto.encode(publicKey)}".toByteArray(UTF_8)).toHex().take(32)

    /** Only elapsed time controls a scanned offer; adjusting the clock cannot revive it. */
    fun valid(): Boolean = elapsed() < deadline

    class Expired : IllegalArgumentException()
    class ClockMismatch : IllegalArgumentException()
    class Unsupported : IllegalArgumentException()
    class NoSupportedAccount : IllegalArgumentException()

    companion object {
        private const val TTL = 120_000L
        private const val LEGACY_SKEW = 300_000L
        fun parse(
            payload: String,
            now: Long = System.currentTimeMillis(),
            elapsed: () -> Long = { System.nanoTime() / 1_000_000 },
        ): WebShareOffer {
            require(payload.length in 40..512)
            val fields = String(PairingCrypto.decode(payload), UTF_8).split('|')
            require(fields.size == 4)
            val life = when (fields[0]) {
                // Older desktops use UTC. Allow ordinary clock drift, but let
                // that desktop enforce its own two-minute private-key lifetime.
                "w1" -> {
                    val remaining = fields[1].toLong() - now
                    if (remaining <= 0) throw Expired()
                    if (remaining > TTL + LEGACY_SKEW) throw ClockMismatch()
                    remaining.coerceAtMost(TTL)
                }
                // v2 contains a bounded duration, never a foreign clock value.
                "w2" -> fields[1].toLong().also { require(it in 1_000..TTL) }
                else -> throw Unsupported()
            }
            val key = PairingCrypto.decode(fields[2])
            ShareCrypto.publicKey(key)
            val take = PairingExtras.kinds(fields[3])
            if (take.isEmpty()) throw NoSupportedAccount()
            return WebShareOffer(now + life, key, take, elapsed() + life, elapsed)
        }
    }
}
''' + s[b:];p.write_text(s)
p=root/'app/src/main/java/com/opentune/ui/account/PairingDialogs.kt';s=p.read_text();old='''            val offer = runCatching { WebShareOffer.parse(uri.fragment.orEmpty()) }.getOrNull()
            if (offer != null && synchronized(doneWeb) { offer.tag in doneWeb }) return true
            pendingWeb.value = offer
            if (offer == null) problem.value = WebSignIn.EXPIRED''';new='''            val parsed = runCatching { WebShareOffer.parse(uri.fragment.orEmpty().trim()) }
            val offer = parsed.getOrNull()
            if (offer != null && synchronized(doneWeb) { offer.tag in doneWeb }) return true
            pendingWeb.value = offer
            problem.value = if (offer != null) null else when (parsed.exceptionOrNull()) {
                is WebShareOffer.Expired -> "This code expired. Create a fresh code on the computer or TV and scan it again. Matching ECHO app versions are not required."
                is WebShareOffer.ClockMismatch -> "This older code uses a different clock. Check the date and time on the computer, then create a fresh code. Matching ECHO app versions are not required."
                is WebShareOffer.Unsupported, is WebShareOffer.NoSupportedAccount -> "This code uses a sign-in protocol this phone cannot read. Update ECHO on this phone, then rescan. The other device does not need the same app version."
                else -> "The sign-in code could not be read. Make the whole QR visible on the computer or TV and scan it again."
            }''';assert old in s;s=s.replace(old,new);p.write_text(s)
p=root/'app/src/main/java/com/opentune/ui/account/WebSignIn.kt';s=p.read_text();s=s.replace('That code from the web player has run out or didn\'t scan whole. Make a new one there and scan it again.', 'This sign-in code expired. Create a new code on the computer, then scan it again.')
p.write_text(s)
# Keep the existing sheet tests aligned with ECHO's actual displayed wording.
p=root/'app/src/test/java/com/opentune/ui/account/WebSignInTest.kt';s=p.read_text().replace('The web player is signed in to Discord.', 'ECHO is signed in to Discord.').replace('Sign in the web player', 'Sign in to ECHO');p.write_text(s)
fixture=root/'core/src/test/resources/echo/desktop-qr.txt'
target=root/'app/src/test/resources/echo/desktop-qr.txt';target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(fixture,target)
print('Clock-independent QR offers, monotonic expiry and specific scan errors applied')
