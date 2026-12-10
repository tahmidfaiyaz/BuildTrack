
package com.example.buildtrack

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale

class EditProjectActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var etName: EditText
    private lateinit var etLocation: EditText
    private lateinit var etBudget: EditText
    private lateinit var etProgress: EditText

    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var btnSave: Button

    private lateinit var statusSpinner: Spinner
    private lateinit var progressLoading: ProgressBar

    private var projectId = ""
    private var startDate: String? = null
    private var endDate: String? = null

    private val statuses = listOf(
        "Planned",
        "Ongoing",
        "Delayed",
        "Completed",
        "Archived"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_edit_project)
        PremiumUi.decorate(this)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        projectId = intent.getStringExtra("projectId").orEmpty()

        if (projectId.isBlank()) {
            showMessage("Invalid project ID")
            finish()
            return
        }

        etName = findViewById(R.id.etEditProjectName)
        etLocation = findViewById(R.id.etEditProjectLocation)
        etBudget = findViewById(R.id.etEditProjectBudget)
        etProgress = findViewById(R.id.etProgressPercent)

        btnStartDate = findViewById(R.id.btnEditStartDate)
        btnEndDate = findViewById(R.id.btnEditEndDate)
        btnSave = findViewById(R.id.btnSaveChanges)

        statusSpinner = findViewById(R.id.spProjectStatus)
        progressLoading = findViewById(R.id.progressEditLoading)

        // Set up the project status dropdown
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statuses
        )

        statusAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        statusSpinner.adapter = statusAdapter

        // Date picker buttons
        btnStartDate.setOnClickListener {
            openDatePicker(true)
        }

        btnEndDate.setOnClickListener {
            openDatePicker(false)
        }

        // Save button
        btnSave.setOnClickListener {
            saveChanges()
        }

        // Cancel button
        findViewById<Button>(R.id.btnCancelEdit)
            .setOnClickListener {
                finish()
            }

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
        progressLoading.visibility = View.VISIBLE

        // Load existing values from Firestore
        db.collection("projects")
            .document(projectId)
            .get()
            .addOnSuccessListener { document ->

                progressLoading.visibility = View.GONE

                if (!document.exists()) {
                    showMessage("Project not found")
                    finish()
                    return@addOnSuccessListener
                }

                if (document.getString("contractorId") != user.uid) {
                    showMessage("Access denied")
                    finish()
                    return@addOnSuccessListener
                }

                etName.setText(
                    document.getString("name") ?: ""
                )

                etLocation.setText(
                    document.getString("location") ?: ""
                )

                etBudget.setText(
                    (document.getLong("budget") ?: 0L)
                        .toString()
                )

                etProgress.setText(
                    (document.getLong("completionPercent") ?: 0L)
                        .toString()
                )

                startDate = document.getString("startDate")
                endDate = document.getString("endDate")

                btnStartDate.text =
                    startDate ?: "Select Start Date"

                btnEndDate.text =
                    endDate ?: "Select End Date"

                val currentStatus =
                    document.getString("status") ?: "Planned"

                val position = statuses.indexOf(currentStatus)

                statusSpinner.setSelection(
                    if (position >= 0) position else 0
                )

                btnSave.isEnabled = true
            }
            .addOnFailureListener { error ->

                progressLoading.visibility = View.GONE

                showMessage(
                    "Failed to load project: ${error.localizedMessage}"
                )
            }
    }

    private fun openDatePicker(isStartDate: Boolean) {

        val calendar = Calendar.getInstance()

        // Start calendar from previously selected date
        val existingDate =
            if (isStartDate) startDate else endDate

        if (existingDate != null) {

            val parts = existingDate.split("-")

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

    private fun saveChanges() {

        val name = etName.text.toString().trim()
        val location = etLocation.text.toString().trim()

        val budget =
            etBudget.text.toString().trim().toLongOrNull()

        val completion =
            etProgress.text.toString().trim().toLongOrNull()

        val start = startDate
        val end = endDate

        val status =
            statusSpinner.selectedItem.toString()

        // Validate name
        if (name.isBlank() || name.length > 100) {
            etName.error =
                "Enter a name of up to 100 characters"
            return
        }

        // Validate location
        if (location.isBlank() || location.length > 200) {
            etLocation.error =
                "Enter a location of up to 200 characters"
            return
        }

        // Validate budget
        if (budget == null || budget <= 0) {
            etBudget.error = "Enter a valid budget"
            return
        }

        // Validate progress
        if (completion == null || completion !in 0L..100L) {
            etProgress.error = "Enter a value from 0 to 100"
            return
        }

        // Validate dates
        if (start == null || end == null) {
            showMessage("Please select both dates")
            return
        }

        if (start > end) {
            showMessage("End date cannot be before start date")
            return
        }

        // Check login
        val user = auth.currentUser

        if (user == null) {
            showMessage("Please login first")
            finish()
            return
        }

        // Prevent repeated Save taps
        btnSave.isEnabled = false
        btnSave.text = "Saving Changes..."

        // Update only editable project fields
        val updates = hashMapOf<String, Any>(
            "name" to name,
            "location" to location,
            "budget" to budget,
            "startDate" to start,
            "endDate" to end,
            "status" to status,
            "completionPercent" to completion,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("projects")
            .document(projectId)
            .update(updates)
            .addOnSuccessListener {

                showMessage("Project updated successfully!")

                // Return to the existing Details Activity
                finish()
            }
            .addOnFailureListener { error ->

                showMessage(
                    "Update failed: ${error.localizedMessage}"
                )

                btnSave.isEnabled = true
                btnSave.text = "Save Changes"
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
