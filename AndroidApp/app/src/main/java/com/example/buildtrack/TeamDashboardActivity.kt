package com.example.buildtrack

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

/** Role-specific, project-limited home screen for staff. */
class TeamDashboardActivity : AppCompatActivity() {
    private var projectId = ""
    private var role = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = UiKit.root(this, "BuildTrack Team Dashboard")
        val summary = UiKit.label(this, "Loading your account...", 17)
        root.addView(summary)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(actions)
        root.addView(UiKit.button(this, "Logout") {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        })
        val uid = UiKit.uid
        if (uid == null) { finish(); return }
        UiKit.db.collection("users").document(uid).get().addOnSuccessListener { doc ->
            role = doc.getString("role") ?: ""
            projectId = doc.getString("projectId") ?: ""
            if (role !in listOf("supervisor", "worker") || projectId.isBlank()) {
                UiKit.toast(this, "This account has no staff project assignment"); finish(); return@addOnSuccessListener
            }
            val owner = doc.getString("contractorId") ?: ""
            val workerId = doc.getString("workerId") ?: ""
            val name = doc.getString("fullName") ?: "Team member"
            UiKit.db.collection("projects").document(projectId).get().addOnSuccessListener { project ->
                if (!project.exists() || project.getString("contractorId") != owner) {
                    UiKit.toast(this, "Assigned project is unavailable"); finish(); return@addOnSuccessListener
                }
                summary.text = "Welcome, $name\nRole: ${role.replaceFirstChar { it.uppercase() }}\nProject: ${project.getString("name") ?: "Project"}"
                actions.removeAllViews()
                actions.addView(UiKit.button(this, "My Tasks") {
                    UiKit.go(this, TeamTasksActivity::class.java, projectId)
                })
                actions.addView(UiKit.button(this, if (role == "worker") "My Attendance" else "Manage Attendance") {
                    UiKit.go(this, TeamAttendanceActivity::class.java, projectId)
                })
                if (role == "worker") {
                    actions.addView(UiKit.button(this, "My Wage & Payment Summary") {
                        UiKit.go(this, TeamWagesActivity::class.java, projectId)
                    })
                } else {
                    actions.addView(UiKit.button(this, "Site Progress Notes") {
                        UiKit.go(this, TeamProgressActivity::class.java, projectId)
                    })
                }
            }.addOnFailureListener { UiKit.toast(this, "Project error: ${it.localizedMessage}") }
        }.addOnFailureListener { UiKit.toast(this, "Profile error: ${it.localizedMessage}") }
    }
}
