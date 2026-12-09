package com.example.buildtrack

import android.app.AlertDialog
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.DocumentSnapshot

/** Configurable weighted stages. Completion is recorded separately until explicitly applied. */
class MilestonesActivity:AppCompatActivity(){
    private var projectId=""
    private lateinit var items:LinearLayout
    private var verified=false
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this);val root=UiKit.root(this,"Construction Timeline")
        root.addView(UiKit.label(this,"Define weighted milestones, compare planned and actual dates, and review photos for each stage.",14))
        root.addView(UiKit.button(this,"Add milestone"){if(verified)edit(null)})
        root.addView(UiKit.button(this,"Open site photo gallery"){if(verified)UiKit.go(this,SitePhotosActivity::class.java,projectId)})
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back"){finish()})
    }
    override fun onResume(){super.onResume();verified=false;UiKit.requireProject(this,projectId){verified=true;load()}}
    private fun load(){val uid=UiKit.uid?:return
        items.removeAllViews();items.addView(UiKit.label(this,"Loading timeline…"))
        UiKit.db.collection("milestones").whereEqualTo("contractorId",uid).get().addOnSuccessListener{snap->
            val stages=snap.documents.filter{it.getString("projectId")==projectId}.sortedBy{it.getString("plannedDate")}
            items.removeAllViews()
            val progress=DecisionMath.milestoneProgress(stages.map{(it.getLong("weight")?:0L) to (it.getString("status")=="Completed")})
            val summary=UiKit.card(this);summary.addView(UiKit.label(this,"${progress?:0}% weighted milestone completion",24,true));summary.addView(UiKit.label(this,"${stages.count{it.getString("status")=="Completed"}} of ${stages.size} stages completed. Weights are relative; totals need not equal 100.",13));items.addView(summary)
            if(progress!=null)items.addView(UiKit.button(this,"Apply milestone % to project"){AlertDialog.Builder(this).setTitle("Update project completion?").setMessage("Set the main project completion to $progress% based on the milestones currently displayed.").setPositiveButton("Apply"){_,_->
                UiKit.db.collection("projects").document(projectId).update(mapOf("completionPercent" to progress.toLong(),"updatedAt" to FieldValue.serverTimestamp())).addOnSuccessListener{UiKit.toast(this,"Project completion updated")}.addOnFailureListener{UiKit.toast(this,"Update failed: ${it.localizedMessage}")}
            }.setNegativeButton("Cancel",null).show()})
            stages.forEach{m->val card=UiKit.card(this);val stage=m.getString("stage")?:"Other";val completed=m.getString("status")=="Completed"
                card.addView(UiKit.label(this,(if(completed)"✓  " else "○  ")+(m.getString("title")?:"Milestone"),20,true))
                val photos=SitePhotoStore.list(this,uid,projectId).filter{it.stage==stage}
                card.addView(UiKit.label(this,"$stage • weight ${m.getLong("weight")}\nPlanned: ${m.getString("plannedDate")}\nActual: ${m.getString("actualDate").orEmpty().ifBlank{"Not completed"}}\n${if(completed)"Completed" else if((m.getString("plannedDate")?:"9999")<UiKit.today())"Overdue" else "Pending"} • ${photos.size} local stage photos",14))
                photos.firstOrNull()?.let{photo->card.addView(android.widget.ImageView(this).apply{layoutParams=LinearLayout.LayoutParams(-1,UiKit.dp(this@MilestonesActivity,150));scaleType=android.widget.ImageView.ScaleType.CENTER_CROP;setImageBitmap(android.graphics.BitmapFactory.decodeFile(SitePhotoStore.file(this@MilestonesActivity,uid,projectId,photo).absolutePath,android.graphics.BitmapFactory.Options().apply{inSampleSize=3}))})}
                card.addView(UiKit.button(this,"Edit milestone"){edit(m)})
                card.addView(UiKit.button(this,if(completed)"Reopen milestone" else "Mark complete today"){
                    UiKit.db.collection("milestones").document(m.id).update(mapOf("status" to if(completed)"Pending" else "Completed","actualDate" to if(completed)"" else UiKit.today(),"updatedAt" to FieldValue.serverTimestamp())).addOnSuccessListener{load()}.addOnFailureListener{UiKit.toast(this,it.localizedMessage?:"Update failed")}
                });items.addView(card)
            }
            if(stages.isEmpty())items.addView(UiKit.label(this,"No milestones yet. Add Foundation, Structure, Brickwork or Finishing stages."))
        }.addOnFailureListener{items.removeAllViews();items.addView(UiKit.label(this,"Timeline unavailable: ${it.localizedMessage}"))}
    }
    private fun edit(doc:DocumentSnapshot?){val uid=UiKit.uid?:return
        val form=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(UiKit.dp(this@MilestonesActivity,20),0,UiKit.dp(this@MilestonesActivity,20),0)}
        val name=UiKit.input(this,"Milestone title").apply{setText(doc?.getString("title").orEmpty())};form.addView(name)
        val stages=listOf("Foundation","Structure","Brickwork","Electrical","Finishing","Other")
        val stage=UiKit.drop(this,stages).apply{setSelection(stages.indexOf(doc?.getString("stage")).coerceAtLeast(0))};form.addView(stage)
        val weight=UiKit.input(this,"Relative weight (1–100)",true).apply{setText((doc?.getLong("weight")?:25).toString())};form.addView(weight)
        var planned=doc?.getString("plannedDate")?:UiKit.today();form.addView(UiKit.dateButton(this,planned){planned=it})
        val dialog=AlertDialog.Builder(this).setTitle(if(doc==null)"New milestone" else "Edit milestone").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create()
        dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
            val title=name.text.toString().trim();val w=weight.text.toString().toLongOrNull()
            if(title.isBlank()||title.length>100||w==null||w !in 1L..100L){UiKit.toast(this,"Enter a title (1–100 characters) and weight 1–100");return@setOnClickListener}
            val values=hashMapOf<String,Any>("title" to title,"stage" to stage.selectedItem.toString(),"weight" to w,"plannedDate" to planned,"updatedAt" to FieldValue.serverTimestamp())
            val ref=UiKit.db.collection("milestones")
            val task=if(doc==null){values.putAll(mapOf("projectId" to projectId,"contractorId" to uid,"status" to "Pending","actualDate" to "","createdAt" to FieldValue.serverTimestamp()));ref.document().set(values)}else ref.document(doc.id).update(values)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled=false
            task.addOnSuccessListener{dialog.dismiss();load()}.addOnFailureListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled=true;UiKit.toast(this,it.localizedMessage?:"Save failed")}
        }};dialog.show()
    }
}
