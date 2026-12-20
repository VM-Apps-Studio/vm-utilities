package com.vm.utilities

import com.vm.utilities.domain.ReminderRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderRulesTest {
    @Test
    fun monthEndDueDate_handlesFebAndLeapYear() {
        assertEquals("2025-02-28", ReminderRules.computeNextDueDate("2025-01-31", "2025-01-31", "MONTHLY"))
        assertEquals("2024-02-29", ReminderRules.computeNextDueDate("2024-01-31", "2024-01-31", "MONTHLY"))
        assertEquals("2025-03-31", ReminderRules.computeNextDueDate("2025-01-31", "2025-02-28", "MONTHLY"))
    }

    @Test
    fun adherence_handlesZeroScheduled() {
        assertNull(ReminderRules.adherencePercent(0, 0))
        assertEquals(75, ReminderRules.adherencePercent(3, 4))
    }

    @Test
    fun unpaidMonthTotals_sumsPaiseAndCountsMissing() {
        val summary = ReminderRules.unpaidThisMonthTotals(
            listOf("2026-12-05" to 50000L, "2026-12-10" to null, "2027-01-05" to 10000L),
            "2026-12"
        )
        assertEquals(50000L, summary.totalPaise)
        assertEquals(1, summary.withoutAmountCount)
    }

    @Test
    fun medicineSchedule_respectsOneTimeAndWeekdays() {
        assertTrue(ReminderRules.isMedicineScheduledOn("ONE_TIME", 0, "2026-12-20", null, "2026-12-20"))
        assertFalse(ReminderRules.isMedicineScheduledOn("ONE_TIME", 0, "2026-12-20", null, "2026-12-21"))
    }
}
