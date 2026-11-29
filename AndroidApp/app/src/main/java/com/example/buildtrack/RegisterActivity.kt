
package com.example.buildtrack

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etFullName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Connect to Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Connect Kotlin variables to XML components
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)

        // Register button
        btnRegister.setOnClickListener {
            registerUser()
        }

        // Temporary back navigation until LoginActivity is ready
        findViewById<TextView>(R.id.tvLogin).apply {
            text = "Back to Home"
            setOnClickListener { finish() }
        }
    }

    private fun registerUser() {

        val name = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword =
            etConfirmPassword.text.toString()

        // Step 1: Validate inputs
        if (name.isBlank()) {
            etFullName.error = "Enter your full name"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email"
            return
        }

        if (password.length < 6) {
            etPassword.error = "Use at least 6 characters"
            return
        }

        if (password != confirmPassword) {
            etConfirmPassword.error = "Passwords do not match"
            return
        }

        btnRegister.isEnabled = false

        // Step 2: Create Firebase Authentication account
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->

                if (!task.isSuccessful) {
                    btnRegister.isEnabled = true
                    showMessage(
                        task.exception?.localizedMessage
                            ?: "Registration failed"
                    )
                    return@addOnCompleteListener
                }

                val user = task.result?.user

                if (user == null) {
                    btnRegister.isEnabled = true
                    showMessage("Unable to retrieve user")
                    return@addOnCompleteListener
                }

                // Step 3: Prepare Firestore profile
                val userData = hashMapOf(
                    "uid" to user.uid,
                    "fullName" to name,
                    "email" to email,
                    "role" to "contractor",
                    "createdAt" to FieldValue.serverTimestamp()
                )

                // Step 4: Save profile using the user's UID
                db.collection("users")
                    .document(user.uid)
                    .set(userData)
                    .addOnSuccessListener {

                        showMessage("Registration successful!")

                        // Login will be implemented separately.
                        auth.signOut()
                        finish()
                    }
                    .addOnFailureListener { error ->

                        // Avoid leaving a newly created account
                        // without its corresponding profile.
                        user.delete().addOnCompleteListener { deleteTask ->
                            auth.signOut()
                            btnRegister.isEnabled = true

                            if (deleteTask.isSuccessful) {
                                showMessage(
                                    "Profile saving failed. Please retry: ${error.localizedMessage}"
                                )
                            } else {
                                showMessage(
                                    "Profile saving failed and account cleanup failed. Check Firebase before retrying."
                                )
                            }
                        }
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
