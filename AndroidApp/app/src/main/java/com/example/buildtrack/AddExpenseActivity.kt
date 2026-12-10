
package com.example.buildtrack

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale

class AddExpenseActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvProjectName: TextView
    private lateinit var spCategory: Spinner
    private lateinit var etDescription: EditText
    private lateinit var etAmount: EditText
    private lateinit var btnDate: Button
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button
    private lateinit var progressProject: ProgressBar

    private var receiptImage = ""
    private val receiptPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val encoded = ImageCodec.encode(this, uri)
            if (encoded == null) showMessage("Receipt image too large; choose another")
            else {
                receiptImage = encoded
                ImageCodec.decode(encoded)?.let { findViewById<ImageView>(R.id.ivReceiptPreview).setImageBitmap(it) }
            }
        }
    }
    private var projectId = ""
    private var expenseDate: String? = null

    private val categories = listOf(
        "Materials",
        "Labor",
        "Equipment",
        "Transport",
        "Other"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_add_expense)
        PremiumUi.decorate(this)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Receive the selected project ID
        projectId = intent.getStringExtra("projectId").orEmpty()

        if (projectId.isBlank()) {
            showMessage("Invalid project ID")
            finish()
            return
        }

        // Connect XML components
        tvProjectName =
            findViewById(R.id.tvExpenseProjectName)

        spCategory =
            findViewById(R.id.spExpenseCategory)

        etDescription =
            findViewById(R.id.etExpenseDescription)

        etAmount =
            findViewById(R.id.etExpenseAmount)

        btnDate =
            findViewById(R.id.btnChooseExpenseDate)

        btnSave =
            findViewById(R.id.btnSaveExpense)

        btnCancel =
            findViewById(R.id.btnCancelExpense)

        progressProject =
            findViewById(R.id.progressExpenseProject)

        // Set up expense category dropdown
        val categoryAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        )

        categoryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spCategory.adapter = categoryAdapter

        // Set default expense date to today
        val today = Calendar.getInstance()

        expenseDate = formatDate(
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH),
            today.get(Calendar.DAY_OF_MONTH)
        )

        btnDate.text = expenseDate

        // Open calendar
        btnDate.setOnClickListener {
            openDatePicker()
        }

        findViewById<Button>(R.id.btnPickReceipt).setOnClickListener { receiptPicker.launch("image/*") }

        // Save expense
        btnSave.setOnClickListener {
            saveExpense()
        }

        // Cancel expense creation
        btnCancel.setOnClickListener {
            finish()
        }

        // Load and verify the selected project
        loadProject()
    }

    private fun loadProject() {

        val user = auth.currentUser

        if (user == null) {
            showMessage("Please login first")
            finish()
            return
        }

        btnSave.isEnabled = false
        progressProject.visibility = View.VISIBLE

        db.collection("projects")
            .document(projectId)
            .get()
            .addOnSuccessListener { document ->

                progressProject.visibility = View.GONE

                if (!document.exists()) {
                    showMessage("Project not found")
                    finish()
                    return@addOnSuccessListener
                }

                // Check project ownership
                val contractorId =
                    document.getString("contractorId")

                if (contractorId != user.uid) {
                    showMessage("Access denied")
                    finish()
                    return@addOnSuccessListener
                }

                val projectName =
                    document.getString("name")
                        ?: "Unnamed Project"

                tvProjectName.text =
                    "Project: $projectName"

                // Enable Save only after verification
                btnSave.isEnabled = true
            }
            .addOnFailureListener { error ->

                progressProject.visibility = View.GONE

                Log.e(
                    "BuildTrackExpense",
                    "Failed to load project",
                    error
                )

                showMessage(
                    "Failed to load project: ${error.localizedMessage}"
                )
            }
    }

    private fun openDatePicker() {

        val calendar = Calendar.getInstance()

        val currentDate = expenseDate

        if (currentDate != null) {

            val parts = currentDate.split("-")

            if (parts.size == 3) {

                val year = parts[0].toIntOrNull()
                val month = parts[1].toIntOrNull()
                val day = parts[2].toIntOrNull()

                if (year != null &&
                    month != null &&
                    day != null &&
                    month in 1..12 &&
                    day in 1..31) {

                    calendar.set(year, month - 1, day)
                }
            }
        }

        DatePickerDialog(
            this,
            { _, year, month, day ->

                expenseDate = formatDate(
                    year,
                    month,
                    day
                )

                btnDate.text = expenseDate
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun formatDate(
        year: Int,
        month: Int,
        day: Int
    ): String {

        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            year,
            month + 1,
            day
        )
    }

    private fun saveExpense() {

        val category =
            spCategory.selectedItem.toString()

        val description =
            etDescription.text.toString().trim()

        val amount =
            etAmount.text.toString().trim().toLongOrNull()

        val date = expenseDate

        // Validate description
        if (description.isBlank() ||
            description.length > 200) {

            etDescription.error =
                "Enter a description of up to 200 characters"

            etDescription.requestFocus()
            return
        }

        // Validate amount
        if (amount == null || amount <= 0L) {

            etAmount.error =
                "Enter a valid amount greater than zero"

            etAmount.requestFocus()
            return
        }

        // Validate date
        if (date == null) {
            showMessage("Please select an expense date")
            return
        }

        // Check current Firebase user
        val user = auth.currentUser

        if (user == null) {
            showMessage("Please login first")
            return
        }

        // Prevent repeated taps
        btnSave.isEnabled = false
        btnSave.text = "Saving Expense..."

        // Prepare Firestore expense document
        val expenseData = hashMapOf<String, Any>(
            "projectId" to projectId,
            "contractorId" to user.uid,
            "category" to category,
            "description" to description,
            "amount" to amount,
            "expenseDate" to date,
            "createdAt" to FieldValue.serverTimestamp()
        )

        if (receiptImage.isNotBlank()) expenseData["receiptImageBase64"] = receiptImage

        // Save the expense in Firestore
        db.collection("expenses")
            .add(expenseData)
            .addOnSuccessListener { document ->

                Log.d(
                    "BuildTrackExpense",
                    "Expense created: ${document.id}"
                )

                showMessage(
                    "Expense saved successfully!"
                )

                // Return to Project Details
                finish()
            }
            .addOnFailureListener { error ->

                Log.e(
                    "BuildTrackExpense",
                    "Failed to save expense",
                    error
                )

                showMessage(
                    "Failed to save: ${error.localizedMessage}"
                )

                btnSave.isEnabled = true
                btnSave.text = "Save Expense"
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
