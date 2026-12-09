
package com.example.buildtrack

data class Expense(
    val id: String,
    val projectId: String,
    val category: String,
    val description: String,
    val amount: Long,
    val expenseDate: String,
    val createdAtSeconds: Long,
    val receiptImageBase64: String = ""
)
