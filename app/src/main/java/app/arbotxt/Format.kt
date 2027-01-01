package app.arbotxt

import android.icu.lang.UCharacter
import android.icu.lang.UProperty
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

const val UNKNOWN_SIZE = -1L

class Format {
    private val zone = ZoneId.systemDefault()
    private val dates = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    fun date(millis: Long): String {
        if (millis <= 0) return ""
        return Instant.ofEpochMilli(millis).atZone(zone).format(dates)
    }

    fun size(bytes: Long): String {
        if (bytes < 0) return ""
        if (bytes < 1024) return "$bytes o"
        var value = bytes / 1024.0
        var unit = 0
        while (value >= 1023.95 && unit < UNITS.lastIndex) {
            value /= 1024
            unit++
        }
        val tenths = Math.round(value * 10)
        return "${tenths / 10},${tenths % 10} ${UNITS[unit]}"
    }

    fun number(value: Long): String {
        val digits = value.toString()
        return buildString {
            digits.forEachIndexed { i, digit ->
                if (i > 0 && (digits.length - i) % 3 == 0) append(' ')
                append(digit)
            }
        }
    }

    fun percent(part: Long, total: Long): String {
        if (part < 0 || total <= 0) return ""
        val tenths = Math.round(part * 1000.0 / total)
        return "${tenths / 10},${tenths % 10} %"
    }

    fun type(name: String, isDir: Boolean): String {
        if (isDir) return "Dossier"
        val dot = name.lastIndexOf('.')
        val extension = if (dot > 0) name.substring(dot + 1) else ""
        val valid = extension.length in 1..TYPE_WIDTH && extension.all { it.isLetterOrDigit() }
        return if (valid) extension.uppercase() else "Fichier"
    }

    fun width(text: String): Int {
        var width = 0
        var i = 0
        while (i < text.length) {
            val code = text.codePointAt(i)
            i += Character.charCount(code)
            width += if (code < 0x300) 1 else width(code)
        }
        return width
    }

    private fun width(code: Int): Int {
        when (Character.getType(code).toByte()) {
            Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.FORMAT -> return 0
        }
        return when (UCharacter.getIntPropertyValue(code, UProperty.EAST_ASIAN_WIDTH)) {
            UCharacter.EastAsianWidth.WIDE, UCharacter.EastAsianWidth.FULLWIDTH -> 2
            else -> 1
        }
    }

    companion object {
        const val DATE_WIDTH = 16
        const val SIZE_WIDTH = 9
        const val PERCENT_WIDTH = 7
        const val TYPE_WIDTH = 10
        private val UNITS = arrayOf("Ko", "Mo", "Go", "To")
    }
}
