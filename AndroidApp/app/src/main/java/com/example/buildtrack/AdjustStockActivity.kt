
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
import com.google.firebase.firestore.ListenerRegistration

class AdjustStockActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvMaterialName: TextView
    private lateinit var tvCurrentStock: TextView
    private lateinit var spAction: Spinner
    private lateinit var etAdjustment: EditText
    private lateinit var btnUpdate: Button
    private lateinit var progressLoading: ProgressBar

    private var projectId = ""
    private var materialId = ""

    private var materialListener: ListenerRegistration? = null

    private val actions = listOf(
        "Stock In",
        "Stock Out"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_adjust_stock)
        PremiumUi.decorate(this)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        projectId = intent.getStringExtra("projectId").orEmpty()
        materialId = intent.getStringExtra("materialId").orEmpty()

        if (projectId.isBlank() || materialId.isBlank()) {
            showMessage("Invalid material or project ID")
            finish()
            return
        }

        tvMaterialName =
            findViewById(R.id.tvAdjustMaterialName)

        tvCurrentStock =
            findViewById(R.id.tvAdjustCurrentStock)

        spAction =
            findViewById(R.id.spStockAction)

        etAdjustment =
            findViewById(R.id.etStockAdjustment)

        btnUpdate =
            findViewById(R.id.btnApplyStockAdjustment)

        progressLoading =
            findViewById(R.id.progressStockLoading)

        // Configure Stock In / Stock Out dropdown
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            actions
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spAction.adapter = adapter

        // Apply stock adjustment
        btnUpdate.setOnClickListener {
            adjustStock()
        }

        // Return without changing stock
        findViewById<Button>(R.id.btnCancelStockAdjustment)
            .setOnClickListener {
                finish()
            }
    }

    override fun onStart() {
        super.onStart()
        listenToMaterial()
    }

    private fun listenToMaterial() {

        val user = auth.currentUser

        if (user == null) {
            showMessage("Please log in first")
            finish()
            return
        }

        btnUpdate.isEnabled = false
        progressLoading.visibility = View.VISIBLE

        materialListener?.remove()

        materialListener = db.collection("materials")
            .document(materialId)
            .addSnapshotListener { document, error ->

                progressLoading.visibility = View.GONE

                if (error != null) {
                    btnUpdate.isEnabled = false

                    showMessage(
                        "Unable to load material: ${error.localizedMessage}"
                    )

                    return@addSnapshotListener
                }

                if (document == null || !document.exists()) {
                    showMessage("Material not found")
                    finish()
                    return@addSnapshotListener
                }

                // Verify contractor and project
                val ownerId =
                    document.getString("contractorId")

                val linkedProjectId =
                    document.getString("projectId")

                if (ownerId != user.uid ||
                    linkedProjectId != projectId) {

                    showMessage("Access denied")
                    finish()
                    return@addSnapshotListener
                }

                val name =
                    document.getString("name") ?: "Material"

                val unit =
                    document.getString("unit") ?: ""

                val quantity =
                    document.getLong("quantity") ?: 0L

                tvMaterialName.text = name

                tvCurrentStock.text =
                    "Available stock: $quantity $unit"

                btnUpdate.isEnabled = true
            }
    }

    private fun adjustStock() {

        val amount =
            etAdjustment.text.toString()
                .trim()
                .toLongOrNull()

        // Quantity must be positive
        if (amount == null || amount <= 0L) {
            etAdjustment.error =
                "Enter a quantity greater than zero"

            etAdjustment.requestFocus()
            return
        }

        val isStockIn =
            spAction.selectedItem.toString() == "Stock In"

        val user = auth.currentUser

        if (user == null) {
            showMessage("Please log in first")
            return
        }

        btnUpdate.isEnabled = false
        btnUpdate.text = "Updating Stock..."

        val materialRef =
            db.collection("materials").document(materialId)

        val movementRef = db.collection("stock_transactions").document()

        // Read and update stock atomically
        db.runTransaction { transaction ->

            val document = transaction.get(materialRef)

            if (!document.exists()) {
                throw IllegalStateException(
                    "Material no longer exists"
                )
            }

            // Verify ownership again
            if (document.getString("contractorId") != user.uid ||
                document.getString("projectId") != projectId) {

                throw IllegalStateException(
                    "You cannot modify this material"
                )
            }

            val currentQuantity =
                document.getLong("quantity")
                    ?: throw IllegalStateException(
                        "Material quantity is missing"
                    )

            val newQuantity: Long

            if (isStockIn) {

                // Protect against number overflow
                if (amount > Long.MAX_VALUE - currentQuantity) {
                    throw IllegalStateException(
                        "Quantity is too large"
                    )
                }

                newQuantity = currentQuantity + amount

            } else {

                // Don't allow more stock out than available
                if (amount > currentQuantity) {
                    throw IllegalStateException(
                        "Not enough stock. Available: $currentQuantity"
                    )
                }

                newQuantity = currentQuantity - amount
            }

            val updates = hashMapOf<String, Any>(
                "quantity" to newQuantity,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            transaction.update(materialRef, updates)
            val movement = hashMapOf<String,Any>(
                "projectId" to projectId,
                "contractorId" to user.uid,
                "materialId" to materialId,
                "type" to (if (isStockIn) "Stock In" else "Stock Out"),
                "quantity" to amount,
                "date" to UiKit.today(),
                "notes" to "Manual stock adjustment",
                "createdAt" to FieldValue.serverTimestamp()
            )
            transaction.set(movementRef, movement)

            // Capture the crossing; notification is sent only after the transaction succeeds.
            Triple(newQuantity, currentQuantity, document.getLong("minimumStock") ?: 0L)
        }
            .addOnSuccessListener { result ->
                val newQuantity = result.first
                StockNotifications.notifyIfCrossed(this, projectId,
                    tvMaterialName.text.toString(), result.second, result.first, result.third)

                Log.d(
                    "BuildTrackInventory",
                    "Stock updated to $newQuantity"
                )

                showMessage(
                    "Stock updated successfully! New quantity: $newQuantity"
                )

                finish()
            }
            .addOnFailureListener { error ->

                Log.e(
                    "BuildTrackInventory",
                    "Stock update failed",
                    error
                )

                showMessage(
                    "Update failed: ${error.localizedMessage}"
                )

                btnUpdate.isEnabled = true
                btnUpdate.text = "Update Stock"
            }
    }

    override fun onStop() {
        super.onStop()

        materialListener?.remove()
        materialListener = null
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
