package com.example.buildtrack

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class AddWorkerActivity:AppCompatActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Add Worker")
        val name=UiKit.input(this,"Full name")
        val phone=UiKit.input(this,"Phone number")
        val trade=UiKit.drop(this,listOf("Mason","Electrician","Plumber","Carpenter","Helper","Painter","Supervisor","Other"))
        val wage=UiKit.input(this,"Daily wage in BDT",true)
        root.addView(name);root.addView(phone)
        root.addView(UiKit.label(this,"Trade"));root.addView(trade)
        root.addView(wage)
        val save=UiKit.button(this,"Save Worker") {
            val uid=UiKit.uid?:return@button
            val amount=wage.text.toString().toLongOrNull()
            if(name.text.toString().trim().isEmpty()||name.text.length>100){name.error="Enter a valid name";return@button}
            if(amount==null||amount<0){wage.error="Enter a valid daily wage";return@button}
            val data=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,"name" to name.text.toString().trim(),
                "phone" to phone.text.toString().trim(),"trade" to trade.selectedItem.toString(),"dailyWage" to amount,
                "createdAt" to FieldValue.serverTimestamp())
            UiKit.db.collection("workers").add(data).addOnSuccessListener {UiKit.toast(this,"Worker added");finish()}
                .addOnFailureListener{UiKit.toast(this,"Failed: ${it.localizedMessage}")}
        }
        save.isEnabled=false;root.addView(save)
        root.addView(UiKit.button(this,"Cancel"){finish()})
        UiKit.requireProject(this,projectId){save.isEnabled=true}
    }
}
