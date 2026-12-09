package com.example.buildtrack

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration

/** Demo action simulates ONE day per tap and writes a normal audited stock-out transaction. */
class MaterialUsageActivity : AppCompatActivity() {
    private var projectId = ""
    private var materialId = ""
    private var listener: ListenerRegistration? = null
    private lateinit var nameView: TextView
    private lateinit var currentView: TextView
    private lateinit var predictionView: TextView
    private lateinit var dayView: TextView
    private lateinit var dailyInput: EditText
    private lateinit var minimumInput: EditText
    private lateinit var leadInput: EditText
    private lateinit var coverageInput: EditText
    private var busy = false
    private lateinit var saveButton: Button
    private lateinit var simulateButton: Button
    private lateinit var progress: ProgressBar
    private var unit = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_material_usage)
        PremiumUi.decorate(this)
        projectId = intent.getStringExtra("projectId").orEmpty()
        materialId = intent.getStringExtra("materialId").orEmpty()
        if (projectId.isBlank() || materialId.isBlank() || UiKit.uid == null) {
            UiKit.toast(this, "Please select a material after logging in")
            finish(); return
        }
        nameView = findViewById(R.id.usageMaterialName)
        currentView = findViewById(R.id.usageCurrentStock)
        predictionView = findViewById(R.id.usageForecast)
        dayView = findViewById(R.id.usageSimulatedDays)
        dailyInput = findViewById(R.id.usageDailyInput)
        minimumInput = findViewById(R.id.usageMinimumInput)
        leadInput = findViewById(R.id.usageLeadInput)
        coverageInput = findViewById(R.id.usageCoverageInput)
        saveButton = findViewById(R.id.usageSave)
        simulateButton = findViewById(R.id.usageSimulate)
        progress = findViewById(R.id.usageProgress)
        saveButton.setOnClickListener { saveSettings() }
        simulateButton.setOnClickListener { simulateNextDay() }
        findViewById<Button>(R.id.usageBack).setOnClickListener { finish() }
        StockNotifications.requestPermission(this)
    }

    override fun onStart() { super.onStart(); listen() }
    private fun listen() {
        val uid = UiKit.uid ?: return
        progress.visibility = View.VISIBLE
        saveButton.isEnabled = false
        simulateButton.isEnabled = false
        listener?.remove()
        listener = UiKit.db.collection("materials").document(materialId).addSnapshotListener { doc, error ->
            progress.visibility = View.GONE
            if (error != null) { UiKit.toast(this, "Material load failed: ${error.localizedMessage}"); return@addSnapshotListener }
            if (doc == null || !doc.exists() || doc.getString("contractorId") != uid || doc.getString("projectId") != projectId) {
                UiKit.toast(this, "Material not accessible"); finish(); return@addSnapshotListener
            }
            nameView.text = doc.getString("name") ?: "Material"
            val quantity = doc.getLong("quantity") ?: 0L
            val minimum = doc.getLong("minimumStock") ?: 0L
            val usage = doc.getLong("dailyUsage") ?: 0L
            unit = doc.getString("unit") ?: "units"
            currentView.text = "$quantity $unit available • Minimum $minimum"
            // Avoid overwriting a setting being typed while the listener refreshes.
            if (!dailyInput.hasFocus()) dailyInput.setText(usage.toString())
            if (!minimumInput.hasFocus()) minimumInput.setText(minimum.toString())
            val lead = doc.getLong("leadTimeDays") ?: 3L
            val coverage = doc.getLong("coverageDays") ?: 7L
            if (!leadInput.hasFocus()) leadInput.setText(lead.toString())
            if (!coverageInput.hasFocus()) coverageInput.setText(coverage.toString())
            val risk = ProjectInsights.MaterialRisk(nameView.text.toString(), unit, quantity, minimum, usage, lead, coverage)
            predictionView.text = (if(quantity <= minimum) "LOW STOCK\n" else if(risk.orderNow) "REORDER NOW\n" else "STOCK PLANNING\n") + risk.summary() + "\n" +
                "Target coverage after delivery: $coverage days. Assumes constant use and no pending orders."
            dayView.text = "Demo days simulated: ${doc.getLong("simulationDay") ?: 0L}"
            saveButton.isEnabled = !busy
            simulateButton.isEnabled = !busy && usage > 0L && quantity > 0L
        }
    }

    private fun saveSettings() {
        val rate = dailyInput.text.toString().trim().toLongOrNull()
        val minimum = minimumInput.text.toString().trim().toLongOrNull()
        if (rate == null || rate < 0) { dailyInput.error = "Daily use must be 0 or more"; return }
        if (minimum == null || minimum < 0) { minimumInput.error = "Minimum must be 0 or more"; return }
        val lead = leadInput.text.toString().toLongOrNull()
        val coverage = coverageInput.text.toString().toLongOrNull()
        if (lead == null || lead !in 0L..365L) { leadInput.error = "Enter 0–365 days"; return }
        if (coverage == null || coverage !in 1L..365L) { coverageInput.error = "Enter 1–365 days"; return }
        if (busy) return
        val uid = UiKit.uid ?: return
        busy = true
        saveButton.isEnabled = false
        simulateButton.isEnabled = false
        val reference = UiKit.db.collection("materials").document(materialId)
        UiKit.db.runTransaction { tr ->
            val doc = tr.get(reference)
            if (doc.getString("contractorId") != uid || doc.getString("projectId") != projectId)
                throw IllegalStateException("Access denied")
            tr.update(reference, mapOf("dailyUsage" to rate, "minimumStock" to minimum, "leadTimeDays" to lead, "coverageDays" to coverage,
                "updatedAt" to FieldValue.serverTimestamp()))
            true
        }.addOnSuccessListener {
            dailyInput.clearFocus(); minimumInput.clearFocus(); leadInput.clearFocus(); coverageInput.clearFocus()
            UiKit.toast(this, "Daily usage and minimum saved")
        }.addOnFailureListener {
            UiKit.toast(this, "Unable to save: ${it.localizedMessage}")
        }.addOnCompleteListener { busy = false; if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) listen() }
    }

    private data class SimulationResult(val name: String, val unit: String,
        val previous: Long, val updated: Long, val minimum: Long, val day: Long, val consumed: Long)

    private fun simulateNextDay() {
        // Use the saved Firestore rate, not unsaved text from the form.
        if (busy) return
        val uid = UiKit.uid ?: return
        val reference = UiKit.db.collection("materials").document(materialId)
        val movement = UiKit.db.collection("stock_transactions").document()
        busy = true
        saveButton.isEnabled = false
        simulateButton.isEnabled = false
        UiKit.db.runTransaction { tr ->
            val doc = tr.get(reference)
            if (!doc.exists() || doc.getString("contractorId") != uid || doc.getString("projectId") != projectId)
                throw IllegalStateException("Material not found or access denied")
            val before = doc.getLong("quantity") ?: 0L
            val rate = doc.getLong("dailyUsage") ?: 0L
            val threshold = doc.getLong("minimumStock") ?: 0L
            val currentDay = doc.getLong("simulationDay") ?: 0L
            if (rate <= 0L) throw IllegalStateException("First save a daily use rate above 0")
            if (before <= 0L) throw IllegalStateException("Out of stock: add stock first")
            if (currentDay == Long.MAX_VALUE) throw IllegalStateException("Demo day limit reached")
            val consumed = StockMath.simulatedConsumption(before, rate)
            val after = before - consumed
            val day = currentDay + 1L
            tr.update(reference, mapOf("quantity" to after, "simulationDay" to day,
                "updatedAt" to FieldValue.serverTimestamp()))
            tr.set(movement, mapOf<String, Any>(
                "projectId" to projectId, "contractorId" to uid,
                "materialId" to materialId, "type" to "Stock Out", "quantity" to consumed,
                "date" to UiKit.today(), "notes" to "DEMO: simulated planned use for day $day",
                "createdAt" to FieldValue.serverTimestamp()))
            SimulationResult(doc.getString("name") ?: "Material", doc.getString("unit") ?: "units",
                before, after, threshold, day, consumed)
        }.addOnSuccessListener { result ->
            StockNotifications.notifyIfCrossed(this, projectId, result.name,
                result.previous, result.updated, result.minimum, result.unit)
            val crossed = StockMath.isNewLowStock(result.previous, result.updated, result.minimum)
            val body = "Demo Day ${result.day}: used ${result.consumed} ${result.unit}. " +
                "Stock ${result.previous} → ${result.updated}." +
                if (crossed) "\n\nLOW STOCK: minimum ${result.minimum} reached! A local notification was attempted." else ""
            AlertDialog.Builder(this).setTitle(if (crossed) "Low Stock Alert" else "Daily Usage Simulated")
                .setMessage(body).setPositiveButton("OK", null).show()
        }.addOnFailureListener { UiKit.toast(this, "Simulation failed: ${it.localizedMessage}") }
            .addOnCompleteListener { busy = false; if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) listen() }
    }

    override fun onStop() { super.onStop(); listener?.remove(); listener = null }
}
