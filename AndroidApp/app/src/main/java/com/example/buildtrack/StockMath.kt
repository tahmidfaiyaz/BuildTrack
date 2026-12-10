package com.example.buildtrack

/** Pure stock calculations, isolated from Firebase and Android for easy unit testing. */
object StockMath {
    fun daysUntilMinimum(quantity: Long, minimum: Long, dailyUsage: Long): Long? {
        if (dailyUsage <= 0L) return null
        if (quantity <= minimum) return 0L
        val difference = quantity - minimum
        return difference / dailyUsage + if (difference % dailyUsage != 0L) 1L else 0L
    }

    fun simulatedConsumption(quantity: Long, dailyUsage: Long): Long {
        require(quantity >= 0L && dailyUsage >= 0L)
        return minOf(quantity, dailyUsage)
    }

    fun isNewLowStock(previous: Long, updated: Long, minimum: Long): Boolean =
        previous > minimum && updated <= minimum

    fun reorderQuantity(quantity: Long, dailyUsage: Long, coverageDays: Long = 7L): Long {
        if (dailyUsage <= 0L || coverageDays <= 0L) return 0L
        val target = if (dailyUsage > Long.MAX_VALUE / coverageDays) Long.MAX_VALUE
                     else dailyUsage * coverageDays
        return (target - minOf(quantity, target)).coerceAtLeast(0L)
    }
}
