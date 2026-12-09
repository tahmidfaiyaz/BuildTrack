package com.example.buildtrack

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue

/** Sign up using a one-time project invite issued by a contractor. */
class JoinTeamActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = UiKit.root(this, "Join BuildTrack Team")
        root.addView(UiKit.label(this, "Enter the invitation code provided by your contractor. Create your own account; do not use the contractor's password."))
        val code = UiKit.input(this, "Invitation code")
        val fullName = UiKit.input(this, "Full name")
        val email = UiKit.input(this, "Email")
        val password = UiKit.input(this, "Password (at least 6 characters)")
        password.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        val confirm = UiKit.input(this, "Confirm password")
        confirm.inputType = password.inputType
        root.addView(code); root.addView(fullName); root.addView(email)
        root.addView(password); root.addView(confirm)
        lateinit var register: Button
        register = UiKit.button(this, "Create Invited Account") {
            val invitationId = code.text.toString().trim()
            val name = fullName.text.toString().trim()
            val mail = email.text.toString().trim()
            val pass = password.text.toString()
            if (invitationId.isBlank()) { code.error = "Invitation code required"; return@button }
            if (name.isBlank() || name.length > 100) { fullName.error = "Enter a valid name"; return@button }
            if (!Patterns.EMAIL_ADDRESS.matcher(mail).matches()) { email.error = "Enter a valid email"; return@button }
            if (pass.length < 6 || pass != confirm.text.toString()) { confirm.error = "Check password and confirmation"; return@button }
            register.isEnabled = false
            val auth = FirebaseAuth.getInstance()
            auth.createUserWithEmailAndPassword(mail, pass).addOnSuccessListener { result ->
                val user = result.user
                if (user == null) { register.isEnabled = true; UiKit.toast(this, "Account creation failed"); return@addOnSuccessListener }
                val inviteRef = UiKit.db.collection("invites").document(invitationId)
                inviteRef.get().addOnSuccessListener { invite ->
                    if (!invite.exists() || invite.getString("status") != "Open" ||
                        invite.getString("role") !in listOf("worker", "supervisor")) {
                        cleanup(user, "Invitation invalid or already used"); return@addOnSuccessListener
                    }
                    val projectId = invite.getString("projectId") ?: ""
                    val owner = invite.getString("contractorId") ?: ""
                    val role = invite.getString("role") ?: ""
                    val workerId = invite.getString("workerId") ?: ""
                    if (projectId.isBlank() || owner.isBlank() || (role == "worker" && workerId.isBlank())) {
                        cleanup(user, "Incomplete invitation"); return@addOnSuccessListener
                    }
                    val userProfile = hashMapOf<String, Any>(
                        "uid" to user.uid, "fullName" to name, "email" to mail,
                        "role" to role, "projectId" to projectId, "contractorId" to owner,
                        "workerId" to workerId, "inviteId" to invitationId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    val batch = UiKit.db.batch()
                    batch.set(UiKit.db.collection("users").document(user.uid), userProfile)
                    batch.update(inviteRef, mapOf(
                        "status" to "Used", "claimedBy" to user.uid,
                        "claimedAt" to FieldValue.serverTimestamp()
                    ))
                    batch.commit().addOnSuccessListener {
                        auth.signOut()
                        UiKit.toast(this, "Account created! Log in with your email and password.")
                        startActivity(Intent(this, LoginActivity::class.java))
                        finish()
                    }.addOnFailureListener { cleanup(user, "Registration failed: ${it.localizedMessage}") }
                }.addOnFailureListener { cleanup(user, "Could not verify invitation: ${it.localizedMessage}") }
            }.addOnFailureListener {
                register.isEnabled = true
                UiKit.toast(this, "Account creation failed: ${it.localizedMessage}")
            }
        }
        root.addView(register)
        root.addView(UiKit.button(this, "Cancel") { finish() })
    }
    private fun cleanup(user: com.google.firebase.auth.FirebaseUser, message: String) {
        user.delete().addOnCompleteListener {
            FirebaseAuth.getInstance().signOut()
            UiKit.toast(this, message)
            // Return to home so a failed registration can be retried safely.
            finish()
        }
    }
}
