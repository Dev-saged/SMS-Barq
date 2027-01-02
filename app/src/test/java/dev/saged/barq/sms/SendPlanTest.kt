package dev.saged.barq.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendPlanTest {
    private val auto = AutoSpeed.Pace(2, 250)

    @Test fun directBlastSaturatesTheRadioAndSkipsAndroidLimit() {
        val p = sendPlan(directSend = true, sendDelayMs = 500, respectLimit = true, autoPace = auto)
        assertTrue("نافذة كبيرة", p.window >= 32)
        assertEquals(0L, p.gapMs)
        assertFalse("الإطلاق المباشر يتجاوز حد أندرويد (الحد مرفوع)", p.enforceAndroidLimit)
    }

    @Test fun autoFollowsTheRadioAndRespectsTheLimitSetting() {
        assertEquals(SendDrainer.Plan(2, 250L, true), sendPlan(false, -1, true, auto))
        assertEquals(SendDrainer.Plan(2, 250L, false), sendPlan(false, -1, false, auto))
    }

    @Test fun manualDelayMapsToAWindowAndKeepsTheLimitChoice() {
        assertEquals(SendDrainer.Plan(6, 0L, true), sendPlan(false, 0, true, auto))
        assertEquals(SendDrainer.Plan(1, 800L, true), sendPlan(false, 800, true, auto))
    }
}
