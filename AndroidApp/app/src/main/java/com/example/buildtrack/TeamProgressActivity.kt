package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class TeamProgressActivity : AppCompatActivity() {
    private var projectId = ""
    private lateinit var content: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = UiKit.projectId(this)
        val root = UiKit.root(this, "Supervisor Site Progress")
        val notes = UiKit.input(this, "Work completed / Description")
        val percent = UiKit.input(this, "Project completion percentage (0-100)", true)
        root.addView(notes); root.addView(percent)
        root.addView(UiKit.button(this, "Post Progress Update") {
            val uid = UiKit.uid ?: return@button
            val value = percent.text.toString().trim().toLongOrNull()
            val message = notes.text.toString().trim()
            if (message.isBlank() || message.length > 1000) { notes.error = "Enter a valid progress note"; return@button }
            if (value == null || value !in 0L..100L) { percent.error = "Enter 0–100"; return@button }
            UiKit.db.collection("users").document(uid).get().addOnSuccessListener { profile ->
                if (profile.getString("role") != "supervisor" || profile.getString("projectId") != projectId) {
                    UiKit.toast(this, "Supervisor access only"); return@addOnSuccessListener
                }
                val owner = profile.getString("contractorId") ?: return@addOnSuccessListener
                val projectRef = UiKit.db.collection("projects").document(projectId)
                val progressRef = UiKit.db.collection("progress_updates").document()
                UiKit.db.runTransaction { tr ->
                    val project = tr.get(projectRef)
                    if (!project.exists() || project.getString("contractorId") != owner || project.getString("status") == "Archived") {
                        throw IllegalStateException("Project unavailable")
                    }
                    tr.update(projectRef, mapOf("completionPercent" to value, "updatedAt" to FieldValue.serverTimestamp()))
                    tr.set(progressRef, mapOf<String, Any>(
                        "projectId" to projectId, "contractorId" to owner,
                        "notes" to message, "completionPercent" to value,
                        "date" to UiKit.today(), "imageBase64" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    ))
                    true
                }.addOnSuccessListener { notes.setText(""); UiKit.toast(this, "Progress posted"); load() }
                    .addOnFailureListener { UiKit.toast(this, "Update failed: ${it.localizedMessage}") }
            }
        })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content)
        root.addView(UiKit.button(this, "Back") { finish() })
    }
    override fun onResume() { super.onResume(); load() }
    private fun load() {
        val uid = UiKit.uid ?: return
        UiKit.db.collection("users").document(uid).get().addOnSuccessListener { profile ->
            if (profile.getString("role") != "supervisor" || profile.getString("projectId") != projectId) return@addOnSuccessListener
            val owner = profile.getString("contractorId") ?: return@addOnSuccessListener
            UiKit.db.collection("progress_updates").whereEqualTo("projectId", projectId)
                .whereEqualTo("contractorId", owner).get()
                .addOnSuccessListener { snap ->
                    content.removeAllViews()
                    snap.documents.sortedByDescending { it.getString("date") }.forEach { record ->
                        val card = UiKit.card(this)
                        card.addView(UiKit.label(this, "${record.getString("date") ?: ""} · ${record.getLong("completionPercent") ?: 0L}%", 17, true))
                        card.addView(UiKit.label(this, record.getString("notes") ?: ""))
                        content.addView(card)
                    }
                    if (snap.isEmpty) content.addView(UiKit.label(this, "No progress notes yet."))
                }.addOnFailureListener { UiKit.toast(this, "Could not load progress") }
        }
    }
}
