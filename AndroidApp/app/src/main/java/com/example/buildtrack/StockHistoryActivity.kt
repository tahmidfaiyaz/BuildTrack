package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration

class StockHistoryActivity:AppCompatActivity(){
    private var projectId="";private lateinit var items:LinearLayout
    private var listener:ListenerRegistration?=null
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Stock Movement History")
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onStart(){super.onStart();UiKit.requireProject(this,projectId){load()}}
    private fun load(){val uid=UiKit.uid?:return
        listener?.remove()
        listener=UiKit.db.collection("stock_transactions").whereEqualTo("contractorId",uid).addSnapshotListener {snap,e->
            if(e!=null){UiKit.toast(this,"Stock history: ${e.localizedMessage}");return@addSnapshotListener}
            items.removeAllViews()
            val docs=snap?.documents?.filter{it.getString("projectId")==projectId}
                ?.sortedByDescending {it.getTimestamp("createdAt")?.seconds?:0L}?:emptyList()
            docs.forEach{doc->
                val c=UiKit.card(this)
                val type=doc.getString("type")?:"Stock In"
                c.addView(UiKit.label(this,"$type · ${doc.getLong("quantity")?:0L} units",18,true))
                c.addView(UiKit.label(this,"Material ID: ${doc.getString("materialId")?:""}\n${doc.getString("notes")?:""}\n${doc.getString("date")?:""}",13))
                items.addView(c)
            }
            if(docs.isEmpty())items.addView(UiKit.label(this,"No recorded movements yet."))
        }
    }
    override fun onStop(){listener?.remove();listener=null;super.onStop()}
}
