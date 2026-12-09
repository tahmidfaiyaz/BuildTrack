
package com.example.buildtrack

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        etEmail = findViewById(R.id.etLoginEmail)
        etPassword = findViewById(R.id.etLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)

        btnLogin.setOnClickListener {
            loginUser()
        }

        findViewById<TextView>(R.id.tvGoRegister)
            .setOnClickListener {
                startActivity(
                    Intent(this, RegisterActivity::class.java)
                )
            }
    }

    private fun loginUser() {

        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email"
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Enter your password"
            return
        }

        btnLogin.isEnabled = false

        // Check credentials using Firebase Authentication
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (!task.isSuccessful) {
                    btnLogin.isEnabled = true
                    showMessage(
                        task.exception?.localizedMessage
                            ?: "Login failed"
                    )
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    btnLogin.isEnabled = true
                    showMessage("User not found")
                    return@addOnCompleteListener
                }

                // Check role from Firestore
                db.collection("users")
                    .document(user.uid)
                    .get()
                    .addOnSuccessListener { document ->

                        val role = document.getString("role")

                        if (role == "contractor") {

                            val intent = Intent(
                                this,
                                ContractorDashboardActivity::class.java
                            )

                            intent.flags =
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                        Intent.FLAG_ACTIVITY_CLEAR_TASK

                            startActivity(intent)
                            finish()

                        } else if (role == "supervisor" || role == "worker") {
                            val destination = Intent(this, TeamDashboardActivity::class.java)
                            destination.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(destination)
                            finish()
                        } else {
                            auth.signOut()
                            btnLogin.isEnabled = true
                            showMessage("A valid BuildTrack profile was not found")
                        }
                    }
                    .addOnFailureListener { error ->
                        auth.signOut()
                        btnLogin.isEnabled = true
                        showMessage(
                            "Profile loading failed: ${error.localizedMessage}"
                        )
                    }
            }
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
