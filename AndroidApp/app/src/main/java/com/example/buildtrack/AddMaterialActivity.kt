
package com.example.buildtrack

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
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AddMaterialActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvProject: TextView
    private lateinit var etName: EditText
    private lateinit var etQuantity: EditText
    private lateinit var etMinimum: EditText
    private lateinit var etDailyUsage: EditText
    private lateinit var spUnit: Spinner
    private lateinit var btnSave: Button
    private lateinit var progressLoading: ProgressBar

    private var projectId = ""

    private val units = listOf(
        "Bags",
        "Kg",
        "Pieces",
        "Liters",
        "Tons",
        "Cubic meters",
        "Bundles"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_add_material)
        PremiumUi.decorate(this)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        projectId = intent.getStringExtra("projectId").orEmpty()

        if (projectId.isBlank()) {
            showMessage("Invalid project ID")
            finish()
            return
        }

        tvProject = findViewById(R.id.tvAddMaterialProject)
        etName = findViewById(R.id.etMaterialName)
        etQuantity = findViewById(R.id.etMaterialQuantity)
        etMinimum = findViewById(R.id.etMaterialMinimum)
        etDailyUsage = findViewById(R.id.etMaterialDailyUsage)
        spUnit = findViewById(R.id.spMaterialUnit)
        btnSave = findViewById(R.id.btnSaveMaterial)

        progressLoading =
            findViewById(R.id.progressAddMaterial)

        // Set up unit dropdown
        val unitAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            units
        )

        unitAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spUnit.adapter = unitAdapter

        // Save button
        btnSave.setOnClickListener {
            saveMaterial()
        }

        // Cancel button
        findViewById<Button>(R.id.btnCancelMaterial)
            .setOnClickListener {
                finish()
            }

        loadProject()
    }

    private fun loadProject() {

        val user = auth.currentUser

        if (user == null) {
            showMessage("Please log in first")
            finish()
            return
        }

        btnSave.isEnabled = false
        progressLoading.visibility = View.VISIBLE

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

                val name =
                    document.getString("name")
                        ?: "Unnamed Project"

                tvProject.text = "Project: $name"

                btnSave.isEnabled = true
            }
            .addOnFailureListener { error ->

                progressLoading.visibility = View.GONE

                showMessage(
                    "Failed to load project: ${error.localizedMessage}"
                )
            }
    }

    private fun saveMaterial() {

        val name = etName.text.toString().trim()
        val unit = spUnit.selectedItem.toString()

        val quantity =
            etQuantity.text.toString().trim().toLongOrNull()

        val minimum =
            etMinimum.text.toString().trim().toLongOrNull()

        // Validate name
        if (name.isBlank() || name.length > 100) {
            etName.error =
                "Enter a name of up to 100 characters"
            etName.requestFocus()
            return
        }

        // Validate initial quantity
        if (quantity == null || quantity < 0L) {
            etQuantity.error =
                "Enter a quantity of 0 or greater"
            etQuantity.requestFocus()
            return
        }

        // Validate minimum stock
        if (minimum == null || minimum < 0L) {
            etMinimum.error =
                "Enter a minimum stock level of 0 or greater"
            etMinimum.requestFocus()
            return
        }

        val usage = etDailyUsage.text.toString().trim().ifBlank { "0" }.toLongOrNull()
        if (usage == null || usage < 0L) {
            etDailyUsage.error = "Enter daily usage (0 or greater)"
            return
        }
        val user = auth.currentUser

        if (user == null) {
            showMessage("Please log in first")
            return
        }

        btnSave.isEnabled = false
        btnSave.text = "Saving Material..."

        val materialData = hashMapOf<String, Any>(
            "projectId" to projectId,
            "contractorId" to user.uid,
            "name" to name,
            "unit" to unit,
            "quantity" to quantity,
            "minimumStock" to minimum,
            "dailyUsage" to usage,
            "simulationDay" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        db.collection("materials")
            .add(materialData)
            .addOnSuccessListener { document ->

                Log.d(
                    "BuildTrackInventory",
                    "Material created: ${document.id}"
                )

                showMessage("Material added successfully!")

                // Return to Inventory Activity
                finish()
            }
            .addOnFailureListener { error ->

                Log.e(
                    "BuildTrackInventory",
                    "Failed to create material",
                    error
                )

                showMessage(
                    "Failed to save: ${error.localizedMessage}"
                )

                btnSave.isEnabled = true
                btnSave.text = "Save Material"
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
