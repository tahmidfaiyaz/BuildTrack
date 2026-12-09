package com.example.buildtrack

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.ProgressBar
import androidx.recyclerview.widget.RecyclerView

class MaterialAdapter(
    private val onMaterialClick: (Material) -> Unit,
    private val onUsageClick: (Material) -> Unit
) : RecyclerView.Adapter<MaterialAdapter.Holder>() {
    private val materials = mutableListOf<Material>()
    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.tvMaterialName)
        val quantity: TextView = view.findViewById(R.id.tvMaterialQuantity)
        val minimum: TextView = view.findViewById(R.id.tvMaterialMinimum)
        val status: TextView = view.findViewById(R.id.tvMaterialStockStatus)
        val forecast: TextView = view.findViewById(R.id.tvMaterialForecast)
        val usage: Button = view.findViewById(R.id.btnMaterialSmartUsage)
        val stockBar: ProgressBar = view.findViewById(R.id.materialStockBar)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_material, parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val m = materials[position]
        holder.name.text = m.name
        holder.quantity.text = "${m.quantity} ${m.unit} available"
        holder.minimum.text = "Minimum ${m.minimumStock} • Planned use ${m.dailyUsage}/day"
        val range = maxOf(m.minimumStock.coerceAtMost(Long.MAX_VALUE / 2) * 2, m.quantity, 1L)
        holder.stockBar.progress = (m.quantity * 100.0 / range).toInt().coerceIn(0,100)
        PremiumUi.styleButton(holder.usage)
        holder.status.text = when {
            m.quantity == 0L -> "OUT OF STOCK"
            m.quantity <= m.minimumStock -> "LOW STOCK"
            else -> "IN STOCK"
        }
        holder.status.setTextColor(Color.parseColor(when {
            m.quantity == 0L -> "#B42318"
            m.quantity <= m.minimumStock -> "#B45309"
            else -> "#166534"
        }))
        val days = StockMath.daysUntilMinimum(m.quantity, m.minimumStock, m.dailyUsage)
        holder.forecast.text = when {
            days == null -> "Set daily usage for a stock forecast"
            days == 0L -> "Minimum level reached • Reorder recommended"
            else -> "Estimated $days day(s) until minimum • Reorder ${StockMath.reorderQuantity(m.quantity, m.dailyUsage)} for 7 days"
        }
        holder.itemView.setOnClickListener { onMaterialClick(m) }
        holder.usage.setOnClickListener { onUsageClick(m) }
    }
    override fun getItemCount(): Int = materials.size
    fun updateMaterials(list: List<Material>) { materials.clear(); materials.addAll(list); notifyDataSetChanged() }
}
