package com.opentune.ui

import android.app.Application
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EchoSystemMusicTest {
    private fun activity(name: String, system: Boolean = true) = ActivityInfo().apply {
        this.name = "com.android.settings.Settings\$$name"
        packageName = "com.android.settings"
        enabled = true; exported = true
        applicationInfo = ApplicationInfo().apply { enabled = true; flags = if (system) ApplicationInfo.FLAG_SYSTEM else 0 }
    }
    @Test fun detectsNativeSettingsAcrossManufacturersWithoutBrandChecks() {
        for ((name, title) in listOf("OriginIslandSettings" to "Origin Island", "NowBarSettingsActivity" to "Now bar",
            "FluidCloudSettings" to "Fluid Cloud", "DynamicIslandSettings" to "System music island")) {
            assertEquals(title, EchoSystemMusic.surface(activity(name), "", { false })?.title)
        }
    }
    @Test fun unsupportedPhonesAndThirdPartyIslandsHaveNoSetupOption() {
        assertNull(EchoSystemMusic.surface(activity("NotificationSettings"), "Notifications", { true }))
        assertNull(EchoSystemMusic.surface(activity("OriginIslandSettings", system = false), "", { true }))
    }
    @Test fun hiddenDisabledOrPrivilegedSystemPagesAreNeverOffered() {
        for (info in listOf(activity("OriginIslandSettings").apply { exported = false },
            activity("OriginIslandSettings").apply { enabled = false },
            activity("OriginIslandSettings").apply { permission = "android.permission.STATUS_BAR" })) {
            assertNull(EchoSystemMusic.surface(info, "", { false }))
        }
    }
    @Test fun localizedSystemLabelsCanIdentifyAnOtherwiseGenericActivity() {
        assertEquals("Origin Island", EchoSystemMusic.surface(activity("NotificationSettings"), "原子岛", { true })?.title)
    }
}
