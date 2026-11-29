
package com.example.buildtrack

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ContractorDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_contractor_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val welcomeText = findViewById<TextView>(R.id.tvWelcome)

        val logoutButton = findViewById<Button>(R.id.btnLogout)

        val createProjectButton =
            findViewById<Button>(R.id.btnCreateProject)

        val viewProjectsButton =
            findViewById<Button>(R.id.btnViewProjects)

        val user = auth.currentUser

        if (user == null) {
            goToHome()
            return
        }

        // Load contractor profile
        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists() &&
                    document.getString("role") == "contractor") {

                    val name =
                        document.getString("fullName")
                            ?: "Contractor"

                    welcomeText.text = "Welcome, $name!"

                } else {
                    auth.signOut()
                    goToHome()
                }
            }
            .addOnFailureListener {
                auth.signOut()
                goToHome()
            }

        // Open Create Project
        createProjectButton.setOnClickListener {

            val intent = Intent(
                this,
                CreateProjectActivity::class.java
            )

            startActivity(intent)
        }

        // Open Project List
        viewProjectsButton.setOnClickListener {

            val intent = Intent(
                this,
                ProjectsActivity::class.java
            )

            startActivity(intent)
        }

        // Logout
        logoutButton.setOnClickListener {
            auth.signOut()
            goToHome()
        }
    }

    private fun goToHome() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
