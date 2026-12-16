package com.opentune.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EchoUpdatesTest {
    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test fun anOldUpstreamLockIsClearedAndCannotReturnOnResume() = runBlocking {
        val prefs = context.getSharedPreferences("update-lock", Context.MODE_PRIVATE)
        prefs.edit().putString("versions", "1.2.0,1.1.0,1.0.0")
            .putString("latest", "1.2.0").putLong("checkedAt", Long.MAX_VALUE).commit()
        UpdateLock.init(context)
        assertNull(UpdateLock.required.value)
        assertEquals(0, UpdateLock.behind.value)
        assertTrue(prefs.all.isEmpty())
        UpdateLock.refresh(context, force = true)
        assertNull(UpdateLock.required.value)
        assertTrue(prefs.all.isEmpty())
    }

    @Test fun rememberedOffersAndDownloadedUpstreamAPKsAreRemoved() = runBlocking {
        val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
        prefs.edit().putString("found", "1.2.0").putLong("checkedAt", Long.MAX_VALUE).commit()
        val cached = File(context.cacheDir, "updates/upstream.apk")
        cached.parentFile!!.mkdirs(); cached.writeText("old upstream download")
        UpdateCheck.init(context)
        assertNull(UpdateCheck.pending.value)
        assertFalse(cached.exists())
        assertTrue(prefs.all.isEmpty())
        assertSame(UpdateCheck.Result.NoReleases, UpdateCheck.check())
        assertNull(UpdateCheck.checkIfDue(context))
        assertSame(UpdateCheck.Result.NoReleases, UpdateCheck.checkNow(context))
    }

    @Test fun anUpstreamAPKCannotBeDownloadedOrInstalledByTheApp() = runBlocking {
        val release = UpdateCheck.Release("1.2.0", "https://github.com/justshivv/Opentune/releases", "",
            UpdateCheck.Asset("NepTune.apk", "https://github.com/justshivv/Opentune/releases/download/v1.2.0/app.apk", 1), null)
        try { Updater.download(context, release) {}; fail("Upstream download was allowed") }
        catch (expected: IOException) { assertTrue(expected.message!!.contains("ECHO")) }
        try { Updater.install(context, File(context.cacheDir, "upstream.apk")); fail("Upstream installation was allowed") }
        catch (expected: IOException) { assertTrue(expected.message!!.contains("ECHO")) }
    }
}
