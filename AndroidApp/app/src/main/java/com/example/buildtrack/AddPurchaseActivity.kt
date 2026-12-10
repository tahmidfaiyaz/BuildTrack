package com.example.buildtrack

import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class AddPurchaseActivity:AppCompatActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val projectId=UiKit.projectId(this);val root=UiKit.root(this,"Record Material Purchase")
        root.addView(UiKit.label(this,"This operation updates stock and records a matching expense together."))
        val material=UiKit.drop(this,listOf("Loading materials..."))
        val supplier=UiKit.drop(this,listOf("Unspecified"))
        val quantity=UiKit.input(this,"Quantity received",true)
        val price=UiKit.input(this,"Price per unit (BDT)",true)
        val note=UiKit.input(this,"Purchase Notes")
        root.addView(UiKit.label(this,"Material"));root.addView(material)
        root.addView(UiKit.label(this,"Supplier"));root.addView(supplier)
        root.addView(quantity);root.addView(price);root.addView(note)
        var ids:List<String> = emptyList()
        var names:List<String> = emptyList()
        var supplierNames:List<String> = listOf("Unspecified")
        val save=UiKit.button(this,"Save Purchase & Update Stock") {
            val uid=UiKit.uid?:return@button
            val amount=quantity.text.toString().toLongOrNull()
            val unitPrice=price.text.toString().toLongOrNull()
            if(amount==null||amount<=0){quantity.error="Enter a positive quantity";return@button}
            if(unitPrice==null||unitPrice<=0){price.error="Enter a positive price";return@button}
            if(amount>Long.MAX_VALUE/unitPrice){price.error="Amount is too large";return@button}
            val cost=amount*unitPrice
            val position=material.selectedItemPosition
            val id=ids.getOrNull(position)?:return@button
            val name=names.getOrNull(position)?:"Material"
            val supplierName=supplierNames.getOrNull(supplier.selectedItemPosition)?:"Unspecified"
            val materialRef=UiKit.db.collection("materials").document(id)
            val projectRef=UiKit.db.collection("projects").document(projectId)
            val purchaseRef=UiKit.db.collection("material_purchases").document()
            val expenseRef=UiKit.db.collection("expenses").document()
            val moveRef=UiKit.db.collection("stock_transactions").document()
            val date=UiKit.today()
            val purchase=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,
                "materialId" to id,"materialName" to name,"supplierName" to supplierName,
                "quantity" to amount,"unitPrice" to unitPrice,"totalCost" to cost,
                "date" to date,"note" to note.text.toString().trim(),"createdAt" to FieldValue.serverTimestamp())
            val expense=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,
                "category" to "Materials","description" to "Purchase: $name ($amount units)",
                "amount" to cost,"expenseDate" to date,"createdAt" to FieldValue.serverTimestamp())
            val movement=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,
                "materialId" to id,"type" to "Stock In","quantity" to amount,
                "date" to date,"notes" to "Purchased from $supplierName", "createdAt" to FieldValue.serverTimestamp())
            UiKit.db.runTransaction {tr->
                val p=tr.get(projectRef);val m=tr.get(materialRef)
                if(!p.exists()||p.getString("contractorId")!=uid) throw IllegalStateException("Project unavailable")
                if(!m.exists()||m.getString("contractorId")!=uid||m.getString("projectId")!=projectId)throw IllegalStateException("Material unavailable")
                val current=m.getLong("quantity")?:0L
                if(amount>Long.MAX_VALUE-current)throw IllegalStateException("Stock overflow")
                tr.update(materialRef,mapOf("quantity" to current+amount,"updatedAt" to FieldValue.serverTimestamp()))
                tr.set(purchaseRef,purchase);tr.set(expenseRef,expense);tr.set(moveRef,movement)
                true
            }.addOnSuccessListener{UiKit.toast(this,"Purchase saved, stock and expenses updated");finish()}
                .addOnFailureListener{UiKit.toast(this,"Purchase failed: ${it.localizedMessage}")}
        }
        save.isEnabled=false;root.addView(save);root.addView(UiKit.button(this,"Cancel"){finish()})
        UiKit.requireProject(this,projectId){
            val uid=UiKit.uid?:return@requireProject
            UiKit.db.collection("materials").whereEqualTo("contractorId",uid).get().addOnSuccessListener{snap->
                val docs=snap.documents.filter{it.getString("projectId")==projectId}.sortedBy{it.getString("name")}
                ids=docs.map{it.id};names=docs.map{it.getString("name")?:"Material"}
                val adapter=ArrayAdapter(this,android.R.layout.simple_spinner_item,if(names.isEmpty())listOf("Add a material first")else names)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);material.adapter=adapter
                save.isEnabled=docs.isNotEmpty()
            }
            UiKit.db.collection("suppliers").whereEqualTo("contractorId",uid).get().addOnSuccessListener{snap->
                supplierNames=listOf("Unspecified")+snap.documents.filter{it.getString("projectId")==projectId}.map{it.getString("name")?:"Supplier"}
                val adapter=ArrayAdapter(this,android.R.layout.simple_spinner_item,supplierNames)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);supplier.adapter=adapter
            }
        }
    }
}
