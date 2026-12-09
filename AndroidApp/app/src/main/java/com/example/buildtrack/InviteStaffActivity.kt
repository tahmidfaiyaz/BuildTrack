package com.example.buildtrack

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

/** Contractors issue a one-time Firestore invitation code. */
class InviteStaffActivity : AppCompatActivity() {
    private var projectId = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = UiKit.projectId(this)
        val root = UiKit.root(this, "Invite Team Member")
        root.addView(UiKit.label(this, "The invited person registers with their own email and a one-time code. They will only access this project."))
        val role = UiKit.drop(this, listOf("supervisor", "worker"))
        root.addView(UiKit.label(this, "Role"))
        root.addView(role)
        root.addView(UiKit.label(this, "Link to a worker profile (required for worker role)"))
        val workerSpinner = UiKit.drop(this, listOf("Loading workers..."))
        root.addView(workerSpinner)
        val codeText = UiKit.label(this, "", 16, true)
        val copyButton = UiKit.button(this, "Copy Invitation Code") {
            val code = codeText.text.toString().removePrefix("Invitation code: ").trim()
            if (code.isNotEmpty()) {
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("BuildTrack invitation", code))
                UiKit.toast(this, "Code copied. Share it privately with the invited person.")
            }
        }
        copyButton.isEnabled = false
        val createButton = UiKit.button(this, "Generate One-Time Invitation") {
            val uid = UiKit.uid ?: return@button
            val selectedRole = role.selectedItem?.toString() ?: return@button
            val workerId = if (selectedRole == "worker") workerSpinner.selectedItemPosition else -1
            val ids = workerSpinner.tag as? List<*>
            val chosenId = if (selectedRole == "worker") ids?.getOrNull(workerId) as? String else ""
            if (selectedRole == "worker" && chosenId.isNullOrBlank()) {
                UiKit.toast(this, "Add a worker first, then select their profile")
                return@button
            }
            val data = hashMapOf<String, Any>(
                "projectId" to projectId,
                "contractorId" to uid,
                "role" to selectedRole,
                "workerId" to (chosenId ?: ""),
                "status" to "Open",
                "createdAt" to FieldValue.serverTimestamp()
            )
            UiKit.db.collection("invites").add(data)
                .addOnSuccessListener { doc ->
                    codeText.text = "Invitation code: ${doc.id}"
                    copyButton.isEnabled = true
                    UiKit.toast(this, "Invitation created")
                }
                .addOnFailureListener { UiKit.toast(this, "Failed: ${it.localizedMessage}") }
        }
        root.addView(createButton)
        root.addView(codeText)
        root.addView(copyButton)
        root.addView(UiKit.button(this, "Back") { finish() })
        UiKit.requireProject(this, projectId) {
            val uid = UiKit.uid ?: return@requireProject
            UiKit.db.collection("workers").whereEqualTo("contractorId", uid).get()
                .addOnSuccessListener { snap ->
                    val docs = snap.documents.filter { it.getString("projectId") == projectId }
                    val names = docs.map { it.getString("name") ?: "Worker" }
                    workerSpinner.tag = docs.map { it.id }
                    val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item,
                        if (names.isEmpty()) listOf("No worker profiles") else names)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    workerSpinner.adapter = adapter
                }.addOnFailureListener { UiKit.toast(this, "Cannot load worker profiles") }
        }
    }
}
