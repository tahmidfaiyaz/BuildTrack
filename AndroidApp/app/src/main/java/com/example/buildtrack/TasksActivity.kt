package com.example.buildtrack

import android.app.AlertDialog
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration

class TasksActivity:AppCompatActivity(){
    private var projectId=""
    private lateinit var items:LinearLayout
    private var listener:ListenerRegistration?=null
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Project Tasks")
        root.addView(UiKit.button(this,"+ Assign Task") {UiKit.go(this,AddTaskActivity::class.java,projectId)})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onStart(){super.onStart();UiKit.requireProject(this,projectId){load()}}
    private fun load(){
        val uid=UiKit.uid?:return
        listener?.remove()
        listener=UiKit.db.collection("tasks").whereEqualTo("contractorId",uid).addSnapshotListener { snap,e->
            if(e!=null){UiKit.toast(this,"Tasks: ${e.localizedMessage}");return@addSnapshotListener}
            items.removeAllViews()
            val docs=snap?.documents?.filter{it.getString("projectId")==projectId}
                ?.sortedBy{it.getString("dueDate")?:"9999"}?:emptyList()
            docs.forEach{doc->
                val c=UiKit.card(this)
                c.addView(UiKit.label(this,doc.getString("title")?:"Task",19,true))
                c.addView(UiKit.label(this,doc.getString("description")?:"",14))
                c.addView(UiKit.label(this,"Due: ${doc.getString("dueDate")?:""} | Priority: ${doc.getString("priority")?:"Normal"}",14))
                c.addView(UiKit.label(this,"Status: ${doc.getString("status")?:"Pending"}",15,true))
                c.addView(UiKit.button(this,"Change Task Status") {
                    val options=arrayOf("Pending","In Progress","Done")
                    AlertDialog.Builder(this).setTitle("Update ${doc.getString("title")?:"task"}")
                        .setItems(options){_,index->
                            UiKit.db.collection("tasks").document(doc.id).update(
                                mapOf("status" to options[index],"updatedAt" to FieldValue.serverTimestamp()))
                                .addOnFailureListener{UiKit.toast(this,"Update failed: ${it.localizedMessage}")}
                        }.setNegativeButton("Cancel",null).show()
                })
                items.addView(c)
            }
            if(docs.isEmpty())items.addView(UiKit.label(this,"No tasks yet. Assign your first task."))
        }
    }
    override fun onStop(){listener?.remove();listener=null;super.onStop()}
}
