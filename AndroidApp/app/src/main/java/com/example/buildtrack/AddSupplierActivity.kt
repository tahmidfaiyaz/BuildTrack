package com.example.buildtrack

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class AddSupplierActivity:AppCompatActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val projectId=UiKit.projectId(this);val root=UiKit.root(this,"Add Supplier")
        val name=UiKit.input(this,"Company / Supplier Name")
        val phone=UiKit.input(this,"Contact Phone")
        val category=UiKit.input(this,"Materials Supplied")
        root.addView(name);root.addView(phone);root.addView(category)
        val save=UiKit.button(this,"Save Supplier"){
            val uid=UiKit.uid?:return@button
            if(name.text.toString().trim().isBlank()||name.text.length>100){name.error="Enter supplier name";return@button}
            val data=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,
                "name" to name.text.toString().trim(),"phone" to phone.text.toString().trim(),
                "category" to category.text.toString().trim(),"createdAt" to FieldValue.serverTimestamp())
            UiKit.db.collection("suppliers").add(data).addOnSuccessListener{UiKit.toast(this,"Supplier saved");finish()}
                .addOnFailureListener{UiKit.toast(this,"Failed: ${it.localizedMessage}")}
        }
        save.isEnabled=false;root.addView(save);root.addView(UiKit.button(this,"Cancel"){finish()})
        UiKit.requireProject(this,projectId){save.isEnabled=true}
    }
}
