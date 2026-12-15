package io.github.turhe123.tipbillsplit

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** The numbers shown in the results card. */
data class Split(
    val tip: BigDecimal,
    val total: BigDecimal,
    val each: BigDecimal,
    val tipEach: BigDecimal,
    /** Extra money added by rounding every share up, or null when rounding is off or adds nothing. */
    val rounding: BigDecimal?,
    /** What the last person pays when the total does not divide evenly, otherwise null. */
    val lastPays: BigDecimal?,
)

object BillMath {
    const val MIN_PEOPLE = 1
    const val MAX_PEOPLE = 50
    val MAX_BILL: BigDecimal = BigDecimal(1_000_000)
    val MAX_TIP: BigDecimal = BigDecimal(100)

    private val NUMBER = Regex("^[0-9]*[.,]?[0-9]*$")

    private fun number(text: String): BigDecimal? {
        val t = text.trim()
        if (t.isEmpty() || t.none { it.isDigit() } || !NUMBER.matches(t)) return null
        return t.replace(',', '.').toBigDecimalOrNull()
    }

    private fun filterNumber(input: String): String {
        val out = StringBuilder()
        var sep = false
        var decimals = 0
        for (c in input) {
            when {
                c.isDigit() && c in '0'..'9' -> if (!sep) out.append(c) else if (decimals < 2) { out.append(c); decimals++ }
                (c == '.' || c == ',') && !sep -> { out.append(c); sep = true }
            }
        }
        return out.toString()
    }

    /** Keeps digits and one decimal separator, at most two decimals, and nothing above the maximum bill. */
    fun filterBill(input: String): String {
        var t = filterNumber(input)
        while (t.isNotEmpty() && (number(t) ?: BigDecimal.ZERO) > MAX_BILL) t = t.dropLast(1)
        return t
    }

    /** Keeps digits and one decimal separator, at most two decimals. A value above 100 is kept so it can be reported. */
    fun filterTip(input: String): String {
        val t = filterNumber(input)
        val cut = t.indexOfFirst { it == '.' || it == ',' }.let { if (it < 0) t.length else it }
        return if (cut > 6) t.take(6) else t
    }

    /** The bill as money, or null when empty, zero, malformed or above the maximum. */
    fun parseBill(text: String): BigDecimal? =
        number(text)?.takeIf { it.signum() > 0 && it <= MAX_BILL }?.setScale(2, RoundingMode.HALF_UP)

    /** The tip percent, or null when empty, malformed or outside 0 to 100. */
    fun parseTip(text: String): BigDecimal? = number(text)?.takeIf { it <= MAX_TIP }

    /** True when the text is a number but above 100. */
    fun isTipTooHigh(text: String): Boolean = (number(text) ?: BigDecimal.ZERO) > MAX_TIP

    fun clampPeople(n: Int): Int = n.coerceIn(MIN_PEOPLE, MAX_PEOPLE)

    fun split(bill: BigDecimal, tipPercent: BigDecimal, people: Int, roundUp: Boolean): Split {
        val n = BigDecimal(clampPeople(people))
        val tip = bill.multiply(tipPercent).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val total = bill.setScale(2, RoundingMode.HALF_UP).add(tip)
        val tipEach = tip.divide(n, 2, RoundingMode.HALF_UP)
        if (roundUp) {
            val each = total.divide(n, 0, RoundingMode.CEILING).setScale(2)
            val extra = each.multiply(n).subtract(total)
            return Split(tip, total, each, tipEach, extra.takeIf { it.signum() > 0 }, null)
        }
        val each = total.divide(n, 2, RoundingMode.HALF_UP)
        val last = total.subtract(each.multiply(n.subtract(BigDecimal.ONE)))
        return Split(tip, total, each, tipEach, null, last.takeIf { it.compareTo(each) != 0 })
    }

    fun format(value: BigDecimal, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
            roundingMode = RoundingMode.HALF_UP
        }.format(value)
}
