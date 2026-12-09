package com.example.buildtrack

import org.junit.Assert.*
import org.junit.Test

class DecisionMathTest {
    @Test fun forecast() { assertEquals(750000.0,DecisionMath.finalCost(300000,40)!!,0.001);assertNull(DecisionMath.finalCost(1000,0));assertNull(DecisionMath.finalCost(0,30)) }
    @Test fun schedule() { assertEquals(50.0,DecisionMath.expectedProgress(5,10)!!,0.001);assertEquals(100.0,DecisionMath.expectedProgress(20,10)!!,0.001);assertNull(DecisionMath.expectedProgress(1,0)) }
    @Test fun weightedHealth() { assertEquals(75,DecisionMath.health(85,70,60,90));assertEquals(80,DecisionMath.health(80,null,null,null));assertNull(DecisionMath.health(null,null,null,null)) }
    @Test fun reorderPointAndQuantity() { assertEquals(70.0,DecisionMath.reorderPoint(15,3,25),0.001);assertEquals(75L,DecisionMath.orderQuantity(100,15,3,25,7));assertEquals(2L,DecisionMath.daysToThreshold(100,15,70.0));assertEquals(5L,DecisionMath.daysToThreshold(100,15,25.0));assertNull(DecisionMath.daysToThreshold(100,0,25.0)) }
    @Test fun milestones() { assertEquals(30,DecisionMath.milestoneProgress(listOf(30L to true,70L to false)));assertEquals(100,DecisionMath.milestoneProgress(listOf(20L to true)));assertNull(DecisionMath.milestoneProgress(emptyList())) }
}
