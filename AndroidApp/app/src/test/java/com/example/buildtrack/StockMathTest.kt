package com.example.buildtrack

import org.junit.Assert.*
import org.junit.Test

class StockMathTest {
    @Test fun reachesThresholdAfterTwoDays() {
        assertEquals(2L, StockMath.daysUntilMinimum(20, 10, 5))
    }
    @Test fun warnsExactlyAtThreshold() {
        assertTrue(StockMath.isNewLowStock(15, 10, 10))
        assertFalse(StockMath.isNewLowStock(10, 5, 10))
    }
    @Test fun consumptionNeverNegative() {
        assertEquals(3L, StockMath.simulatedConsumption(3, 5))
        assertEquals(0L, StockMath.simulatedConsumption(0, 5))
    }
    @Test fun noUsageGivesNoForecast() {
        assertNull(StockMath.daysUntilMinimum(20, 10, 0))
    }
    @Test fun reorderCalculation() {
        assertEquals(25L, StockMath.reorderQuantity(10, 5, 7))
    }
}
