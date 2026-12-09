package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class TeamAttendanceActivity : AppCompatActivity() {
    private var projectId = ""
    private var date = UiKit.today()
    private lateinit var content: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = UiKit.projectId(this)
        val root = UiKit.root(this, "Site Attendance")
        root.addView(UiKit.dateButton(this, date) { date = it; load() })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        root.addView(UiKit.button(this, "Back") { finish() })
    }
    override fun onResume() { super.onResume(); load() }
    private fun load() {
        val uid = UiKit.uid ?: return
        UiKit.db.collection("users").document(uid).get().addOnSuccessListener { user ->
            val role = user.getString("role") ?: ""
            val project = user.getString("projectId") ?: ""
            val owner = user.getString("contractorId") ?: ""
            val workerId = user.getString("workerId") ?: ""
            if (project != projectId || role !in listOf("worker", "supervisor")) {
                UiKit.toast(this, "Access denied"); finish(); return@addOnSuccessListener
            }
            if (role == "worker") {
                UiKit.db.collection("attendance").whereEqualTo("projectId", projectId)
                    .whereEqualTo("contractorId", owner)
                    .whereEqualTo("workerId", workerId).get()
                    .addOnSuccessListener { snap ->
                        content.removeAllViews()
                        val rows = snap.documents.filter { it.getString("projectId") == projectId }
                            .sortedByDescending { it.getString("date") }
                        rows.forEach { mark -> content.addView(UiKit.label(this,
                            "${mark.getString("date") ?: ""}: ${mark.getString("status") ?: ""}")) }
                        if (rows.isEmpty()) content.addView(UiKit.label(this, "No attendance recorded yet."))
                    }.addOnFailureListener { UiKit.toast(this, "Attendance: ${it.localizedMessage}") }
                return@addOnSuccessListener
            }
            UiKit.db.collection("workers").whereEqualTo("projectId", projectId)
                .whereEqualTo("contractorId", owner).get()
                .addOnSuccessListener { workerSnap ->
                    UiKit.db.collection("attendance").whereEqualTo("projectId", projectId)
                        .whereEqualTo("contractorId", owner).get()
                        .addOnSuccessListener { markSnap ->
                            val markMap = markSnap.documents.filter { it.getString("date") == date }
                                .associateBy { it.getString("workerId") }
                            content.removeAllViews()
                            workerSnap.documents.forEach { worker ->
                                val status = markMap[worker.id]?.getString("status") ?: "Not marked"
                                val card = UiKit.card(this)
                                card.addView(UiKit.label(this, worker.getString("name") ?: "Worker", 18, true))
                                card.addView(UiKit.label(this, "Attendance: $status", 14))
                                val row = LinearLayout(this)
                                listOf("Present", "Absent", "Half Day").forEach { chosen ->
                                    row.addView(UiKit.button(this, chosen) {
                                        val data = mapOf<String, Any>(
                                            "projectId" to projectId, "contractorId" to owner,
                                            "workerId" to worker.id, "date" to date,
                                            "status" to chosen, "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                        UiKit.db.collection("attendance").document("${date}_${worker.id}")
                                            .set(data).addOnSuccessListener { load() }
                                            .addOnFailureListener { UiKit.toast(this, "Cannot mark attendance: ${it.localizedMessage}") }
                                    }, LinearLayout.LayoutParams(0, -2, 1f))
                                }
                                card.addView(row); content.addView(card)
                            }
                            if (workerSnap.isEmpty) content.addView(UiKit.label(this, "No worker profiles yet."))
                        }.addOnFailureListener { UiKit.toast(this, "Attendance unavailable") }
                }.addOnFailureListener { UiKit.toast(this, "Workers unavailable") }
        }
    }
}
