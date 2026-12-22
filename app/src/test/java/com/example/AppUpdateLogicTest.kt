package com.example

import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.AppUpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateLogicTest {

    @Test
    fun parseManifestJson_validJson_returnsParsedInfo() {
        val json = """
            {
              "versionCode": 2,
              "versionName": "1.1.0",
              "mandatory": true,
              "minSupportedVersionCode": 2,
              "apkUrl": "https://example.com/releases/ak-studio-1.1.apk",
              "changelog": "Mejoras en voces y subtítulos.",
              "sha256": "ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789"
            }
        """.trimIndent()

        val info = AppUpdateLogic.parseManifestJson(json)
        assertNotNull(info)
        assertEquals(2, info!!.versionCode)
        assertEquals("1.1.0", info.versionName)
        assertTrue(info.mandatory)
        assertEquals(2, info.minSupportedVersionCode)
        assertEquals("https://example.com/releases/ak-studio-1.1.apk", info.apkUrl)
        assertEquals("abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789", info.sha256)
    }

    @Test
    fun parseManifestJson_invalidOrIncomplete_returnsNull() {
        assertNull(AppUpdateLogic.parseManifestJson("not json"))
        assertNull(AppUpdateLogic.parseManifestJson("""{"versionCode": 0, "versionName": "1.0"}"""))
        assertNull(AppUpdateLogic.parseManifestJson("""{"versionCode": 2, "versionName": "  "}"""))
        assertNull(AppUpdateLogic.parseManifestJson("<html>404</html>"))
    }

    @Test
    fun isValidHttpsUrl_enforcesHttpsOnly() {
        assertTrue(AppUpdateLogic.isValidHttpsUrl("https://raw.githubusercontent.com/user/repo/main/update.json"))
        assertFalse(AppUpdateLogic.isValidHttpsUrl("http://example.com/update.json"))
        assertFalse(AppUpdateLogic.isValidHttpsUrl("file:///sdcard/app.apk"))
        assertFalse(AppUpdateLogic.isValidHttpsUrl("javascript:alert(1)"))
        assertFalse(AppUpdateLogic.isValidHttpsUrl(""))
    }

    @Test
    fun resolveEffectiveManifestUrl_prefersUserOverride() {
        assertEquals(
            "https://override.example.com/update.json",
            AppUpdateLogic.resolveEffectiveManifestUrl(
                userOverride = " https://override.example.com/update.json ",
                buildConfigUrl = "https://default.example.com/update.json",
            ),
        )
        assertEquals(
            "https://default.example.com/update.json",
            AppUpdateLogic.resolveEffectiveManifestUrl(
                userOverride = "  ",
                buildConfigUrl = "https://default.example.com/update.json",
            ),
        )
    }

    @Test
    fun shouldRunAutoCheck_respectsIntervalAndUrl() {
        val url = "https://raw.githubusercontent.com/user/repo/main/update.json"
        val now = 1_000_000_000L

        assertFalse(AppUpdateLogic.shouldRunAutoCheck(0L, now, ""))
        assertFalse(AppUpdateLogic.shouldRunAutoCheck(0L, now, "http://insecure.example.com/update.json"))
        assertTrue(AppUpdateLogic.shouldRunAutoCheck(0L, now, url))
        assertFalse(AppUpdateLogic.shouldRunAutoCheck(now - 60_000L, now, url))
        assertTrue(AppUpdateLogic.shouldRunAutoCheck(now - AppUpdateLogic.AUTO_CHECK_INTERVAL_MS, now, url))
    }

    @Test
    fun shouldPromptUser_snoozesOptionalButForcesRequiredAndManual() {
        val optional = AppUpdateInfo(versionCode = 2, versionName = "1.1", mandatory = false)
        val required = AppUpdateInfo(versionCode = 2, versionName = "1.1", mandatory = true)
        val minSupported = AppUpdateInfo(versionCode = 3, versionName = "1.2", mandatory = false, minSupportedVersionCode = 2)
        val now = 1_000_000_000L

        // Same or older version never prompts
        assertFalse(AppUpdateLogic.shouldPromptUser(optional, 2, 0, 0L, now, manualCheck = false))
        assertFalse(AppUpdateLogic.shouldPromptUser(optional, 3, 0, 0L, now, manualCheck = true))

        // Optional snoozed for 24h on same versionCode
        assertFalse(AppUpdateLogic.shouldPromptUser(optional, 1, 2, now - 1_000L, now, manualCheck = false))
        // Snooze expires after 24h
        assertTrue(AppUpdateLogic.shouldPromptUser(optional, 1, 2, now - AppUpdateLogic.DISMISS_SNOOZE_MS, now, manualCheck = false))
        // Manual check overrides snooze
        assertTrue(AppUpdateLogic.shouldPromptUser(optional, 1, 2, now - 1_000L, now, manualCheck = true))
        // New versionCode overrides old snooze
        assertTrue(AppUpdateLogic.shouldPromptUser(AppUpdateInfo(3, "1.2"), 1, 2, now - 1_000L, now, manualCheck = false))

        // Required & minSupportedVersionCode always prompt
        assertTrue(AppUpdateLogic.shouldPromptUser(required, 1, 2, now - 1_000L, now, manualCheck = false))
        assertTrue(AppUpdateLogic.shouldPromptUser(minSupported, 1, 3, now - 1_000L, now, manualCheck = false))
    }

    @Test
    fun isDirectApkMagic_detectsZipHeaderAndRejectsHtml() {
        val apkHeader = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
        val htmlHeader = "<!DO".toByteArray()

        assertTrue(AppUpdateLogic.isDirectApkMagic(apkHeader))
        assertFalse(AppUpdateLogic.isDirectApkMagic(htmlHeader))
        assertFalse(AppUpdateLogic.isDirectApkMagic(byteArrayOf(0x50, 0x4B)))
    }

    @Test
    fun isValidSha256Hex_validatesLengthAndCharset() {
        assertTrue(AppUpdateLogic.isValidSha256Hex("a".repeat(64)))
        assertTrue(AppUpdateLogic.isValidSha256Hex("0123456789abcdef".repeat(4)))
        assertFalse(AppUpdateLogic.isValidSha256Hex("a".repeat(63)))
        assertFalse(AppUpdateLogic.isValidSha256Hex("g".repeat(64)))
    }

    @Test
    fun appendCacheBuster_handlesQueryParams() {
        assertEquals(
            "https://example.com/update.json?_t=12345",
            AppUpdateLogic.appendCacheBuster("https://example.com/update.json", 12345L),
        )
        assertEquals(
            "https://example.com/update.json?ref=main&_t=67890",
            AppUpdateLogic.appendCacheBuster("https://example.com/update.json?ref=main", 67890L),
        )
    }
}
