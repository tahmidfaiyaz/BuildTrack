
package com.example.buildtrack

import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.ImageView
import android.app.AlertDialog
import com.google.firebase.firestore.FieldValue
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class ProjectDetailsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvName: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvBudget: TextView
    private lateinit var tvDates: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvProgress: TextView

    private lateinit var progressLoading: ProgressBar
    private lateinit var progressCompletion: ProgressBar

    private lateinit var btnEdit: Button
    private lateinit var btnAddExpense: Button
    private lateinit var btnViewExpenses: Button
    private lateinit var btnManageMaterials: Button

    private var projectId = ""
    private var isArchived = false

    private var projectListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_project_details)
        PremiumUi.decorate(this)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Receive selected project ID
        projectId = intent.getStringExtra("projectId").orEmpty()

        if (projectId.isBlank()) {
            showMessage("Invalid project ID")
            finish()
            return
        }

        // Connect XML elements
        tvName = findViewById(R.id.tvDetailName)
        tvLocation = findViewById(R.id.tvDetailLocation)
        tvBudget = findViewById(R.id.tvDetailBudget)
        tvDates = findViewById(R.id.tvDetailDates)
        tvStatus = findViewById(R.id.tvDetailStatus)
        tvProgress = findViewById(R.id.tvDetailProgress)

        progressLoading =
            findViewById(R.id.progressDetailsLoading)

        progressCompletion =
            findViewById(R.id.progressCompletion)

        btnEdit = findViewById(R.id.btnEditProject)
        btnAddExpense = findViewById(R.id.btnAddExpense)
        btnViewExpenses = findViewById(R.id.btnViewExpenses)

        btnManageMaterials =
            findViewById(R.id.btnManageMaterials)

        // Edit Project
        btnEdit.setOnClickListener {

            val intent = Intent(
                this,
                EditProjectActivity::class.java
            )

            intent.putExtra("projectId", projectId)
            startActivity(intent)
        }

        // Add Expense
        btnAddExpense.setOnClickListener {

            val intent = Intent(
                this,
                AddExpenseActivity::class.java
            )

            intent.putExtra("projectId", projectId)
            startActivity(intent)
        }

        // View Expense Dashboard
        btnViewExpenses.setOnClickListener {

            val intent = Intent(
                this,
                ExpensesActivity::class.java
            )

            intent.putExtra("projectId", projectId)
            startActivity(intent)
        }

        // Open Material Inventory
        btnManageMaterials.setOnClickListener {

            val intent = Intent(
                this,
                InventoryActivity::class.java
            )

            intent.putExtra("projectId", projectId)
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnWorkers).setOnClickListener {
            UiKit.go(this,WorkersActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnPayroll).setOnClickListener {
            UiKit.go(this,PayrollActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnTasks).setOnClickListener {
            UiKit.go(this,TasksActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnProgress).setOnClickListener {
            UiKit.go(this,ProgressActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnSuppliers).setOnClickListener {
            UiKit.go(this,SuppliersActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnIntelligence).setOnClickListener { UiKit.go(this, InsightsActivity::class.java, projectId) }
        findViewById<Button>(R.id.btnMilestones).setOnClickListener { UiKit.go(this, MilestonesActivity::class.java, projectId) }
        findViewById<Button>(R.id.btnReports).setOnClickListener {
            UiKit.go(this,ReportsActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnAlerts).setOnClickListener {
            UiKit.go(this,AlertsActivity::class.java,projectId)
        }

        findViewById<Button>(R.id.btnArchiveProject).setOnClickListener {
            val nextStatus = if (isArchived) "Planned" else "Archived"
            val message = if (isArchived)
                "Restore this project? Its records will remain intact."
            else "Archive this project? No data will be deleted. You can restore it later."
            AlertDialog.Builder(this).setTitle("Confirm Project Status")
                .setMessage(message)
                .setPositiveButton(if (isArchived) "Restore" else "Archive") { _, _ ->
                    db.collection("projects").document(projectId)
                        .update(mapOf("status" to nextStatus,"updatedAt" to FieldValue.serverTimestamp()))
                        .addOnSuccessListener { showMessage("Project $nextStatus") }
                        .addOnFailureListener { showMessage("Update failed: ${it.localizedMessage}") }
                }.setNegativeButton("Cancel",null).show()
        }

        findViewById<Button>(R.id.btnSitePhotos).setOnClickListener {
            UiKit.go(this, SitePhotosActivity::class.java, projectId)
        }

        findViewById<Button>(R.id.btnInviteStaff).setOnClickListener {
            UiKit.go(this, InviteStaffActivity::class.java, projectId)
        }

        // Return to Projects
        findViewById<Button>(R.id.btnBackToProjects)
            .setOnClickListener {
                finish()
            }
    }

    override fun onResume() {
        super.onResume()
        val uid = auth.currentUser?.uid ?: return
        val cover = SitePhotoStore.cover(this, uid, projectId)
        val image = findViewById<ImageView>(R.id.detailCoverImage)
        if (cover == null) {
            image.visibility = View.GONE
        } else {
            image.visibility = View.VISIBLE
            image.setImageBitmap(BitmapFactory.decodeFile(cover.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = 2 }))
        }
    }

    override fun onStart() {
        super.onStart()
        loadProjectDetails()
    }

    private fun loadProjectDetails() {

        val user = auth.currentUser

        if (user == null) {
            showMessage("Please log in first")
            finish()
            return
        }

        // Disable actions until project is verified
        findViewById<Button>(R.id.btnSitePhotos).isEnabled = false
        findViewById<Button>(R.id.btnInviteStaff).isEnabled = false
        btnEdit.isEnabled = false
        btnAddExpense.isEnabled = false
        btnViewExpenses.isEnabled = false
        btnManageMaterials.isEnabled = false
        findViewById<Button>(R.id.btnArchiveProject).isEnabled = false
        listOf(R.id.btnWorkers,R.id.btnPayroll,R.id.btnTasks,R.id.btnProgress,R.id.btnSuppliers,R.id.btnReports,R.id.btnAlerts,R.id.btnIntelligence,R.id.btnMilestones).forEach { findViewById<Button>(it).isEnabled = false }

        progressLoading.visibility = View.VISIBLE

        projectListener?.remove()

        projectListener = db.collection("projects")
            .document(projectId)
            .addSnapshotListener { document, error ->

                progressLoading.visibility = View.GONE

                if (error != null) {

                    findViewById<Button>(R.id.btnSitePhotos).isEnabled = false
        findViewById<Button>(R.id.btnInviteStaff).isEnabled = false
                    btnEdit.isEnabled = false
                    btnAddExpense.isEnabled = false
                    btnViewExpenses.isEnabled = false
                    btnManageMaterials.isEnabled = false
        findViewById<Button>(R.id.btnArchiveProject).isEnabled = false
        listOf(R.id.btnWorkers,R.id.btnPayroll,R.id.btnTasks,R.id.btnProgress,R.id.btnSuppliers,R.id.btnReports,R.id.btnAlerts,R.id.btnIntelligence,R.id.btnMilestones).forEach { findViewById<Button>(it).isEnabled = false }

                    showMessage(
                        "Unable to load project: ${error.localizedMessage}"
                    )

                    return@addSnapshotListener
                }

                if (document == null || !document.exists()) {
                    showMessage("Project not found")
                    finish()
                    return@addSnapshotListener
                }

                if (document.getString("contractorId") != user.uid) {
                    showMessage("Access denied")
                    finish()
                    return@addSnapshotListener
                }

                val name =
                    document.getString("name")
                        ?: "Unnamed Project"

                val location =
                    document.getString("location")
                        ?: "Not specified"

                val budget =
                    document.getLong("budget") ?: 0L

                val startDate =
                    document.getString("startDate") ?: "N/A"

                val endDate =
                    document.getString("endDate") ?: "N/A"

                val status =
                    document.getString("status") ?: "Planned"

                val completion =
                    document.getLong("completionPercent") ?: 0L

                // Display project details
                tvName.text = name

                tvLocation.text =
                    "Location: $location"

                val formattedBudget =
                    NumberFormat.getNumberInstance(
                        Locale("en", "IN")
                    ).format(budget)

                tvBudget.text =
                    "Total Budget: ৳$formattedBudget"

                tvDates.text =
                    "Start: $startDate\nEnd: $endDate"

                tvStatus.text =
                    "Status: $status"

                tvProgress.text =
                    "Completion: $completion%"

                progressCompletion.progress =
                    completion.toInt().coerceIn(0, 100)

                // Enable all project actions
                findViewById<Button>(R.id.btnSitePhotos).isEnabled = true
                findViewById<Button>(R.id.btnInviteStaff).isEnabled = status != "Archived"
                btnEdit.isEnabled = true
                btnAddExpense.isEnabled = true
                btnViewExpenses.isEnabled = true
                btnManageMaterials.isEnabled = true
                isArchived = status == "Archived"
                val archiveButton = findViewById<Button>(R.id.btnArchiveProject)
                archiveButton.isEnabled = true
                archiveButton.text = if (isArchived) "Restore Project" else "Archive Project"
                if (isArchived) {
                    btnAddExpense.isEnabled = false
                    btnViewExpenses.isEnabled = true // Existing expenses remain readable
                    btnManageMaterials.isEnabled = true // Existing inventory remains readable
                }
                listOf(R.id.btnWorkers,R.id.btnPayroll,R.id.btnTasks,R.id.btnProgress,R.id.btnSuppliers,R.id.btnReports,R.id.btnAlerts,R.id.btnIntelligence,R.id.btnMilestones).forEach { findViewById<Button>(it).isEnabled = true }
            }
    }

    override fun onStop() {
        super.onStop()

        projectListener?.remove()
        projectListener = null
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
