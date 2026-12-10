package com.example.buildtrack

import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration

class SuppliersActivity:AppCompatActivity(){
    private var projectId="";private lateinit var items:LinearLayout
    private var listener:ListenerRegistration?=null
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this);val root=UiKit.root(this,"Suppliers & Contacts")
        root.addView(UiKit.button(this,"+ Add Supplier"){UiKit.go(this,AddSupplierActivity::class.java,projectId)})
        root.addView(UiKit.button(this,"Material Purchases"){UiKit.go(this,PurchasesActivity::class.java,projectId)})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onStart(){super.onStart();UiKit.requireProject(this,projectId){load()}}
    private fun load(){val uid=UiKit.uid?:return
        listener?.remove()
        listener=UiKit.db.collection("suppliers").whereEqualTo("contractorId",uid).addSnapshotListener{snap,e->
            if(e!=null){UiKit.toast(this,"Suppliers: ${e.localizedMessage}");return@addSnapshotListener}
            items.removeAllViews()
            val docs=snap?.documents?.filter{it.getString("projectId")==projectId}?.sortedBy{it.getString("name")}
                ?:emptyList()
            docs.forEach{doc->
                val c=UiKit.card(this)
                c.addView(UiKit.label(this,doc.getString("name")?:"Supplier",19,true))
                c.addView(UiKit.label(this,"Phone: ${doc.getString("phone")?:""}\nMaterials: ${doc.getString("category")?:""}",14))
                items.addView(c)
            }
            if(docs.isEmpty())items.addView(UiKit.label(this,"No suppliers yet."))
        }
    }
    override fun onStop(){listener?.remove();listener=null;super.onStop()}
}
