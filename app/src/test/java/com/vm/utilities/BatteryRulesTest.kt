package com.vm.utilities

import com.vm.utilities.domain.AlarmKind
import com.vm.utilities.domain.BatteryRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryRulesTest {
    @Test
    fun normalizeCurrent_handlesMicroampsAndSign() {
        assertEquals(1500, BatteryRules.normalizeCurrentMa(-1_500_000))
        assertEquals(1800, BatteryRules.normalizeCurrentMa(1800))
        assertNull(BatteryRules.normalizeCurrentMa(0))
        assertNull(BatteryRules.normalizeCurrentMa(15_000_000))
    }

    @Test
    fun chargeLevelAlarm_respectsAlreadyAboveFlag() {
        assertFalse(
            BatteryRules.shouldFireChargeAlarm(
                AlarmKind.CHARGE_LEVEL, 80, false, true, false, 85, 300, false, true
            )
        )
        assertTrue(
            BatteryRules.shouldFireChargeAlarm(
                AlarmKind.CHARGE_LEVEL, 80, true, true, false, 85, 300, false, true
            )
        )
        assertFalse(
            BatteryRules.shouldFireChargeAlarm(
                AlarmKind.CHARGE_LEVEL, 80, true, true, false, 85, 300, true, true
            )
        )
    }

    @Test
    fun hysteresisRearm_worksForLowAndOverheat() {
        assertFalse(BatteryRules.shouldRearmAlarm(AlarmKind.LOW_BATTERY, 15, false, 18, 300))
        assertTrue(BatteryRules.shouldRearmAlarm(AlarmKind.LOW_BATTERY, 15, false, 20, 300))
        assertFalse(BatteryRules.shouldRearmAlarm(AlarmKind.OVERHEAT, 450, false, 50, 430))
        assertTrue(BatteryRules.shouldRearmAlarm(AlarmKind.OVERHEAT, 450, false, 50, 420))
    }

    @Test
    fun sessionAverageSpeed_returnsNullForTinySessions() {
        assertNull(BatteryRules.sessionAverageSpeedPctPerHour(0L, 60_000L, 50, 60))
        assertNull(BatteryRules.sessionAverageSpeedPctPerHour(0L, 600_000L, 50, 51))
        val speed = BatteryRules.sessionAverageSpeedPctPerHour(0L, 3_600_000L, 20, 60)
        assertEquals(40.0, speed!!, 0.01)
    }
}
