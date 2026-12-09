package com.example.buildtrack

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class AddTaskActivity:AppCompatActivity(){
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Create Project Task")
        val title=UiKit.input(this,"Task title")
        val description=UiKit.input(this,"Task Description / Notes")
        val priority=UiKit.drop(this,listOf("Low","Normal","High","Urgent"))
        val worker=UiKit.drop(this,listOf("Unassigned"))
        var due=UiKit.today()
        var workerIds:List<String> = listOf("")
        root.addView(title);root.addView(description)
        root.addView(UiKit.label(this,"Priority"));root.addView(priority)
        root.addView(UiKit.label(this,"Assigned worker (optional)"));root.addView(worker)
        root.addView(UiKit.dateButton(this,due){due=it})
        val save=UiKit.button(this,"Save Task") {
            val uid=UiKit.uid?:return@button
            val titleValue=title.text.toString().trim()
            if(titleValue.isBlank()||titleValue.length>100){title.error="Enter task title (max 100)";return@button}
            val data=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,
                "title" to titleValue,"description" to description.text.toString().trim(),
                "priority" to priority.selectedItem.toString(),"dueDate" to due,
                "assignedWorkerId" to (workerIds.getOrNull(worker.selectedItemPosition)?:""),
                "status" to "Pending","createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp())
            UiKit.db.collection("tasks").add(data).addOnSuccessListener{
                UiKit.toast(this,"Task created");finish()
            }.addOnFailureListener{UiKit.toast(this,"Failed: ${it.localizedMessage}")}
        }
        save.isEnabled=false;root.addView(save);root.addView(UiKit.button(this,"Cancel"){finish()})
        UiKit.requireProject(this,projectId){
            val uid=UiKit.uid?:return@requireProject
            UiKit.db.collection("workers").whereEqualTo("contractorId",uid).get().addOnSuccessListener{snap->
                val docs=snap.documents.filter{it.getString("projectId")==projectId}.sortedBy{it.getString("name")}
                workerIds=listOf("")+docs.map{it.id}
                val labels=listOf("Unassigned")+docs.map{it.getString("name")?:"Worker"}
                val adapter=ArrayAdapter(this,android.R.layout.simple_spinner_item,labels)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                worker.adapter=adapter
                save.isEnabled=true
            }.addOnFailureListener {UiKit.toast(this,"Could not load workers: ${it.localizedMessage}")}
        }
    }
}
