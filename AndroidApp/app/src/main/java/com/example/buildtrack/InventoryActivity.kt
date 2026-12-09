
package com.example.buildtrack

import android.content.Intent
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

class InventoryActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvProjectName: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var progressLoading: ProgressBar
    private lateinit var recyclerMaterials: RecyclerView
    private lateinit var btnAddMaterial: Button

    private lateinit var materialAdapter: MaterialAdapter

    private var projectId = ""
    private var projectVerified = false

    private var projectListener: ListenerRegistration? = null
    private var materialListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_inventory)
        PremiumUi.decorate(this)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Receive project ID from Project Details
        projectId = intent.getStringExtra("projectId").orEmpty()

        if (projectId.isBlank()) {
            showMessage("Invalid project ID")
            finish()
            return
        }

        // Connect XML elements
        tvProjectName =
            findViewById(R.id.tvInventoryProjectName)

        tvSummary =
            findViewById(R.id.tvInventorySummary)

        tvEmpty =
            findViewById(R.id.tvInventoryEmpty)

        progressLoading =
            findViewById(R.id.progressInventory)

        recyclerMaterials =
            findViewById(R.id.recyclerMaterials)

        btnAddMaterial =
            findViewById(R.id.btnAddMaterial)

        // Set up RecyclerView
        materialAdapter = MaterialAdapter(
            onMaterialClick = { material ->
                openMaterial(AdjustStockActivity::class.java, material.id)
            },
            onUsageClick = { material ->
                openMaterial(MaterialUsageActivity::class.java, material.id)
            }
        )

        recyclerMaterials.layoutManager =
            LinearLayoutManager(this)

        recyclerMaterials.adapter = materialAdapter

        // Open Add Material
        btnAddMaterial.setOnClickListener {

            if (projectVerified) {
                val intent = Intent(
                    this,
                    AddMaterialActivity::class.java
                )

                intent.putExtra("projectId", projectId)

                startActivity(intent)
            }
        }

        findViewById<Button>(R.id.btnStockHistory).setOnClickListener {
            UiKit.go(this,StockHistoryActivity::class.java,projectId)
        }
        findViewById<Button>(R.id.btnMaterialPurchases).setOnClickListener {
            UiKit.go(this,PurchasesActivity::class.java,projectId)
        }

        // Return to Project Details
        findViewById<Button>(R.id.btnBackFromInventory)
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
            showMessage("Please log in first")
            finish()
            return
        }

        projectVerified = false
        btnAddMaterial.isEnabled = false
        progressLoading.visibility = View.VISIBLE

        projectListener?.remove()
        materialListener?.remove()

        projectListener = null
        materialListener = null

        // Verify the selected construction project
        projectListener = db.collection("projects")
            .document(projectId)
            .addSnapshotListener { document, error ->

                if (error != null) {
                    progressLoading.visibility = View.GONE
                    showMessage(
                        "Project error: ${error.localizedMessage}"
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
                    document.getString("name") ?: "Unnamed Project"

                tvProjectName.text = "Project: $name"

                // Start the material listener only once
                if (!projectVerified) {
                    projectVerified = true
                    btnAddMaterial.isEnabled = true
                    listenToMaterials(user.uid)
                }
            }
    }

    private fun listenToMaterials(userId: String) {

        progressLoading.visibility = View.VISIBLE

        materialListener?.remove()

        // Only materials belonging to this project and user
        materialListener = db.collection("materials")
            .whereEqualTo("projectId", projectId)
            .whereEqualTo("contractorId", userId)
            .addSnapshotListener { snapshot, error ->

                progressLoading.visibility = View.GONE

                if (error != null) {
                    tvEmpty.text =
                        "Unable to load materials."

                    tvEmpty.visibility = View.VISIBLE
                    recyclerMaterials.visibility = View.GONE

                    showMessage(
                        "Material error: ${error.localizedMessage}"
                    )
                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    return@addSnapshotListener
                }

                val materials = snapshot.documents.map { document ->

                    Material(
                        id = document.id,
                        name = document.getString("name") ?: "",
                        unit = document.getString("unit") ?: "",
                        quantity =
                            document.getLong("quantity") ?: 0L,
                        minimumStock =
                            document.getLong("minimumStock") ?: 0L,
                        dailyUsage = document.getLong("dailyUsage") ?: 0L,
                        simulationDay = document.getLong("simulationDay") ?: 0L,
                        createdAtSeconds =
                            document.getTimestamp("createdAt")
                                ?.seconds ?: 0L
                    )
                }.sortedBy {
                    it.name.lowercase()
                }

                materialAdapter.updateMaterials(materials)

                val lowStockCount = materials.count {
                    it.quantity <= it.minimumStock
                }

                tvSummary.text =
                    "${materials.size} materials | $lowStockCount low/out of stock"

                if (materials.isEmpty()) {
                    tvEmpty.text =
                        "No materials yet. Add your first material."

                    tvEmpty.visibility = View.VISIBLE
                    recyclerMaterials.visibility = View.GONE
                } else {
                    tvEmpty.visibility = View.GONE
                    recyclerMaterials.visibility = View.VISIBLE
                }
            }
    }

    override fun onStop() {
        super.onStop()

        // Stop listeners when screen isn't visible
        projectListener?.remove()
        materialListener?.remove()

        projectListener = null
        materialListener = null

        projectVerified = false
        btnAddMaterial.isEnabled = false
    }

    private fun openMaterial(activity: Class<*>, materialId: String) {
        startActivity(Intent(this, activity)
            .putExtra("projectId", projectId)
            .putExtra("materialId", materialId))
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
