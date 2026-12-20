package com.vm.utilities

import com.vm.utilities.domain.QrUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrUtilsTest {
    @Test
    fun buildUpiString_matchesExactSpec() {
        val out = QrUtils.buildUpiString("name@bank", "Test User", "120.50", "")
        assertEquals("upi://pay?pa=name%40bank&pn=Test%20User&am=120.50&cu=INR", out)
    }

    @Test
    fun validators_acceptValidAndRejectInvalid() {
        assertTrue(QrUtils.isValidVpa("rajesh.sharma@okaxis"))
        assertFalse(QrUtils.isValidVpa("invalid-vpa"))
        assertTrue(QrUtils.isValidIfsc("SBIN0001234"))
        assertFalse(QrUtils.isValidIfsc("SBIN1001234"))
    }

    @Test
    fun wifiEscaping_roundTripsSpecialChars() {
        val encoded = QrUtils.buildWifiString("My;Home:Net", "a;b:c\\d", "WPA", true)
        val parsed = QrUtils.parseWifi(encoded)
        assertNotNull(parsed)
        assertEquals("My;Home:Net", parsed!!.ssid)
        assertEquals("a;b:c\\d", parsed.password)
        assertTrue(parsed.hidden)
    }

    @Test
    fun phoneNormalization_handlesFormatsAndRejectsBadLength() {
        assertEquals("919876543210", QrUtils.normalizePhoneDigits("+91", "+91 98765 43210"))
        assertEquals("919876543210", QrUtils.normalizePhoneDigits("+91", "098765-43210"))
        assertNull(QrUtils.normalizePhoneDigits("+91", "12345"))
    }
}
