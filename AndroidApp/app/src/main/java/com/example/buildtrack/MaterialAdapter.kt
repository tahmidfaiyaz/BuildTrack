
package com.example.buildtrack

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.util.Locale

class MaterialAdapter(
    private val onMaterialClick: (Material) -> Unit
) : RecyclerView.Adapter<MaterialAdapter.MaterialViewHolder>() {

    private val materials = mutableListOf<Material>()

    class MaterialViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvName: TextView =
            itemView.findViewById(R.id.tvMaterialName)

        val tvQuantity: TextView =
            itemView.findViewById(R.id.tvMaterialQuantity)

        val tvMinimum: TextView =
            itemView.findViewById(R.id.tvMaterialMinimum)

        val tvStatus: TextView =
            itemView.findViewById(R.id.tvMaterialStockStatus)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): MaterialViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_material, parent, false)

        return MaterialViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: MaterialViewHolder,
        position: Int
    ) {

        val material = materials[position]

        val formatter =
            NumberFormat.getNumberInstance(Locale("en", "IN"))

        holder.tvName.text = material.name

        holder.tvQuantity.text =
            "Available: ${formatter.format(material.quantity)} ${material.unit}"

        holder.tvMinimum.text =
            "Minimum stock: ${formatter.format(material.minimumStock)} ${material.unit}"

        // Determine stock status
        when {
            material.quantity == 0L -> {
                holder.tvStatus.text = "Out of Stock"
                holder.tvStatus.setTextColor(
                    Color.parseColor("#B42318")
                )
            }

            material.quantity <= material.minimumStock -> {
                holder.tvStatus.text = "Low Stock"
                holder.tvStatus.setTextColor(
                    Color.parseColor("#B45309")
                )
            }

            else -> {
                holder.tvStatus.text = "In Stock"
                holder.tvStatus.setTextColor(
                    Color.parseColor("#166534")
                )
            }
        }

        // Open stock adjustment screen
        holder.itemView.setOnClickListener {
            onMaterialClick(material)
        }
    }

    override fun getItemCount(): Int {
        return materials.size
    }

    fun updateMaterials(newMaterials: List<Material>) {
        materials.clear()
        materials.addAll(newMaterials)
        notifyDataSetChanged()
    }
}
