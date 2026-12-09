package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration

class PurchasesActivity:AppCompatActivity(){
    private var projectId="";private lateinit var items:LinearLayout
    private var listener:ListenerRegistration?=null
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this);val root=UiKit.root(this,"Material Purchases")
        root.addView(UiKit.label(this,"A purchase increases inventory and automatically records the cost under Materials expenses."))
        root.addView(UiKit.button(this,"+ Record Purchase"){UiKit.go(this,AddPurchaseActivity::class.java,projectId)})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onStart(){super.onStart();UiKit.requireProject(this,projectId){load()}}
    private fun load(){val uid=UiKit.uid?:return
        listener?.remove()
        listener=UiKit.db.collection("material_purchases").whereEqualTo("contractorId",uid).addSnapshotListener{snap,e->
            if(e!=null){UiKit.toast(this,"Purchases: ${e.localizedMessage}");return@addSnapshotListener}
            items.removeAllViews()
            val docs=snap?.documents?.filter{it.getString("projectId")==projectId}
                ?.sortedByDescending {it.getString("date")?:""}?:emptyList()
            var sum=0L
            docs.forEach { doc ->
                val cost=doc.getLong("totalCost")?:0L;sum+=cost
                val c=UiKit.card(this)
                c.addView(UiKit.label(this,doc.getString("materialName")?:"Material",18,true))
                c.addView(UiKit.label(this,"${doc.getLong("quantity")?:0L} units × ${UiKit.money(doc.getLong("unitPrice")?:0L)}",14))
                c.addView(UiKit.label(this,"Supplier: ${doc.getString("supplierName")?:"Unspecified"} | ${doc.getString("date")?:""}",14))
                c.addView(UiKit.label(this,"Total: ${UiKit.money(cost)}",16,true));items.addView(c)
            }
            items.addView(UiKit.label(this,"Purchase total: ${UiKit.money(sum)}",18,true))
            if(docs.isEmpty())items.addView(UiKit.label(this,"No purchases recorded."))
        }
    }
    override fun onStop(){listener?.remove();listener=null;super.onStop()}
}
