package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration

class WorkersActivity : AppCompatActivity() {
    private val db get()=UiKit.db
    private var registration:ListenerRegistration?=null
    private var projectId=""
    private lateinit var items:LinearLayout
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Workers & Workforce")
        root.addView(UiKit.label(this,"Contractor-managed worker profiles and daily wages."))
        root.addView(UiKit.button(this,"+ Add Worker") {UiKit.go(this,AddWorkerActivity::class.java,projectId)})
        root.addView(UiKit.button(this,"Daily Attendance") {UiKit.go(this,AttendanceActivity::class.java,projectId)})
        root.addView(UiKit.button(this,"Payroll & Payments") {UiKit.go(this,PayrollActivity::class.java,projectId)})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back to Project") {finish()})
    }
    override fun onStart(){super.onStart();UiKit.requireProject(this,projectId){load()}}
    private fun load(){
        val uid=UiKit.uid?:return
        registration?.remove()
        registration=db.collection("workers").whereEqualTo("contractorId",uid).addSnapshotListener{snap,e->
            if(e!=null){UiKit.toast(this,"Workers: ${e.localizedMessage}");return@addSnapshotListener}
            items.removeAllViews()
            val docs=snap?.documents?.filter{it.getString("projectId")==projectId}?.sortedBy {it.getString("name")}?: emptyList()
            items.addView(UiKit.label(this,"${docs.size} worker(s)",18,true))
            docs.forEach { doc ->
                val card=UiKit.card(this)
                card.addView(UiKit.label(this,doc.getString("name")?:"Worker",19,true))
                card.addView(UiKit.label(this,"Trade: ${doc.getString("trade")?:"Other"} | Phone: ${doc.getString("phone")?:"N/A"}",14))
                card.addView(UiKit.label(this,"Daily wage: ${UiKit.money(doc.getLong("dailyWage")?:0L)}",14))
                items.addView(card)
            }
            if(docs.isEmpty())items.addView(UiKit.label(this,"No workers yet. Tap Add Worker."))
        }
    }
    override fun onStop(){registration?.remove();registration=null;super.onStop()}
}
