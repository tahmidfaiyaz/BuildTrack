package com.example.buildtrack

import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/** Polished contractor overview backed by live Firestore counts and private local cover photos. */
class ContractorDashboardActivity : AppCompatActivity() {
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val listeners = mutableListOf<ListenerRegistration>()
    private lateinit var projectsHolder: LinearLayout
    private lateinit var loading: ProgressBar
    private var projects = emptyList<ProjectPreview>()
    private data class ProjectPreview(val id: String, val name: String, val location: String,
        val status: String, val completion: Int, val created: Long)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contractor_dashboard)
        PremiumUi.setupChrome(this, dashboard = true)
        PremiumUi.styleButton(findViewById(R.id.btnCreateProject))
        PremiumUi.styleButton(findViewById(R.id.btnViewProjects), secondary = true)
        PremiumUi.styleButton(findViewById(R.id.btnLogout), secondary = true)
        findViewById<View>(R.id.dashboardNavHome).setOnClickListener {
            findViewById<android.widget.ScrollView>(R.id.dashboardScroll)?.smoothScrollTo(0, 0)
        }
        findViewById<View>(R.id.dashboardNavProjects).setOnClickListener {
            startActivity(Intent(this, ProjectsActivity::class.java))
        }
        findViewById<View>(R.id.dashboardNavInventory).setOnClickListener {
            chooseProjectFor("Material inventory", InventoryActivity::class.java)
        }
        findViewById<View>(R.id.dashboardNavAccount).setOnClickListener { showAccountDialog() }
        findViewById<View>(R.id.dashboardBell).setOnClickListener {
            startActivity(Intent(this, AlertsActivity::class.java))
        }
        findViewById<Button>(R.id.dashboardIntelligence).apply { PremiumUi.styleButton(this); setOnClickListener { startActivity(Intent(this@ContractorDashboardActivity, InsightsActivity::class.java)) } }
        projectsHolder = findViewById(R.id.dashboardProjectsContainer)
        loading = findViewById(R.id.dashboardLoading)
        findViewById<Button>(R.id.btnCreateProject).setOnClickListener {
            startActivity(Intent(this, CreateProjectActivity::class.java))
        }
        findViewById<Button>(R.id.btnViewProjects).setOnClickListener {
            startActivity(Intent(this, ProjectsActivity::class.java))
        }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            auth.signOut(); goHome()
        }
    }

    override fun onStart() {
        super.onStart()
        val user = auth.currentUser ?: run { goHome(); return }
        db.collection("users").document(user.uid).get().addOnSuccessListener { profile ->
            if (profile.getString("role") != "contractor") { auth.signOut(); goHome(); return@addOnSuccessListener }
            val display = profile.getString("fullName")?.trim()?.substringBefore(' ')?.take(25).orEmpty()
            findViewById<TextView>(R.id.tvWelcome).text = if (display.isBlank()) "Welcome back!" else "Welcome, $display!"
        }.addOnFailureListener { UiKit.toast(this, "Unable to load profile") }
        listenForOverview(user.uid)
    }

    override fun onResume() { super.onResume(); renderProjects() }

    private fun listenForOverview(uid: String) {
        listeners.forEach { it.remove() }; listeners.clear()
        loading.visibility = View.VISIBLE
        listeners.add(db.collection("projects").whereEqualTo("contractorId", uid).addSnapshotListener { snap, error ->
            loading.visibility = View.GONE
            if (error != null) { UiKit.toast(this, "Projects: ${error.localizedMessage}"); return@addSnapshotListener }
            projects = snap?.documents?.map { doc ->
                ProjectPreview(doc.id, doc.getString("name") ?: "Project",
                    doc.getString("location") ?: "", doc.getString("status") ?: "Planned",
                    (doc.getLong("completionPercent") ?: 0L).toInt().coerceIn(0,100),
                    doc.getTimestamp("createdAt")?.seconds ?: 0L)
            }?.sortedByDescending { it.created } ?: emptyList()
            val active = projects.count { it.status != "Archived" && it.status != "Completed" }
            findViewById<TextView>(R.id.dashboardActiveProjects).text = active.toString()
            findViewById<TextView>(R.id.dashboardTotalProjects).text =
                "${projects.size} total project(s) • $active active"
            val visible = projects.filter { it.status != "Archived" }
            val average = if (visible.isEmpty()) 0 else visible.map { it.completion }.average().toInt()
            findViewById<TextView>(R.id.dashboardOverallCompletion).text = "$average%"
            findViewById<ProgressSparkView>(R.id.dashboardSpark).setValues(visible.map { it.completion })
            findViewById<TextView>(R.id.dashboardChartCaption).text =
                if (visible.isEmpty()) "Add a project to track real completion" else
                    "Completion for ${visible.size} active and completed workspace(s)"
            renderProjects()
        })
        listeners.add(db.collection("workers").whereEqualTo("contractorId", uid).addSnapshotListener { snap, error ->
            if (error == null) findViewById<TextView>(R.id.dashboardTotalWorkers).text = (snap?.size() ?: 0).toString()
        })
        listeners.add(db.collection("expenses").whereEqualTo("contractorId", uid).addSnapshotListener { snap, error ->
            if (error == null) {
                val spent = snap?.documents?.sumOf { it.getLong("amount") ?: 0L } ?: 0L
                findViewById<TextView>(R.id.dashboardTotalExpense).text = UiKit.money(spent)
            }
        })
        listeners.add(db.collection("materials").whereEqualTo("contractorId", uid).addSnapshotListener { snap, error ->
            if (error == null) {
                val low = snap?.documents?.count { doc ->
                    (doc.getLong("quantity") ?: 0L) <= (doc.getLong("minimumStock") ?: 0L)
                } ?: 0
                findViewById<TextView>(R.id.dashboardLowStock).text = low.toString()
            }
        })
    }

    private fun renderProjects() {
        if (!::projectsHolder.isInitialized) return
        projectsHolder.removeAllViews()
        val uid = auth.currentUser?.uid ?: return
        findViewById<View>(R.id.dashboardEmptyProjects).visibility =
            if (projects.isEmpty()) View.VISIBLE else View.GONE
        projects.take(6).forEach { project ->
            val card = LayoutInflater.from(this).inflate(R.layout.item_dashboard_project, projectsHolder, false)
            card.findViewById<TextView>(R.id.dashboardProjectTitle).text = project.name
            card.findViewById<TextView>(R.id.dashboardProjectMeta).text =
                "${project.location}  •  ${project.status}"
            card.findViewById<TextView>(R.id.dashboardProjectProgress).text =
                "${project.completion}% complete"
            card.findViewById<ProgressBar>(R.id.dashboardProjectBar).progress = project.completion
            val cover = SitePhotoStore.cover(this, uid, project.id)
            if (cover != null) {
                val bounds = BitmapFactory.Options().apply { inSampleSize = 3 }
                card.findViewById<ImageView>(R.id.dashboardProjectImage).apply {
                    visibility = View.VISIBLE
                    setImageBitmap(BitmapFactory.decodeFile(cover.absolutePath, bounds))
                }
            }
            card.setOnClickListener { UiKit.go(this, ProjectDetailsActivity::class.java, project.id) }
            projectsHolder.addView(card)
        }
    }

    private fun chooseProjectFor(title: String, destination: Class<*>) {
        val eligible = projects.filter { it.status != "Archived" }
        if (eligible.isEmpty()) { UiKit.toast(this, "Create a project first"); return }
        if (eligible.size == 1) { UiKit.go(this, destination, eligible.first().id); return }
        AlertDialog.Builder(this).setTitle("$title • choose project")
            .setItems(eligible.map { it.name }.toTypedArray()) { _, which ->
                UiKit.go(this, destination, eligible[which].id)
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showAccountDialog() {
        val email = auth.currentUser?.email ?: "No email available"
        AlertDialog.Builder(this)
            .setTitle("Contractor account")
            .setMessage("Signed in as $email\n\nUse Sign out to return to the welcome page.")
            .setPositiveButton("Done", null)
            .setNegativeButton("Sign out") { _, _ -> auth.signOut(); goHome() }
            .show()
    }

    override fun onStop() { super.onStop(); listeners.forEach { it.remove() }; listeners.clear() }

    private fun goHome() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }); finish()
    }
}
