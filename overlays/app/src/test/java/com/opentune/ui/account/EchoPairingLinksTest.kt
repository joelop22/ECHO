package com.opentune.ui.account

import android.content.Intent
import android.net.Uri
import com.opentune.data.account.PairingCrypto
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class EchoPairingLinksTest {
    private fun fixture() = javaClass.getResource("/echo/desktop-qr.txt")!!.readText().trim()
    private fun scan(link: String) = PairingLinks.receive(Intent(Intent.ACTION_VIEW, Uri.parse(link)))

    @After fun clear() {
        PairingLinks.pendingWeb.value = null
        PairingLinks.problem.value = null
    }

    @Test fun exactDesktopQrReachesApprovalAndClearsEarlierScanErrors() {
        PairingLinks.problem.value = "An earlier error"
        assertTrue(scan(fixture()))
        assertNotNull(PairingLinks.pendingWeb.value)
        assertNull(PairingLinks.problem.value)
        assertEquals(setOf("youtube"), PairingLinks.pendingWeb.value!!.take)
    }

    @Test fun damagedQrIsReportedAsUnreadableRatherThanExpired() {
        assertTrue(scan("opentune://pair/web#not-a-complete-payload"))
        assertNull(PairingLinks.pendingWeb.value)
        assertTrue(PairingLinks.problem.value!!.contains("could not be read"))
        assertFalse(PairingLinks.problem.value!!.contains("expired"))
    }

    @Test fun newerProtocolRequestsAnUpdateInsteadOfBlamingTheCamera() {
        val text = String(PairingCrypto.decode(fixture().substringAfter('#'))).replace("w2|", "w9|")
        assertTrue(scan("opentune://pair/web#" + PairingCrypto.encode(text.toByteArray())))
        assertNull(PairingLinks.pendingWeb.value)
        assertTrue(PairingLinks.problem.value!!.contains("protocol this phone cannot read"))
    }

    @Test fun legacyInternetPcCodeStillReachesApproval() {
        val fields = String(PairingCrypto.decode(fixture().substringAfter('#'))).split('|')
        val payload = PairingCrypto.encode("w1|${System.currentTimeMillis() + 120_000}|${fields[2]}|youtube".toByteArray())
        assertTrue(scan("opentune://pair/web#" + payload))
        assertNotNull(PairingLinks.pendingWeb.value)
        assertNull(PairingLinks.problem.value)
    }

    @Test fun legacyLocalTvCodeStillReachesApproval() {
        val old = com.opentune.data.account.PairingOffer.create("192.168.1.20", 8452)
        assertTrue(scan(old.link))
        assertNotNull(PairingLinks.pending.value)
        assertNull(PairingLinks.problem.value)
        PairingLinks.dismiss()
    }
}
