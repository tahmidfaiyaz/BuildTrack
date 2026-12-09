package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration

class TeamTasksActivity : AppCompatActivity() {
    private var projectId = ""
    private var listener: ListenerRegistration? = null
    private lateinit var content: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = UiKit.projectId(this)
        val root = UiKit.root(this, "Assigned Project Tasks")
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        root.addView(UiKit.button(this, "Back") { finish() })
    }
    override fun onStart() { super.onStart(); load() }
    private fun load() {
        val uid = UiKit.uid ?: return
        UiKit.db.collection("users").document(uid).get().addOnSuccessListener { profile ->
            val role = profile.getString("role") ?: ""
            val assignedProject = profile.getString("projectId") ?: ""
            val workerId = profile.getString("workerId") ?: ""
            val owner = profile.getString("contractorId") ?: ""
            if (assignedProject != projectId || role !in listOf("worker", "supervisor")) {
                UiKit.toast(this, "Access denied"); finish(); return@addOnSuccessListener
            }
            listener?.remove()
            val query = if (role == "worker")
                UiKit.db.collection("tasks").whereEqualTo("projectId", projectId)
                    .whereEqualTo("contractorId", owner)
                    .whereEqualTo("assignedWorkerId", workerId)
            else UiKit.db.collection("tasks").whereEqualTo("projectId", projectId)
                .whereEqualTo("contractorId", owner)
            listener = query.addSnapshotListener { snap, error ->
                if (error != null) { UiKit.toast(this, "Tasks: ${error.localizedMessage}"); return@addSnapshotListener }
                content.removeAllViews()
                val docs = snap?.documents?.filter { it.getString("projectId") == projectId } ?: emptyList()
                content.addView(UiKit.label(this, "${docs.size} task(s)", 17, true))
                docs.forEach { task ->
                    val card = UiKit.card(this)
                    card.addView(UiKit.label(this, task.getString("title") ?: "Task", 18, true))
                    card.addView(UiKit.label(this, "Due: ${task.getString("dueDate") ?: ""} | Priority: ${task.getString("priority") ?: ""}", 14))
                    card.addView(UiKit.label(this, task.getString("description") ?: "", 14))
                    card.addView(UiKit.label(this, "Status: ${task.getString("status") ?: "Pending"}", 15, true))
                    listOf("In Progress", "Done").forEach { status ->
                        card.addView(UiKit.button(this, "Mark $status") {
                            UiKit.db.collection("tasks").document(task.id)
                                .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                                .addOnSuccessListener { UiKit.toast(this, "Task updated") }
                                .addOnFailureListener { UiKit.toast(this, "Update failed: ${it.localizedMessage}") }
                        })
                    }
                    content.addView(card)
                }
            }
        }
    }
    override fun onStop() { listener?.remove(); listener = null; super.onStop() }
}
