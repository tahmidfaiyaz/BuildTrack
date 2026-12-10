package com.example.buildtrack

import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.ListenerRegistration

class ProgressActivity:AppCompatActivity(){
    private var projectId=""
    private lateinit var items:LinearLayout
    private var listener:ListenerRegistration?=null
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this);val root=UiKit.root(this,"Progress Updates & Site Photos")
        root.addView(UiKit.button(this,"+ Post Progress Update") {UiKit.go(this,AddProgressActivity::class.java,projectId)})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back") {finish()})
    }
    override fun onStart(){super.onStart();UiKit.requireProject(this,projectId){load()}}
    private fun load(){val uid=UiKit.uid?:return
        listener?.remove()
        listener=UiKit.db.collection("progress_updates").whereEqualTo("contractorId",uid).addSnapshotListener{snap,e->
            if(e!=null){UiKit.toast(this,"Progress: ${e.localizedMessage}");return@addSnapshotListener}
            items.removeAllViews()
            val docs=snap?.documents?.filter{it.getString("projectId")==projectId}
                ?.sortedByDescending{it.getTimestamp("createdAt")?.seconds?:0L}?:emptyList()
            docs.forEach{doc->
                val c=UiKit.card(this)
                c.addView(UiKit.label(this,"${doc.getLong("completionPercent")?:0L}% · ${doc.getString("date")?:""}",19,true))
                c.addView(UiKit.label(this,doc.getString("notes")?:"",15))
                val image=doc.getString("imageBase64")
                if(!image.isNullOrBlank()){
                    val b=ImageCodec.decode(image)
                    if(b!=null){c.addView(ImageView(this).apply{setImageBitmap(b);adjustViewBounds=true;maxHeight=UiKit.dp(this@ProgressActivity,300)})}
                }
                items.addView(c)
            }
            if(docs.isEmpty())items.addView(UiKit.label(this,"No progress updates yet."))
        }
    }
    override fun onStop(){listener?.remove();listener=null;super.onStop()}
}
