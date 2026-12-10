package com.example.buildtrack

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class RecordPaymentActivity:AppCompatActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val projectId=UiKit.projectId(this)
        val workerId=intent.getStringExtra("workerId").orEmpty()
        val month=intent.getStringExtra("month")?:UiKit.month()
        val root=UiKit.root(this,"Record Worker Payment")
        root.addView(UiKit.label(this,"Payroll period: $month"))
        val amount=UiKit.input(this,"Amount paid (BDT)",true)
        root.addView(amount)
        val note=UiKit.input(this,"Payment method / Notes")
        root.addView(note)
        val save=UiKit.button(this,"Record Payment"){
            val uid=UiKit.uid?:return@button
            val value=amount.text.toString().toLongOrNull()
            if(value==null||value<=0){amount.error="Enter a positive amount";return@button}
            val data=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,"workerId" to workerId,
                "month" to month,"amount" to value,"note" to note.text.toString().trim(),
                "paymentDate" to UiKit.today(),"createdAt" to FieldValue.serverTimestamp())
            UiKit.db.collection("payroll_payments").add(data)
                .addOnSuccessListener {UiKit.toast(this,"Payment recorded");finish()}
                .addOnFailureListener {UiKit.toast(this,"Payment failed: ${it.localizedMessage}")}
        }
        save.isEnabled=false;root.addView(save);root.addView(UiKit.button(this,"Cancel"){finish()})
        UiKit.requireProject(this,projectId){
            UiKit.db.collection("workers").document(workerId).get().addOnSuccessListener {worker->
                if(!worker.exists()||worker.getString("contractorId")!=UiKit.uid||worker.getString("projectId")!=projectId){
                    UiKit.toast(this,"Worker not found");finish()
                }else{
                    root.addView(UiKit.label(this,"Paying ${worker.getString("name")?:"Worker"}",18,true),1)
                    save.isEnabled=true
                }
            }.addOnFailureListener{UiKit.toast(this,"Unable to verify worker");finish()}
        }
    }
}
