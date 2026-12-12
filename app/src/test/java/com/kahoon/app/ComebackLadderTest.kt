package com.kahoon.app

import com.kahoon.app.data.notify.comebackStageForDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The comeback reminder must escalate through day 1 → 3 → 5 → 7 → 14 and stay put in between. */
class ComebackLadderTest {

    @Test
    fun escalatesThroughDayThresholds() {
        assertNull(comebackStageForDays(0))
        assertEquals(1, comebackStageForDays(1))
        assertEquals(1, comebackStageForDays(2))
        assertEquals(2, comebackStageForDays(3))
        assertEquals(2, comebackStageForDays(4))
        assertEquals(3, comebackStageForDays(5))
        assertEquals(3, comebackStageForDays(6))
        assertEquals(4, comebackStageForDays(7))
        assertEquals(4, comebackStageForDays(13))
        assertEquals(5, comebackStageForDays(14))
        assertEquals(5, comebackStageForDays(365))
    }
}
