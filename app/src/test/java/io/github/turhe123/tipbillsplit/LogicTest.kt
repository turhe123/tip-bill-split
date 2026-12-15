package io.github.turhe123.tipbillsplit

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private fun d(s: String) = BigDecimal(s)

    @Test fun split_twenty_percent_of_hundred() {
        val s = BillMath.split(d("100"), d("20"), 1, false)
        assertEquals(d("20.00"), s.tip)
        assertEquals(d("120.00"), s.total)
        assertEquals(d("120.00"), s.each)
        assertNull(s.lastPays)
        assertNull(s.rounding)
    }

    @Test fun split_four_people_each_pays_thirty() {
        val s = BillMath.split(d("100"), d("20"), 4, false)
        assertEquals(d("30.00"), s.each)
        assertEquals(d("5.00"), s.tipEach)
        assertNull(s.lastPays)
    }

    @Test fun uneven_split_last_person_makes_shares_add_up() {
        val s = BillMath.split(d("10"), d("0"), 3, false)
        assertEquals(d("3.33"), s.each)
        assertEquals(d("3.34"), s.lastPays)
        assertEquals(s.total, s.each.multiply(d("2")).add(s.lastPays))
    }

    @Test fun last_person_may_pay_less() {
        val s = BillMath.split(d("10.01"), d("0"), 2, false)
        assertEquals(d("5.01"), s.each)
        assertEquals(d("5.00"), s.lastPays)
    }

    @Test fun tip_rounds_half_up_to_cents() {
        assertEquals(d("0.19"), BillMath.split(d("1.25"), d("15"), 1, false).tip)
    }

    @Test fun round_up_each_share_and_show_extra() {
        val s = BillMath.split(d("10"), d("15"), 3, true)
        assertEquals(d("4.00"), s.each)
        assertEquals(d("0.50"), s.rounding)
        assertNull(s.lastPays)
    }

    @Test fun round_up_exact_share_adds_nothing() {
        val s = BillMath.split(d("100"), d("20"), 4, true)
        assertEquals(d("30.00"), s.each)
        assertNull(s.rounding)
    }

    @Test fun huge_bill_with_max_tip() {
        val s = BillMath.split(d("1000000"), d("100"), 50, false)
        assertEquals(d("2000000.00"), s.total)
        assertEquals(d("40000.00"), s.each)
    }

    @Test fun parse_bill_valid_and_comma() {
        assertEquals(0, d("12.5").compareTo(BillMath.parseBill("12.5")))
        assertEquals(0, d("12.5").compareTo(BillMath.parseBill("12,5")))
        assertEquals(0, d("0.5").compareTo(BillMath.parseBill(".5")))
    }

    @Test fun parse_bill_rejects_empty_zero_negative_malformed_huge() {
        for (t in listOf("", " ", "0", "0.00", "-5", "abc", ".", "1.2.3", "1000000.01", "99999999999999999999")) {
            assertNull("'$t'", BillMath.parseBill(t))
        }
        assertEquals(0, d("1000000").compareTo(BillMath.parseBill("1000000")))
    }

    @Test fun filter_bill_keeps_digits_one_separator_two_decimals() {
        assertEquals("12.34", BillMath.filterBill("12.345"))
        assertEquals("12.3", BillMath.filterBill("1a2.3"))
        assertEquals("1.23", BillMath.filterBill("1.2.3"))
        assertEquals("5", BillMath.filterBill("-5"))
        assertEquals("", BillMath.filterBill("abc"))
    }

    @Test fun filter_bill_caps_at_one_million() {
        assertEquals("1000000", BillMath.filterBill("1000000"))
        assertEquals("100000", BillMath.filterBill("1000001"))
        assertEquals("1000000.00", BillMath.filterBill("1000000.00"))
        assertEquals("1000000.0", BillMath.filterBill("1000000.01"))
    }

    @Test fun tip_range_is_zero_to_hundred() {
        assertEquals(0, d("0").compareTo(BillMath.parseTip("0")))
        assertEquals(0, d("100").compareTo(BillMath.parseTip("100")))
        assertNull(BillMath.parseTip("150"))
        assertNull(BillMath.parseTip("100.5"))
        assertNull(BillMath.parseTip(""))
        assertNull(BillMath.parseTip("x"))
        assertTrue(BillMath.isTipTooHigh("150"))
        assertFalse(BillMath.isTipTooHigh("100"))
        assertFalse(BillMath.isTipTooHigh(""))
        assertFalse(BillMath.isTipTooHigh("-3"))
    }

    @Test fun filter_tip_keeps_large_values_for_the_error() {
        assertEquals("150", BillMath.filterTip("150"))
        assertEquals("12.5", BillMath.filterTip("12.5x"))
        assertEquals("3", BillMath.filterTip("-3"))
        assertEquals("999999", BillMath.filterTip("9999999"))
    }

    @Test fun people_are_clamped() {
        assertEquals(1, BillMath.clampPeople(0))
        assertEquals(1, BillMath.clampPeople(-4))
        assertEquals(50, BillMath.clampPeople(51))
        assertEquals(7, BillMath.clampPeople(7))
    }

    @Test fun format_two_decimals_with_grouping() {
        assertEquals("1,234.50", BillMath.format(d("1234.5"), Locale.US))
        assertEquals("0.00", BillMath.format(d("0"), Locale.US))
    }
}
