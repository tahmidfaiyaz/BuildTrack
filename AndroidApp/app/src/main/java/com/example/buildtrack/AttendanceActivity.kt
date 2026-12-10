package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class AttendanceActivity:AppCompatActivity(){
    private val db get()=UiKit.db
    private var projectId=""
    private var date=UiKit.today()
    private lateinit var items:LinearLayout
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Daily Attendance")
        root.addView(UiKit.label(this,"Choose a date and mark each worker Present, Absent, or Half Day."))
        root.addView(UiKit.dateButton(this,date){ date=it;load() })
        items=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Scan Worker QR") {UiKit.go(this,QrAttendanceActivity::class.java,projectId)})
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onResume(){super.onResume();UiKit.requireProject(this,projectId){load()}}
    private fun load(){
        val uid=UiKit.uid?:return
        items.removeAllViews();items.addView(UiKit.label(this,"Loading attendance..."))
        db.collection("workers").whereEqualTo("contractorId",uid).get().addOnSuccessListener { allWorkers ->
            val workers=allWorkers.documents.filter{it.getString("projectId")==projectId}.sortedBy{it.getString("name")}
            db.collection("attendance").whereEqualTo("contractorId",uid).get().addOnSuccessListener { allMarks ->
                val records=allMarks.documents.filter{it.getString("projectId")==projectId && it.getString("date")==date}
                    .associateBy {it.getString("workerId")}
                items.removeAllViews()
                var present=0;var absent=0;var half=0
                workers.forEach {worker->
                    val status=records[worker.id]?.getString("status")?:"Not marked"
                    when(status){"Present"->present++;"Absent"->absent++;"Half Day"->half++}
                    val c=UiKit.card(this)
                    c.addView(UiKit.label(this,worker.getString("name")?:"Worker",18,true))
                    c.addView(UiKit.label(this,"Attendance: $status",14))
                    val row=LinearLayout(this)
                    listOf("Present","Absent","Half Day").forEach { option ->
                        val button=UiKit.button(this,option){mark(worker.id,option)}
                        row.addView(button,LinearLayout.LayoutParams(0,-2,1f))
                    }
                    c.addView(row);items.addView(c)
                }
                items.addView(UiKit.label(this,"Present: $present | Absent: $absent | Half Day: $half",16,true))
                if(workers.isEmpty())items.addView(UiKit.label(this,"Add workers first."))
            }.addOnFailureListener {UiKit.toast(this,"Attendance unavailable: ${it.localizedMessage}")}
        }.addOnFailureListener{UiKit.toast(this,"Workers unavailable: ${it.localizedMessage}")}
    }
    private fun mark(workerId:String,status:String){
        val uid=UiKit.uid?:return
        val recordId="${date}_${workerId}"
        val values=hashMapOf<String,Any>("projectId" to projectId,"workerId" to workerId,
            "contractorId" to uid,"date" to date,"status" to status,"updatedAt" to FieldValue.serverTimestamp())
        db.collection("attendance").document(recordId).set(values)
            .addOnSuccessListener{UiKit.toast(this,"$status saved");load()}
            .addOnFailureListener{UiKit.toast(this,"Failed: ${it.localizedMessage}")}
    }
}
