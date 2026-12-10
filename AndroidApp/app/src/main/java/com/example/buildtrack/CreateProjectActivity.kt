
package com.example.buildtrack

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale

class CreateProjectActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var etName: EditText
    private lateinit var etLocation: EditText
    private lateinit var etBudget: EditText

    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button

    private var startDate: String? = null
    private var endDate: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_create_project)
        PremiumUi.decorate(this)

        // Initialize Firebase
        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        // Connect XML components
        etName = findViewById(R.id.etProjectName)
        etLocation = findViewById(R.id.etProjectLocation)
        etBudget = findViewById(R.id.etProjectBudget)

        btnStartDate = findViewById(R.id.btnStartDate)
        btnEndDate = findViewById(R.id.btnEndDate)

        btnSave = findViewById(R.id.btnSaveProject)
        btnCancel = findViewById(R.id.btnCancelProject)

        // Select start date
        btnStartDate.setOnClickListener {
            openDatePicker(true)
        }

        // Select end date
        btnEndDate.setOnClickListener {
            openDatePicker(false)
        }

        // Save project
        btnSave.setOnClickListener {
            saveProject()
        }

        // Cancel and return
        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun openDatePicker(isStartDate: Boolean) {

        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedDate = String.format(
                    Locale.US,
                    "%04d-%02d-%02d",
                    year,
                    month + 1,
                    day
                )

                if (isStartDate) {
                    startDate = selectedDate
                    btnStartDate.text = selectedDate
                } else {
                    endDate = selectedDate
                    btnEndDate.text = selectedDate
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun saveProject() {

        // Get input values
        val name = etName.text.toString().trim()
        val location = etLocation.text.toString().trim()
        val budgetText = etBudget.text.toString().trim()

        val budget = budgetText.toLongOrNull()

        // Validate name
        if (name.isEmpty()) {
            etName.error = "Enter project name"
            etName.requestFocus()
            return
        }

        // Validate location
        if (location.isEmpty()) {
            etLocation.error = "Enter project location"
            etLocation.requestFocus()
            return
        }

        // Validate budget
        if (budget == null || budget <= 0) {
            etBudget.error = "Enter a valid budget"
            etBudget.requestFocus()
            return
        }

        // Validate dates
        val start = startDate
        val end = endDate

        if (start == null || end == null) {
            showMessage("Please select both dates")
            return
        }

        if (start > end) {
            showMessage("End date cannot be before start date")
            return
        }

        // Get currently logged-in user
        val user = auth.currentUser

        if (user == null) {
            showMessage("Please login first")
            return
        }

        // Prevent duplicate submissions
        btnSave.isEnabled = false
        btnSave.text = "Saving Project..."

        // Create Firestore data
        val projectData = hashMapOf<String, Any>(
            "name" to name,
            "location" to location,
            "budget" to budget,
            "startDate" to start,
            "endDate" to end,
            "status" to "Planned",
            "completionPercent" to 0L,
            "contractorId" to user.uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

        // Upload data to Firestore
        db.collection("projects")
            .add(projectData)

            .addOnSuccessListener { document ->

                Log.d(
                    "BuildTrack",
                    "Project created: ${document.id}"
                )

                showMessage("Project created successfully!")

                // Explicitly return to Contractor Dashboard
                val intent = Intent(
                    this,
                    ContractorDashboardActivity::class.java
                )

                intent.flags =
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP

                startActivity(intent)
                finish()
            }

            .addOnFailureListener { error ->

                Log.e(
                    "BuildTrack",
                    "Error saving project",
                    error
                )

                showMessage(
                    "Failed to save: ${error.localizedMessage}"
                )

                // Enable retry
                btnSave.isEnabled = true
                btnSave.text = "Save Project"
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
