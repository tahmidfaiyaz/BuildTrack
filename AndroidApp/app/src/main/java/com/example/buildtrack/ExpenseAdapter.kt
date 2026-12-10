
package com.example.buildtrack

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.util.Locale

class ExpenseAdapter :
    RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    private val expenses = mutableListOf<Expense>()

    class ExpenseViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvDescription: TextView =
            itemView.findViewById(R.id.tvExpenseDescription)

        val tvCategory: TextView =
            itemView.findViewById(R.id.tvExpenseCategory)

        val tvDate: TextView =
            itemView.findViewById(R.id.tvExpenseDate)

        val tvAmount: TextView =
            itemView.findViewById(R.id.tvExpenseAmount)

        val receipt: ImageView = itemView.findViewById(R.id.ivExpenseReceipt)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ExpenseViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_expense,
                parent,
                false
            )

        return ExpenseViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ExpenseViewHolder,
        position: Int
    ) {

        val expense = expenses[position]

        holder.tvDescription.text =
            expense.description

        holder.tvCategory.text =
            "Category: ${expense.category}"

        holder.tvDate.text =
            "Date: ${expense.expenseDate}"

        val formattedAmount =
            NumberFormat.getNumberInstance(
                Locale("en", "IN")
            ).format(expense.amount)

        holder.tvAmount.text =
            "৳$formattedAmount"

        val photo = expense.receiptImageBase64.takeIf { it.isNotBlank() }?.let { ImageCodec.decode(it) }
        holder.receipt.visibility = if (photo == null) View.GONE else View.VISIBLE
        if (photo != null) holder.receipt.setImageBitmap(photo)
        else holder.receipt.setImageDrawable(null)
    }

    override fun getItemCount(): Int {
        return expenses.size
    }

    fun updateExpenses(newExpenses: List<Expense>) {

        expenses.clear()

        expenses.addAll(newExpenses)

        notifyDataSetChanged()
    }
}
