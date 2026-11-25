package com.example.util

import java.text.DecimalFormat
import java.util.Locale
import kotlin.math.roundToLong

object IndianRupeeWords {
    private val units = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )

    private val tens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    fun toWords(amount: Double): String {
        if (amount <= 0.0) return "Zero Rupees only"
        val roundedPaiseTotal = (amount * 100.0).roundToLong()
        val rupees = roundedPaiseTotal / 100L
        val paise = (roundedPaiseTotal % 100L).toInt()

        val rupeePart = if (rupees == 0L) "Zero" else convertIndianNumber(rupees)
        return if (paise > 0) {
            val paisePart = convertBelowThousand(paise)
            "$rupeePart Rupees and $paisePart Paise only"
        } else {
            "$rupeePart Rupees only"
        }
    }

    private fun convertIndianNumber(number: Long): String {
        if (number == 0L) return ""
        var n = number
        val parts = mutableListOf<String>()

        val crore = n / 10_000_000L
        n %= 10_000_000L
        if (crore > 0) {
            parts.add("${convertIndianNumber(crore)} Crore")
        }

        val lakh = (n / 100_000L).toInt()
        n %= 100_000L
        if (lakh > 0) {
            parts.add("${convertBelowThousand(lakh)} Lakh")
        }

        val thousand = (n / 1_000L).toInt()
        n %= 1_000L
        if (thousand > 0) {
            parts.add("${convertBelowThousand(thousand)} Thousand")
        }

        val remainder = n.toInt()
        if (remainder > 0) {
            parts.add(convertBelowThousand(remainder))
        }

        return parts.joinToString(" ").replace(Regex("\\s+"), " ").trim()
    }

    private fun convertBelowThousand(num: Int): String {
        if (num == 0) return ""
        val hundred = num / 100
        val rest = num % 100
        val sb = StringBuilder()
        if (hundred > 0) {
            sb.append(units[hundred]).append(" Hundred")
            if (rest > 0) {
                sb.append(" and ")
            }
        }
        if (rest > 0) {
            if (rest < 20) {
                sb.append(units[rest])
            } else {
                sb.append(tens[rest / 10])
                if (rest % 10 > 0) {
                    sb.append(" ").append(units[rest % 10])
                }
            }
        }
        return sb.toString().trim()
    }
}

object CurrencyFormatter {
    private val twoDecimalFormat = DecimalFormat("#,##,##0.00")

    fun formatRupees(amount: Double): String {
        return "₹ ${formatIndianNumber(amount)}"
    }

    fun formatIndianNumber(amount: Double): String {
        val negative = amount < 0
        val absVal = kotlin.math.abs(amount)
        val formattedFixed = String.format(Locale.US, "%.2f", absVal)
        val parts = formattedFixed.split(".")
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }

        val formattedInt = if (intPart.length <= 3) {
            intPart
        } else {
            val lastThree = intPart.substring(intPart.length - 3)
            val rest = intPart.substring(0, intPart.length - 3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRest,$lastThree"
        }
        val sign = if (negative) "-" else ""
        return "$sign$formattedInt.$decPart"
    }
}
