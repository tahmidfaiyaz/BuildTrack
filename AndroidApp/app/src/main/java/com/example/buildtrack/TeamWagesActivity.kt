package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class TeamWagesActivity : AppCompatActivity() {
    private var projectId = ""
    private lateinit var content: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = UiKit.projectId(this)
        val root = UiKit.root(this, "My Wages & Payments")
        root.addView(UiKit.label(this, "Current month: ${UiKit.month()}"))
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        root.addView(UiKit.button(this, "Back") { finish() })
    }
    override fun onResume() { super.onResume(); load() }
    private fun load() {
        val uid = UiKit.uid ?: return
        UiKit.db.collection("users").document(uid).get().addOnSuccessListener { profile ->
            if (profile.getString("role") != "worker" || profile.getString("projectId") != projectId) {
                UiKit.toast(this, "Worker access only"); finish(); return@addOnSuccessListener
            }
            val workerId = profile.getString("workerId") ?: ""
            val owner = profile.getString("contractorId") ?: ""
            UiKit.db.collection("workers").document(workerId).get().addOnSuccessListener { worker ->
                val wage = worker.getLong("dailyWage") ?: 0L
                UiKit.db.collection("attendance").whereEqualTo("projectId", projectId)
                    .whereEqualTo("contractorId", owner)
                    .whereEqualTo("workerId", workerId).get().addOnSuccessListener { attendance ->
                    val month = UiKit.month()
                    val marks = attendance.documents.filter { (it.getString("date") ?: "").startsWith(month) }
                    val present = marks.count { it.getString("status") == "Present" }
                    val half = marks.count { it.getString("status") == "Half Day" }
                    val earned = present * wage + half * wage / 2L
                    UiKit.db.collection("payroll_payments").whereEqualTo("projectId", projectId)
                        .whereEqualTo("contractorId", owner)
                        .whereEqualTo("workerId", workerId).get().addOnSuccessListener { payments ->
                        val paid = payments.documents.filter { it.getString("month") == month }
                            .sumOf { it.getLong("amount") ?: 0L }
                        content.removeAllViews()
                        content.addView(UiKit.label(this, "Daily wage: ${UiKit.money(wage)}", 17))
                        content.addView(UiKit.label(this, "Present: $present | Half day: $half", 17))
                        content.addView(UiKit.label(this, "Earned: ${UiKit.money(earned)}", 19, true))
                        content.addView(UiKit.label(this, "Paid: ${UiKit.money(paid)}", 17))
                        content.addView(UiKit.label(this, "Outstanding: ${UiKit.money(earned-paid)}", 19, true))
                    }.addOnFailureListener { UiKit.toast(this, "Payments unavailable") }
                }.addOnFailureListener { UiKit.toast(this, "Attendance unavailable") }
            }.addOnFailureListener { UiKit.toast(this, "Worker profile unavailable") }
        }
    }
}
