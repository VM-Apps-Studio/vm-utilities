package com.vm.utilities

import com.vm.utilities.core.export.CsvExporter
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvExporterTest {

    @Test
    fun escapeCell_leavesPlainTextUnchanged() {
        assertEquals("hello", CsvExporter.escapeCell("hello"))
        assertEquals("42", CsvExporter.escapeCell("42"))
        assertEquals("", CsvExporter.escapeCell(""))
    }

    @Test
    fun escapeCell_quotesCommas() {
        assertEquals("\"a,b,c\"", CsvExporter.escapeCell("a,b,c"))
    }

    @Test
    fun escapeCell_doublesAndQuotesDoubleQuotes() {
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escapeCell("say \"hi\""))
    }

    @Test
    fun escapeCell_quotesNewlines() {
        assertEquals("\"line1\nline2\"", CsvExporter.escapeCell("line1\nline2"))
    }

    @Test
    fun escapeCell_handlesCombinedSpecialCharacters() {
        assertEquals("\"a, \"\"b\"\"\nc\"", CsvExporter.escapeCell("a, \"b\"\nc"))
    }
}
