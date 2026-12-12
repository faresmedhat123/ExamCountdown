package com.examcountdown.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskCompletionRulesTest {
    @Test fun speedRatioMovesTowardObservedEstimateAndStaysBounded() {
        assertEquals(1.3, SpeedRatioCalculator.update(1.0, 2.0, 1.0), .0001)
        assertEquals(1.73, SpeedRatioCalculator.update(1.4, 10.0, 1.0), .0001)
        assertEquals(.78, SpeedRatioCalculator.update(.9, .1, 1.0), .0001)
        assertEquals(2.5, SpeedRatioCalculator.update(2.5, 10.0, 1.0), .0001)
        assertEquals(.5, SpeedRatioCalculator.update(.5, .1, 1.0), .0001)
    }

    @Test fun emptyTopicSetHasZeroCompletion() {
        assertEquals(0, CompletionCalculator.percentage(0, 0))
    }
}
