package com.example.buildtrack

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Transparent planning heuristics, not a trained AI model or a certified risk rating. */
object DecisionMath {
    fun finalCost(spent: Long, completion: Int): Double? =
        if (completion in 1..100 && spent > 0) spent.toDouble() * 100 / completion else null
    fun expectedProgress(elapsed: Long, duration: Long): Double? =
        if (duration <= 0) null else (elapsed.toDouble() / duration * 100).coerceIn(0.0,100.0)
    fun budgetHealth(budget: Long, spent: Long, completion: Int): Int? {
        if (budget <= 0 || spent < 0) return null
        if (spent == 0L) return if (completion == 0) null else 100
        val estimate = finalCost(spent, completion) ?: return if (spent >= budget) 0 else null
        return (budget / estimate * 100).coerceIn(0.0,100.0).roundToInt()
    }
    fun scheduleHealth(actual: Int, expected: Double?): Int? = expected?.let {
        if (it <= 0) 100 else (actual / it * 100).coerceIn(0.0,100.0).roundToInt()
    }
    fun health(budget: Int?, schedule: Int?, materials: Int?, attendance: Int?): Int? {
        val components = listOf(budget to 30, schedule to 30, materials to 25, attendance to 15).filter { it.first != null }
        val weights = components.sumOf { it.second }
        return if (weights == 0) null else (components.sumOf { it.first!!.coerceIn(0,100) * it.second }.toDouble()/weights).roundToInt()
    }
    fun reorderPoint(daily: Long, lead: Long, safety: Long): Double =
        daily.coerceAtLeast(0).toDouble()*lead.coerceAtLeast(0)+safety.coerceAtLeast(0)
    fun orderQuantity(stock: Long, daily: Long, lead: Long, safety: Long, coverage: Long): Long {
        if (daily <= 0 || coverage <= 0) return 0
        val arrival = (stock.toDouble() - daily.toDouble()*lead.coerceAtLeast(0)).coerceAtLeast(0.0)
        return ceil((safety.coerceAtLeast(0)+daily.toDouble()*coverage-arrival).coerceAtLeast(0.0)).toLong()
    }
    fun daysToThreshold(stock: Long, daily: Long, threshold: Double): Long? =
        if(stock <= threshold) 0 else if(daily <= 0) null else ceil((stock-threshold)/daily).toLong()
    fun milestoneProgress(weights: List<Pair<Long, Boolean>>): Int? {
        val total=weights.sumOf { it.first.toDouble() }
        return if(total<=0) null else (weights.filter{it.second}.sumOf{it.first.toDouble()} / total*100).roundToInt()
    }
}
