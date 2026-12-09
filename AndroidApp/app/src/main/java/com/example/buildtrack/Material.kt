package com.example.buildtrack

data class Material(
    val id: String,
    val name: String,
    val unit: String,
    val quantity: Long,
    val minimumStock: Long,
    val createdAtSeconds: Long,
    val dailyUsage: Long = 0L,
    val simulationDay: Long = 0L
)
