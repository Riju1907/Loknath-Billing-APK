package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {

    fun formatCurrency(amount: Double): String {
        val negative = amount < 0
        val absVal = abs(amount)
        val formatted = formatIndianNumber(absVal, decimals = 2)
        return if (negative) "-₹$formatted" else "₹$formatted"
    }

    fun formatCurrencyCompact(amount: Double): String {
        val negative = amount < 0
        val absVal = abs(amount)
        val formatted = if (absVal % 1.0 == 0.0) {
            formatIndianNumber(absVal, decimals = 0)
        } else {
            formatIndianNumber(absVal, decimals = 2)
        }
        return if (negative) "-₹$formatted" else "₹$formatted"
    }

    fun formatQty(qty: Double): String {
        return if (qty % 1.0 == 0.0) {
            qty.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
        }
    }

    private fun formatIndianNumber(value: Double, decimals: Int): String {
        val pattern = if (decimals == 0) "#0" else "#0." + "0".repeat(decimals)
        val df = DecimalFormat(pattern)
        val raw = df.format(value)
        val parts = raw.split(".")
        val intPart = parts[0]
        val decPart = if (parts.size > 1) ".${parts[1]}" else ""

        if (intPart.length <= 3) return "$intPart$decPart"

        val lastThree = intPart.substring(intPart.length - 3)
        val rest = intPart.substring(0, intPart.length - 3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$grouped,$lastThree$decPart"
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "-"
        return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(millis))
    }

    fun formatDateNumeric(millis: Long): String {
        if (millis <= 0L) return "-"
        return SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "-"
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(millis))
    }

    fun formatMonthYear(millis: Long): String {
        return SimpleDateFormat("MMM yyyy", Locale.ENGLISH).format(Date(millis))
    }

    fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfMonthMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun startOfYearMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.MONTH, Calendar.JANUARY)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun amountInWords(amount: Double): String {
        val absVal = abs(amount)
        val rupees = absVal.toLong()
        val paise = ((absVal - rupees) * 100.0).roundToLong()
        if (rupees == 0L && paise == 0L) return "Zero Rupees Only"

        val parts = mutableListOf<String>()
        if (rupees > 0L) {
            parts.add("${convertNumberIndian(rupees)} Rupees")
        }
        if (paise > 0L) {
            parts.add("${convertNumberIndian(paise)} Paise")
        }
        val prefix = if (amount < 0) "Minus " else ""
        return prefix + parts.joinToString(" and ") + " Only"
    }

    private val ones = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )
    private val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private fun convertBelowThousand(n: Int): String {
        return when {
            n == 0 -> ""
            n < 20 -> ones[n]
            n < 100 -> tens[n / 10] + if (n % 10 != 0) " ${ones[n % 10]}" else ""
            else -> "${ones[n / 100]} Hundred" + if (n % 100 != 0) " ${convertBelowThousand(n % 100)}" else ""
        }
    }

    private fun convertNumberIndian(number: Long): String {
        var n = number
        val chunks = mutableListOf<String>()

        val crore = n / 10_000_000
        if (crore > 0) {
            chunks.add("${convertNumberIndian(crore)} Crore")
            n %= 10_000_000
        }
        val lakh = (n / 100_000).toInt()
        if (lakh > 0) {
            chunks.add("${convertBelowThousand(lakh)} Lakh")
            n %= 100_000
        }
        val thousand = (n / 1_000).toInt()
        if (thousand > 0) {
            chunks.add("${convertBelowThousand(thousand)} Thousand")
            n %= 1_000
        }
        val rest = n.toInt()
        if (rest > 0) {
            chunks.add(convertBelowThousand(rest))
        }
        return chunks.joinToString(" ")
    }
}
