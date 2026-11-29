
package com.example.buildtrack

import android.content.Intent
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

    private var projectListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_project_details)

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

        // Return to Projects
        findViewById<Button>(R.id.btnBackToProjects)
            .setOnClickListener {
                finish()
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
        btnEdit.isEnabled = false
        btnAddExpense.isEnabled = false
        btnViewExpenses.isEnabled = false
        btnManageMaterials.isEnabled = false

        progressLoading.visibility = View.VISIBLE

        projectListener?.remove()

        projectListener = db.collection("projects")
            .document(projectId)
            .addSnapshotListener { document, error ->

                progressLoading.visibility = View.GONE

                if (error != null) {

                    btnEdit.isEnabled = false
                    btnAddExpense.isEnabled = false
                    btnViewExpenses.isEnabled = false
                    btnManageMaterials.isEnabled = false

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
                btnEdit.isEnabled = true
                btnAddExpense.isEnabled = true
                btnViewExpenses.isEnabled = true
                btnManageMaterials.isEnabled = true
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
