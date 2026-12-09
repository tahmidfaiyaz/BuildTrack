
package com.example.buildtrack

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.NumberFormat
import java.util.Locale

class ExpensesActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvProjectName: TextView
    private lateinit var tvTotalBudget: TextView
    private lateinit var tvTotalSpent: TextView
    private lateinit var tvRemaining: TextView
    private lateinit var tvExpenseCount: TextView
    private lateinit var tvEmpty: TextView

    private lateinit var progressLoading: ProgressBar
    private lateinit var recyclerExpenses: RecyclerView
    private lateinit var btnAddExpense: Button

    private lateinit var expenseAdapter: ExpenseAdapter

    private var projectId = ""
    private var projectBudget = 0L

    private var projectVerified = false
    private var currentExpenses: List<Expense> = emptyList()

    private var projectListener: ListenerRegistration? = null
    private var expenseListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_expenses)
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

        // Connect screen components
        tvProjectName =
            findViewById(R.id.tvExpensesProjectName)

        tvTotalBudget =
            findViewById(R.id.tvExpenseTotalBudget)

        tvTotalSpent =
            findViewById(R.id.tvExpenseTotalSpent)

        tvRemaining =
            findViewById(R.id.tvExpenseRemaining)

        tvExpenseCount =
            findViewById(R.id.tvExpenseCount)

        tvEmpty =
            findViewById(R.id.tvExpensesEmpty)

        progressLoading =
            findViewById(R.id.progressExpensesLoading)

        recyclerExpenses =
            findViewById(R.id.recyclerExpenses)

        btnAddExpense =
            findViewById(R.id.btnAddExpenseFromDashboard)

        // Configure expense RecyclerView
        expenseAdapter = ExpenseAdapter()

        recyclerExpenses.layoutManager =
            LinearLayoutManager(this)

        recyclerExpenses.adapter = expenseAdapter

        // Add expense for the selected project
        btnAddExpense.setOnClickListener {

            if (projectVerified) {

                val intent = Intent(
                    this,
                    AddExpenseActivity::class.java
                )

                intent.putExtra("projectId", projectId)

                startActivity(intent)
            }
        }

        // Return to Project Details
        findViewById<Button>(R.id.btnBackToProjectDetails)
            .setOnClickListener {
                finish()
            }
    }

    override fun onStart() {
        super.onStart()
        listenToProject()
    }

    private fun listenToProject() {

        val user = auth.currentUser

        if (user == null) {
            showMessage("Please login first")
            finish()
            return
        }

        projectVerified = false
        btnAddExpense.isEnabled = false

        progressLoading.visibility = View.VISIBLE

        // Remove any old listeners
        projectListener?.remove()
        expenseListener?.remove()

        projectListener = null
        expenseListener = null

        // Observe the selected project
        projectListener = db.collection("projects")
            .document(projectId)
            .addSnapshotListener { document, error ->

                if (error != null) {

                    progressLoading.visibility = View.GONE

                    showMessage(
                        "Failed to load project: ${error.localizedMessage}"
                    )

                    return@addSnapshotListener
                }

                if (document == null || !document.exists()) {

                    showMessage("Project not found")
                    finish()

                    return@addSnapshotListener
                }

                // Verify that this contractor owns the project
                val contractorId =
                    document.getString("contractorId")

                if (contractorId != user.uid) {

                    showMessage("Access denied")
                    finish()

                    return@addSnapshotListener
                }

                // Get project name and budget
                val projectName =
                    document.getString("name")
                        ?: "Unnamed Project"

                projectBudget =
                    document.getLong("budget") ?: 0L

                tvProjectName.text =
                    "Project: $projectName"

                // Update budget summary
                updateSummary()

                // Start listening to expenses once verified
                if (!projectVerified) {

                    projectVerified = true
                    btnAddExpense.isEnabled = true

                    listenToExpenses(user.uid)
                }
            }
    }

    private fun listenToExpenses(userId: String) {

        progressLoading.visibility = View.VISIBLE

        expenseListener?.remove()

        // Query only expenses for this project and contractor
        expenseListener = db.collection("expenses")
            .whereEqualTo("projectId", projectId)
            .whereEqualTo("contractorId", userId)
            .addSnapshotListener { snapshot, error ->

                progressLoading.visibility = View.GONE

                if (error != null) {

                    tvEmpty.text =
                        "Unable to load expenses. Please try again."

                    tvEmpty.visibility = View.VISIBLE
                    recyclerExpenses.visibility = View.GONE

                    showMessage(
                        "Error loading expenses: ${error.localizedMessage}"
                    )

                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    return@addSnapshotListener
                }

                // Convert Firestore documents to Expense objects
                val expenseList = snapshot.documents.map { document ->

                    Expense(
                        id = document.id,

                        projectId =
                            document.getString("projectId") ?: "",

                        category =
                            document.getString("category") ?: "Other",

                        description =
                            document.getString("description") ?: "",

                        amount =
                            document.getLong("amount") ?: 0L,

                        expenseDate =
                            document.getString("expenseDate") ?: "",

                        createdAtSeconds =
                            document.getTimestamp("createdAt")
                                ?.seconds ?: 0L,
                        receiptImageBase64 =
                            document.getString("receiptImageBase64") ?: ""
                    )

                }.sortedWith(
                    compareByDescending<Expense> {
                        it.expenseDate
                    }.thenByDescending {
                        it.createdAtSeconds
                    }
                )

                // Save the latest list
                currentExpenses = expenseList

                // Refresh RecyclerView
                expenseAdapter.updateExpenses(expenseList)

                // Recalculate financial summary
                updateSummary()

                // Display empty state when needed
                if (expenseList.isEmpty()) {

                    tvEmpty.text =
                        "No expenses yet. Tap Add New Expense."

                    tvEmpty.visibility = View.VISIBLE
                    recyclerExpenses.visibility = View.GONE

                } else {

                    tvEmpty.visibility = View.GONE
                    recyclerExpenses.visibility = View.VISIBLE
                }
            }
    }

    private fun updateSummary() {

        // Calculate total spending
        val totalSpent = currentExpenses.sumOf {
            it.amount
        }

        // Remaining amount can be negative
        val remainingBudget =
            projectBudget - totalSpent

        // Update values on screen
        tvTotalBudget.text =
            "৳${formatAmount(projectBudget)}"

        tvTotalSpent.text =
            "৳${formatAmount(totalSpent)}"

        tvRemaining.text =
            "৳${formatAmount(remainingBudget)}"

        // Green if within budget, red if overspent
        if (remainingBudget < 0) {

            tvRemaining.setTextColor(
                Color.parseColor("#B42318")
            )

        } else {

            tvRemaining.setTextColor(
                Color.parseColor("#166534")
            )
        }

        val count = currentExpenses.size

        tvExpenseCount.text =
            if (count == 1) {
                "1 expense"
            } else {
                "$count expenses"
            }
    }

    private fun formatAmount(amount: Long): String {

        return NumberFormat.getNumberInstance(
            Locale("en", "IN")
        ).format(amount)
    }

    override fun onStop() {
        super.onStop()

        // Stop real-time updates when page isn't visible
        projectListener?.remove()
        expenseListener?.remove()

        projectListener = null
        expenseListener = null

        projectVerified = false
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
