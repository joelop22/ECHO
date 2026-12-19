package com.opentune.data.connect

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],application=Application::class)
class EchoAccountDevicesTest {
    @Test fun migrationEnablesAccountDiscoveryBackgroundControlAndRemotePicksOnce() {
        val app=ApplicationProvider.getApplicationContext<Application>()
        val p=app.getSharedPreferences("connect",0)
        p.edit().clear().putBoolean("account_consent",false).putBoolean("send_picks",false).commit()
        Connect.init(app)
        assertEquals(true,Connect.accountSync.value)
        assertTrue(Connect.sendPicks.value)
        assertTrue(Connect.keepInBackground.value)
        Connect.setAccountSync(false)
        Connect.init(app)
        assertEquals(false,Connect.accountSync.value)
        assertTrue(p.getBoolean("echo_account_devices_v1",false))
    }
    @Test fun canonicalRecordDoesNotDependOnLibraryOrderOrLegacyTitle() {
        val a=com.opentune.data.model.ShelfItem("OpenTune Connect","",null,null,"VLPL_A")
        val b=com.opentune.data.model.ShelfItem("ECHO Connect","",null,null,"PL_B")
        assertEquals(a,ConnectAccountSync.pick(listOf(b,a)))
        assertEquals(a,ConnectAccountSync.pick(listOf(a,b)))
    }
}
