
package com.example.buildtrack

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.NumberFormat
import java.util.Locale

class ProjectAdapter(
    private val onProjectClick: (Project) -> Unit
) : RecyclerView.Adapter<ProjectAdapter.ProjectViewHolder>() {

    private val projects = mutableListOf<Project>()

    class ProjectViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val tvName: TextView =
            itemView.findViewById(R.id.tvProjectName)

        val tvLocation: TextView =
            itemView.findViewById(R.id.tvProjectLocation)

        val tvBudget: TextView =
            itemView.findViewById(R.id.tvProjectBudget)

        val tvDates: TextView =
            itemView.findViewById(R.id.tvProjectDates)

        val tvStatus: TextView =
            itemView.findViewById(R.id.tvProjectStatus)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProjectViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_project, parent, false)

        return ProjectViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: ProjectViewHolder,
        position: Int
    ) {

        val project = projects[position]

        holder.tvName.text = project.name

        holder.tvLocation.text =
            "Location: ${project.location}"

        val formattedBudget =
            NumberFormat.getNumberInstance(Locale.US)
                .format(project.budget)

        holder.tvBudget.text =
            "Budget: ৳$formattedBudget"

        holder.tvDates.text =
            "Dates: ${project.startDate} to ${project.endDate}"

        holder.tvStatus.text =
            "Status: ${project.status} | Progress: ${project.completionPercent}%"

        // Open selected project when card is tapped
        holder.itemView.setOnClickListener {
            onProjectClick(project)
        }
    }

    override fun getItemCount(): Int {
        return projects.size
    }

    fun updateProjects(newProjects: List<Project>) {
        projects.clear()
        projects.addAll(newProjects)
        notifyDataSetChanged()
    }
}
