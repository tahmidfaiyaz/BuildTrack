package com.example.buildtrack

import android.os.Bundle
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue

class AddProgressActivity:AppCompatActivity(){
    private var photo=""
    private lateinit var preview:ImageView
    private val picker=registerForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null){
            val coded=ImageCodec.encode(this,uri)
            if(coded==null)UiKit.toast(this,"Image too large or unsupported. Choose a smaller photo.")
            else{photo=coded;ImageCodec.decode(photo)?.let{preview.setImageBitmap(it)}}
        }
    }
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        val projectId=UiKit.projectId(this);val root=UiKit.root(this,"Post Progress Update")
        val notes=UiKit.input(this,"Description / Work completed")
        val percent=UiKit.input(this,"Overall completion percentage (0-100)",true)
        root.addView(notes);root.addView(percent)
        preview=ImageView(this).apply{adjustViewBounds=true;maxHeight=UiKit.dp(this@AddProgressActivity,260)}
        root.addView(UiKit.button(this,"Select Site Photo (optional)"){picker.launch("image/*")})
        root.addView(preview)
        val save=UiKit.button(this,"Post Update"){
            val uid=UiKit.uid?:return@button
            val value=percent.text.toString().toLongOrNull()
            if(value==null||value !in 0..100){percent.error="Enter 0 to 100";return@button}
            if(notes.text.toString().isBlank()){notes.error="Write a short update";return@button}
            val projectRef=UiKit.db.collection("projects").document(projectId)
            val updateRef=UiKit.db.collection("progress_updates").document()
            val data=hashMapOf<String,Any>("projectId" to projectId,"contractorId" to uid,
                "notes" to notes.text.toString().trim(),"completionPercent" to value,
                "date" to UiKit.today(),"imageBase64" to photo,"createdAt" to FieldValue.serverTimestamp())
            UiKit.db.runTransaction {tr->
                val p=tr.get(projectRef)
                if(!p.exists()||p.getString("contractorId")!=uid)throw IllegalStateException("Project not accessible")
                tr.update(projectRef,mapOf("completionPercent" to value,"updatedAt" to FieldValue.serverTimestamp()))
                tr.set(updateRef,data)
                true
            }.addOnSuccessListener{UiKit.toast(this,"Progress posted and project updated");finish()}
                .addOnFailureListener{UiKit.toast(this,"Failed: ${it.localizedMessage}")}
        }
        save.isEnabled=false;root.addView(save);root.addView(UiKit.button(this,"Cancel"){finish()})
        UiKit.requireProject(this,projectId){save.isEnabled=true}
    }
}
