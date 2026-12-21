package com.vm.utilities

import com.vm.utilities.core.update.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun formatUserFacingNotes_filtersCommitPrefixesFilesAndHashes() {
        val raw = """
            feat: add dark theme toggle (abc1234)
            fix: updated BatteryMonitorService.kt and build.gradle.kts
            Merge pull request #12
            Improved charging alarm reliability
        """.trimIndent()
        val formatted = AppUpdateChecker.formatUserFacingNotes(raw, "Fallback notes")
        assertTrue(formatted.contains("Improved charging alarm reliability"))
        assertTrue(!formatted.contains("BatteryMonitorService.kt"))
        assertTrue(!formatted.contains("build.gradle.kts"))
        assertTrue(!formatted.contains("abc1234"))
        assertTrue(!formatted.contains("Merge pull request"))
    }

    @Test
    fun formatUserFacingNotes_usesFallbackWhenNothingCleanRemains() {
        val raw = "Initial commit\nUpdated app/build.gradle.kts 1234567"
        assertEquals("Fallback notes", AppUpdateChecker.formatUserFacingNotes(raw, "Fallback notes"))
    }

    @Test
    fun parseBestUpdateFromJson_handlesKnownKeysAndPicksHighestVersionCode() {
        val json = """
            {
              "vm-utilities": { "versionCode": 2, "versionName": "1.0.1", "apkUrl": "https://example.com/v101.apk" },
              "VM-Utilities": { "versionCode": 5, "versionName": "1.2.0", "downloadUrl": "https://example.com/v120.apk", "releaseNotes": "Smoother charging alerts" }
            }
        """.trimIndent()
        val best = AppUpdateChecker.parseBestUpdateFromJson(json)
        assertNotNull(best)
        assertEquals(5L, best!!.versionCode)
        assertEquals("1.2.0", best.versionName)
        assertEquals("https://example.com/v120.apk", best.apkUrl)
    }
}
