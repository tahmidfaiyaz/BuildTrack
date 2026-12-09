package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class PayrollActivity:AppCompatActivity(){
    private var projectId=""
    private var month=UiKit.month()
    private lateinit var items:LinearLayout
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this);val root=UiKit.root(this,"Payroll & Wage Payments")
        root.addView(UiKit.label(this,"Choose a payroll month (YYYY-MM). Earnings = Present days × daily wage + Half days × half wage."))
        val input=UiKit.input(this,"YYYY-MM").apply{setText(month)}
        root.addView(input)
        root.addView(UiKit.button(this,"Calculate Payroll"){
            val value=input.text.toString().trim()
            if(!Regex("\\d{4}-\\d{2}").matches(value)){input.error="Use YYYY-MM"}else{month=value;load()}
        })
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onResume(){super.onResume();UiKit.requireProject(this,projectId){load()}}
    private fun load(){
        val uid=UiKit.uid?:return;val db=UiKit.db
        items.removeAllViews();items.addView(UiKit.label(this,"Loading payroll for $month ..."))
        db.collection("workers").whereEqualTo("contractorId",uid).get().addOnSuccessListener{workerSnap->
            val workers=workerSnap.documents.filter{it.getString("projectId")==projectId}
            db.collection("attendance").whereEqualTo("contractorId",uid).get().addOnSuccessListener{attendanceSnap->
                val attendance=attendanceSnap.documents.filter{it.getString("projectId")==projectId && (it.getString("date")?:"").startsWith(month)}
                db.collection("payroll_payments").whereEqualTo("contractorId",uid).get().addOnSuccessListener{paySnap->
                    val payments=paySnap.documents.filter{it.getString("projectId")==projectId && it.getString("month")==month}
                    items.removeAllViews()
                    var totalEarned=0L;var totalPaid=0L
                    workers.forEach {w->
                        val id=w.id;val wage=w.getLong("dailyWage")?:0L
                        val marks=attendance.filter{it.getString("workerId")==id}
                        val present=marks.count{it.getString("status")=="Present"}
                        val half=marks.count{it.getString("status")=="Half Day"}
                        val earned=present*wage+half*(wage/2)
                        val paid=payments.filter{it.getString("workerId")==id}.sumOf{it.getLong("amount")?:0L}
                        totalEarned+=earned;totalPaid+=paid
                        val card=UiKit.card(this)
                        card.addView(UiKit.label(this,w.getString("name")?:"Worker",18,true))
                        card.addView(UiKit.label(this,"$present present, $half half day(s) | Daily: ${UiKit.money(wage)}",14))
                        card.addView(UiKit.label(this,"Earned: ${UiKit.money(earned)} | Paid: ${UiKit.money(paid)}",14))
                        card.addView(UiKit.label(this,"Balance: ${UiKit.money(earned-paid)}",16,true))
                        card.addView(UiKit.button(this,"Record Payment") {
                            val i=android.content.Intent(this,RecordPaymentActivity::class.java)
                                .putExtra("projectId",projectId).putExtra("workerId",id).putExtra("month",month)
                            startActivity(i)
                        })
                        items.addView(card)
                    }
                    items.addView(UiKit.label(this,"Total earned: ${UiKit.money(totalEarned)}\nTotal paid: ${UiKit.money(totalPaid)}\nOutstanding: ${UiKit.money(totalEarned-totalPaid)}",18,true))
                    if(workers.isEmpty())items.addView(UiKit.label(this,"No workers assigned."))
                }.addOnFailureListener {UiKit.toast(this,"Payment query: ${it.localizedMessage}")}
            }.addOnFailureListener{UiKit.toast(this,"Attendance query: ${it.localizedMessage}")}
        }.addOnFailureListener{UiKit.toast(this,"Workers query: ${it.localizedMessage}")}
    }
}
