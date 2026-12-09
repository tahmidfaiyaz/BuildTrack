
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

class ProjectsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var recyclerProjects: RecyclerView
    private lateinit var tvEmptyProjects: TextView
    private lateinit var progressProjects: ProgressBar
    private lateinit var projectAdapter: ProjectAdapter

    private var projectListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_projects)
        PremiumUi.decorate(this)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        recyclerProjects = findViewById(R.id.recyclerProjects)
        tvEmptyProjects = findViewById(R.id.tvEmptyProjects)
        progressProjects = findViewById(R.id.progressProjects)

        // Set up adapter with a project click listener
        projectAdapter = ProjectAdapter { project ->

            val intent = Intent(
                this,
                ProjectDetailsActivity::class.java
            )

            // Send only the selected project's document ID
            intent.putExtra("projectId", project.id)

            startActivity(intent)
        }

        recyclerProjects.layoutManager =
            LinearLayoutManager(this)

        recyclerProjects.adapter = projectAdapter

        findViewById<Button>(R.id.btnBackDashboard)
            .setOnClickListener {
                finish()
            }
    }

    override fun onStart() {
        super.onStart()
        loadProjects()
    }

    private fun loadProjects() {

        val user = auth.currentUser

        if (user == null) {
            Toast.makeText(
                this,
                "Please login first",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        progressProjects.visibility = View.VISIBLE
        tvEmptyProjects.visibility = View.GONE

        projectListener?.remove()

        // Listen only to the current contractor's projects
        projectListener = db.collection("projects")
            .whereEqualTo("contractorId", user.uid)
            .addSnapshotListener { snapshot, error ->

                progressProjects.visibility = View.GONE

                if (error != null) {
                    Toast.makeText(
                        this,
                        "Error loading projects: ${error.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()

                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    return@addSnapshotListener
                }

                val projectList = snapshot.documents.map { document ->

                    Project(
                        id = document.id,
                        name = document.getString("name") ?: "",
                        location = document.getString("location") ?: "",
                        budget = document.getLong("budget") ?: 0L,
                        startDate =
                            document.getString("startDate") ?: "",
                        endDate =
                            document.getString("endDate") ?: "",
                        status =
                            document.getString("status") ?: "Planned",
                        completionPercent =
                            document.getLong("completionPercent") ?: 0L,
                        createdAtSeconds =
                            document.getTimestamp("createdAt")
                                ?.seconds ?: 0L
                    )

                }.sortedByDescending {
                    it.createdAtSeconds
                }

                projectAdapter.updateProjects(projectList)

                if (projectList.isEmpty()) {
                    tvEmptyProjects.visibility = View.VISIBLE
                    recyclerProjects.visibility = View.GONE
                } else {
                    tvEmptyProjects.visibility = View.GONE
                    recyclerProjects.visibility = View.VISIBLE
                }
            }
    }

    override fun onStop() {
        super.onStop()

        projectListener?.remove()
        projectListener = null
    }
}
