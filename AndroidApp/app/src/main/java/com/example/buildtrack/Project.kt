
package com.example.buildtrack

data class Project(
    val id: String,
    val name: String,
    val location: String,
    val budget: Long,
    val startDate: String,
    val endDate: String,
    val status: String,
    val completionPercent: Long,
    val createdAtSeconds: Long
)
