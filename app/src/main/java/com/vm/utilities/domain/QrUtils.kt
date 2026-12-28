package com.vm.utilities.domain

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class ParsedUpi(
    val pa: String,
    val pn: String,
    val am: String,
    val tn: String
)

data class ParsedWifi(
    val ssid: String,
    val security: String,
    val password: String,
    val hidden: Boolean
)

object QrUtils {
    private val VPA_REGEX = Regex("^[a-zA-Z0-9.\\-_]{2,256}@[a-zA-Z]{2,64}$")
    private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val AMOUNT_REGEX = Regex("^\\d+(\\.\\d{1,2})?$")
    const val MAX_TEXT_CHARS = 1800

    fun isValidVpa(vpa: String): Boolean = VPA_REGEX.matches(vpa.trim())
    fun isValidIfsc(ifsc: String): Boolean = IFSC_REGEX.matches(ifsc.trim().uppercase(Locale.ENGLISH))

    fun isValidPositiveAmount(amount: String): Boolean {
        val clean = amount.trim()
        if (clean.isEmpty()) return true
        if (!AMOUNT_REGEX.matches(clean)) return false
        return (clean.toDoubleOrNull() ?: 0.0) > 0.0
    }

    fun urlEncode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun buildUpiString(vpa: String, name: String, amount: String, note: String): String {
        val parts = mutableListOf<String>()
        parts.add("pa=${urlEncode(vpa.trim())}")
        parts.add("pn=${urlEncode(name.trim())}")
        val cleanAmount = amount.trim()
        if (cleanAmount.isNotEmpty()) {
            val formatted = cleanAmount.toDoubleOrNull()?.let { String.format(Locale.ENGLISH, "%.2f", it) } ?: cleanAmount
            parts.add("am=${urlEncode(formatted)}")
        }
        val cleanNote = note.trim()
        if (cleanNote.isNotEmpty()) {
            parts.add("tn=${urlEncode(cleanNote)}")
        }
        parts.add("cu=INR")
        return "upi://pay?${parts.joinToString("&")}"
    }

    fun parseUpi(raw: String): ParsedUpi? {
        if (!raw.lowercase(Locale.ENGLISH).startsWith("upi://pay?")) return null
        val query = raw.substringAfter("?")
        val params = query.split("&").mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null
            else part.substring(0, idx).lowercase(Locale.ENGLISH) to
                runCatching { URLDecoder.decode(part.substring(idx + 1), "UTF-8") }.getOrDefault(part.substring(idx + 1))
        }.toMap()
        val pa = params["pa"].orEmpty()
        if (pa.isEmpty()) return null
        return ParsedUpi(
            pa = pa,
            pn = params["pn"].orEmpty(),
            am = params["am"].orEmpty(),
            tn = params["tn"].orEmpty()
        )
    }

    fun escapeWifiField(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\', ';', ',', ':', '"' -> {
                    append('\\')
                    append(ch)
                }
                else -> append(ch)
            }
        }
    }

    fun unescapeWifiField(value: String): String = buildString {
        var i = 0
        while (i < value.length) {
            if (value[i] == '\\' && i + 1 < value.length) {
                append(value[i + 1])
                i += 2
            } else {
                append(value[i])
                i++
            }
        }
    }

    fun buildWifiString(ssid: String, password: String, security: String, hidden: Boolean): String {
        val sec = when (security.uppercase(Locale.ENGLISH)) {
            "WEP" -> "WEP"
            "NONE", "NOPASS" -> "nopass"
            else -> "WPA"
        }
        val escapedSsid = escapeWifiField(ssid)
        val escapedPwd = if (sec == "nopass") "" else escapeWifiField(password)
        return "WIFI:T:$sec;S:$escapedSsid;P:$escapedPwd;H:$hidden;;"
    }

    fun parseWifi(raw: String): ParsedWifi? {
        if (!raw.startsWith("WIFI:", ignoreCase = true)) return null
        val body = raw.substring(5).removeSuffix(";;")
        val fields = mutableMapOf<String, String>()
        val token = StringBuilder()
        var escaped = false
        for (ch in body) {
            when {
                escaped -> {
                    token.append('\\').append(ch)
                    escaped = false
                }
                ch == '\\' -> escaped = true
                ch == ';' -> {
                    val s = token.toString()
                    val idx = s.indexOf(':')
                    if (idx > 0) fields[s.substring(0, idx).uppercase(Locale.ENGLISH)] = s.substring(idx + 1)
                    token.clear()
                }
                else -> token.append(ch)
            }
        }
        if (token.isNotEmpty()) {
            val s = token.toString()
            val idx = s.indexOf(':')
            if (idx > 0) fields[s.substring(0, idx).uppercase(Locale.ENGLISH)] = s.substring(idx + 1)
        }
        val ssid = unescapeWifiField(fields["S"].orEmpty())
        if (ssid.isEmpty()) return null
        return ParsedWifi(
            ssid = ssid,
            security = fields["T"].orEmpty().ifBlank { "WPA" },
            password = unescapeWifiField(fields["P"].orEmpty()),
            hidden = fields["H"].equals("true", ignoreCase = true)
        )
    }

    fun normalizePhoneDigits(countryCode: String, rawNumber: String): String? {
        val cc = countryCode.filter { it.isDigit() }
        var num = rawNumber.filter { it.isDigit() }
        if (cc.isNotEmpty() && num.startsWith(cc) && num.length > cc.length + 5) {
            num = num.removePrefix(cc)
        }
        num = num.trimStart('0')
        if (num.length !in 6..15) return null
        return "$cc$num"
    }

    fun buildWhatsAppLink(digits: String, message: String): String {
        val base = "https://wa.me/$digits"
        val cleanMsg = message.trim()
        return if (cleanMsg.isEmpty()) base else "$base?text=${urlEncode(cleanMsg)}"
    }

    fun parseContactSummary(raw: String): Triple<String, String, String> {
        var name = ""
        var phone = ""
        var email = ""
        val trimmed = raw.trim()
        if (trimmed.startsWith("MECARD:", ignoreCase = true)) {
            trimmed.substring(7).split(";").forEach { part ->
                val p = part.trim()
                when {
                    p.startsWith("N:", true) && name.isBlank() -> name = p.substring(2).replace(",", " ").trim()
                    p.startsWith("TEL:", true) && phone.isBlank() -> phone = p.substring(4).trim()
                    p.startsWith("EMAIL:", true) && email.isBlank() -> email = p.substring(6).trim()
                }
            }
        } else {
            trimmed.lines().forEach { line ->
                val l = line.trim()
                when {
                    l.startsWith("FN:", true) && name.isBlank() -> name = l.substring(3).trim()
                    l.startsWith("N:", true) && name.isBlank() -> name = l.substring(2).split(";").filter { it.isNotBlank() }.reversed().joinToString(" ").trim()
                    l.startsWith("TEL", true) && l.contains(":") && phone.isBlank() -> phone = l.substringAfter(":").trim()
                    l.startsWith("EMAIL", true) && l.contains(":") && email.isBlank() -> email = l.substringAfter(":").trim()
                }
            }
        }
        return Triple(name, phone, email)
    }

    fun parseOtpSummary(raw: String): Pair<String, String> {
        return runCatching {
            val afterScheme = raw.trim().substringAfter("://")
            val labelPart = URLDecoder.decode(afterScheme.substringAfter("/").substringBefore("?"), "UTF-8")
            val query = afterScheme.substringAfter("?", "")
            val issuerParam = query.split("&")
                .firstOrNull { it.startsWith("issuer=", true) }
                ?.substringAfter("=")
                ?.let { URLDecoder.decode(it, "UTF-8") }
                .orEmpty()
            val issuer = issuerParam.ifBlank { labelPart.substringBefore(":").trim() }
            val account = if (labelPart.contains(":")) labelPart.substringAfter(":").trim() else labelPart.trim()
            issuer to account
        }.getOrDefault("" to "")
    }

    fun parseEventTitle(raw: String): String =
        raw.lines().firstOrNull { it.trim().startsWith("SUMMARY:", true) }?.substringAfter(":")?.trim().orEmpty()

    fun detectType(raw: String): String {
        val trimmed = raw.trim()
        val lower = trimmed.lowercase(Locale.ENGLISH)
        return when {
            lower.startsWith("fido:/") -> "PASSKEY"
            lower.startsWith("otpauth://") -> "OTP"
            lower.startsWith("upi://") -> "UPI"
            lower.startsWith("wifi:") -> "WIFI"
            lower.startsWith("https://wa.me/") || lower.startsWith("http://wa.me/") || lower.startsWith("whatsapp://") -> "WHATSAPP"
            lower.startsWith("tel:") -> "PHONE"
            lower.startsWith("smsto:") || lower.startsWith("sms:") -> "SMS"
            lower.startsWith("mailto:") || lower.startsWith("matmsg:") -> "EMAIL"
            lower.startsWith("geo:") -> "GEO"
            lower.startsWith("begin:vcard") || lower.startsWith("mecard:") -> "CONTACT"
            lower.startsWith("begin:vevent") -> "EVENT"
            lower.startsWith("lpa:1$") -> "ESIM"
            lower.startsWith("https://") || lower.startsWith("http://") -> "URL"
            Regex("^[a-z][a-z0-9+.-]*://.+").matches(lower) -> "APP_URI"
            else -> "TEXT"
        }
    }

    fun isValidUrl(raw: String): Boolean {
        val lower = raw.trim().lowercase(Locale.ENGLISH)
        return (lower.startsWith("http://") || lower.startsWith("https://")) && lower.contains(".")
    }

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 640,
        ecc: ErrorCorrectionLevel = ErrorCorrectionLevel.M,
        fgColor: Int = Color.BLACK,
        bgColor: Int = Color.WHITE
    ): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ecc,
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bitmap.setPixel(x, y, if (matrix[x, y]) fgColor else bgColor)
                }
            }
            bitmap
        }.getOrNull()
    }
}
