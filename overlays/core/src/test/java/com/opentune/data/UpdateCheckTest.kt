package com.opentune.data
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.After
import org.junit.Test
class UpdateCheckTest {
 private val base="https://github.com/joelop22/ECHO/releases"
 private fun release(phone:String="ECHO-0.7.1-android.apk",tv:String="ECHO-TV-0.7.1.apk",host:String=base)=Json.parseToJsonElement("""{"tag_name":"v0.7.1","html_url":"$base/tag/v0.7.1","assets":[{"name":"$phone","browser_download_url":"$host/download/v0.7.1/$phone","size":20},{"name":"$tv","browser_download_url":"$host/download/v0.7.1/$tv","size":30},{"name":"SHA256SUMS.txt","browser_download_url":"$host/download/v0.7.1/SHA256SUMS.txt","size":100}]}""").jsonObject
 @After fun reset(){UpdateCheck.television=false}
 @Test fun selectsOnlyPhonePackage(){UpdateCheck.television=false;assertEquals("ECHO-0.7.1-android.apk",UpdateCheck.parse(release(),listOf("arm64-v8a"))!!.apk!!.name)}
 @Test fun selectsOnlyTvPackage(){UpdateCheck.television=true;assertEquals("ECHO-TV-0.7.1.apk",UpdateCheck.parse(release(),listOf("armeabi-v7a"))!!.apk!!.name)}
 @Test fun refusesWrongRepoAndUpstreamPackages(){assertNull(UpdateCheck.parse(release(host="https://github.com/justshivv/Opentune/releases"),emptyList())!!.apk);assertNull(UpdateCheck.parse(release(phone="OpenTune-v0.7.1-universal.apk"),emptyList())!!.apk)}
 @Test fun redirectFallbackKeepsEdition(){assertNull(UpdateCheck.fromPage("https://github.com/justshivv/Opentune/releases/tag/v0.7.1",emptyList()));UpdateCheck.television=true;assertEquals("ECHO-TV-0.7.1.apk",UpdateCheck.fromPage("$base/tag/v0.7.1",emptyList())!!.apk!!.name)}
 @Test fun namesAndVersions(){assertEquals("0.7.1",Updater.versionOf("ECHO-0.7.1-android.apk"));assertEquals("0.7.1",Updater.versionOf("ECHO-TV-0.7.1.apk"));assertNull(Updater.versionOf("ECHO-TV-0.7.1.apk.part"));assertNull(Updater.versionOf("OpenTune-v1.2.0-universal.apk"));assertTrue(UpdateCheck.isNewer("0.7.10","0.7.9"));assertFalse(UpdateCheck.isNewer("0.7.1","0.7.1"))}
 @Test fun checksumMustNameExactFile(){val hash="a".repeat(64);assertEquals(hash,Updater.expectedSum("$hash  ECHO-TV-0.7.1.apk\n","ECHO-TV-0.7.1.apk"));assertNull(Updater.expectedSum("$hash  ECHO-TV-0.7.1.apk\n","ECHO-0.7.1-android.apk"))}
}
