package com.vm.utilities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class StringResourcesTest {

    private val allowedLatinOnlyHiKeys = setOf(
        "app_name",
        "qr_type_whatsapp",
        "settings_lang_en",
        "settings_lang_hi"
    )

    private fun parseStrings(path: String): Map<String, String> {
        val file = listOf(
            File(path),
            File("app/$path"),
            File("../app/$path")
        ).firstOrNull { it.exists() } ?: error("Cannot find $path from ${File(".").absolutePath}")

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val map = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val el = nodes.item(i)
            val name = el.attributes.getNamedItem("name").nodeValue
            map[name] = el.textContent ?: ""
        }
        return map
    }

    @Test
    fun englishAndHindiHaveExactKeyParity() {
        val en = parseStrings("src/main/res/values/strings.xml")
        val hi = parseStrings("src/main/res/values-hi/strings.xml")
        val missingInHi = en.keys - hi.keys
        val extraInHi = hi.keys - en.keys
        assertTrue("Missing in values-hi: $missingInHi", missingInHi.isEmpty())
        assertTrue("Extra in values-hi: $extraInHi", extraInHi.isEmpty())
    }

    @Test
    fun formatSpecifiersMatchAcrossLanguages() {
        val en = parseStrings("src/main/res/values/strings.xml")
        val hi = parseStrings("src/main/res/values-hi/strings.xml")
        val specRegex = Regex("""%(?:\d+\$)?[sdfx]""")
        val mismatches = mutableListOf<String>()
        for (k in en.keys.intersect(hi.keys)) {
            val sEn = specRegex.findAll(en[k].orEmpty()).map { it.value }.sorted().toList()
            val sHi = specRegex.findAll(hi[k].orEmpty()).map { it.value }.sorted().toList()
            if (sEn != sHi) {
                mismatches.add("$k: EN=$sEn vs HI=$sHi")
            }
        }
        assertTrue("Format specifier mismatches: $mismatches", mismatches.isEmpty())
    }

    @Test
    fun hindiStringsUseDevanagariScript() {
        val hi = parseStrings("src/main/res/values-hi/strings.xml")
        val devRegex = Regex("""[\u0900-\u097F]""")
        val latinWordRegex = Regex("""[A-Za-z]{4,}""")
        val violations = hi.entries
            .filter { (k, v) ->
                k !in allowedLatinOnlyHiKeys && !devRegex.containsMatchIn(v) && latinWordRegex.containsMatchIn(v)
            }
            .map { "${it.key}=${it.value}" }
        assertTrue("Untranslated Hindi strings: $violations", violations.isEmpty())
    }

    @Test
    fun noUnescapedSingleQuotesInStringResources() {
        val bad = mutableListOf<String>()
        for (path in listOf("src/main/res/values/strings.xml", "src/main/res/values-hi/strings.xml")) {
            val map = parseStrings(path)
            for ((k, v) in map) {
                if (Regex("""(?<!\\)'""").containsMatchIn(v)) {
                    bad.add("$path:$k -> $v")
                }
            }
        }
        assertEquals("Unescaped apostrophes found: $bad", emptyList<String>(), bad)
    }
}
