package com.example.ecobank.ui.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Shared formatting helpers for currency (IDR), weight (kg), and Supabase ISO timestamps.
 */
object FormatUtils {
    private val INDONESIAN_MONTHS = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    fun formatRupiah(amount: Long): String {
        val symbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
            groupingSeparator = '.'
        }
        val formatter = DecimalFormat("#,###", symbols)
        return "Rp ${formatter.format(amount)}"
    }

    fun formatWeightKg(weightKg: Double): String {
        return String.format(Locale.US, "%.1f", weightKg)
    }

    fun formatSupabaseDate(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return "-"

        val parsedDate = parseIsoTimestamp(rawDate.trim())
        if (parsedDate != null) {
            val calendar = Calendar.getInstance(TimeZone.getDefault()).apply {
                time = parsedDate
            }
            val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val month = INDONESIAN_MONTHS.getOrElse(calendar.get(Calendar.MONTH)) { "" }
            val year = calendar.get(Calendar.YEAR)
            return "$day $month $year"
        }

        // Fallback untuk format tanggal sederhana yyyy-MM-dd
        val datePrefix = rawDate.trim().take(10)
        val parts = datePrefix.split("-")
        if (parts.size == 3) {
            val year = parts[0]
            val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
            val day = parts[2].padStart(2, '0')
            val month = INDONESIAN_MONTHS.getOrElse(monthIdx) { parts[1] }
            return "$day $month $year"
        }

        return rawDate
    }

    fun formatSupabaseDateTime(rawDate: String?): String {
        if (rawDate.isNullOrBlank()) return "-"

        val parsedDate = parseIsoTimestamp(rawDate.trim())
        if (parsedDate != null) {
            val calendar = Calendar.getInstance(TimeZone.getDefault()).apply {
                time = parsedDate
            }
            val day = calendar.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val month = INDONESIAN_MONTHS.getOrElse(calendar.get(Calendar.MONTH)) { "" }
            val year = calendar.get(Calendar.YEAR)
            val hour = calendar.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
            val minute = calendar.get(Calendar.MINUTE).toString().padStart(2, '0')
            return "$day $month $year, $hour:$minute"
        }

        return formatSupabaseDate(rawDate)
    }

    private fun parseIsoTimestamp(value: String): Date? {
        // Normalisasi pemisah spasi ke 'T', hapus fractional seconds, dan ubah offset ke RFC 822 (+0000) agar kompatibel dengan API 24+.
        var normalized = value.replace(" ", "T")
        normalized = normalized.replace(Regex("\\.\\d+"), "")
        if (normalized.endsWith("Z", ignoreCase = true)) {
            normalized = normalized.dropLast(1) + "+0000"
        } else {
            normalized = normalized.replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
            normalized = normalized.replace(Regex("([+-]\\d{2})$"), "$100")
        }

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd",
        )
        for (pattern in patterns) {
            try {
                val sdf = java.text.SimpleDateFormat(pattern, Locale.US).apply {
                    if (!pattern.endsWith("Z")) {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                }
                return sdf.parse(normalized)
            } catch (_: Exception) {
                // Coba pola berikutnya
            }
        }
        return null
    }
}
