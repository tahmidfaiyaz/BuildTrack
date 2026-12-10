package com.example.buildtrack

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FieldValue
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

/** Contractor scans a worker-specific QR to mark today's attendance. */
class QrAttendanceActivity:AppCompatActivity(){
    private var projectId=""
    private lateinit var items:LinearLayout
    private val scanner=registerForActivityResult(ScanContract()){ result ->
        val code=result.contents
        if(code!=null)handleScan(code)
    }
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState)
        projectId=UiKit.projectId(this)
        val root=UiKit.root(this,"Worker QR Attendance")
        root.addView(UiKit.label(this,"Show a worker's QR on another device (or print it), then scan with this device's camera. Only the authenticated contractor can mark attendance."))
        root.addView(UiKit.button(this,"Scan Worker QR"){
            val options=ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Scan a BuildTrack worker QR")
                .setBeepEnabled(false).setOrientationLocked(false)
            scanner.launch(options)
        })
        items=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(items)
        root.addView(UiKit.button(this,"Back"){finish()})
    }
    override fun onResume(){super.onResume();UiKit.requireProject(this,projectId){load()}}
    private fun load(){val uid=UiKit.uid?:return
        UiKit.db.collection("workers").whereEqualTo("contractorId",uid).get().addOnSuccessListener{snap->
            items.removeAllViews()
            val workers=snap.documents.filter{it.getString("projectId")==projectId}
            workers.forEach { worker ->
                val c=UiKit.card(this)
                c.addView(UiKit.label(this,worker.getString("name")?:"Worker",18,true))
                c.addView(UiKit.button(this,"Show Worker QR"){
                    val payload="BUILDTRACK|$projectId|${worker.id}"
                    try{
                        val matrix=MultiFormatWriter().encode(payload,BarcodeFormat.QR_CODE,420,420)
                        val bmp=Bitmap.createBitmap(matrix.width,matrix.height,Bitmap.Config.ARGB_8888)
                        for(y in 0 until matrix.height)for(x in 0 until matrix.width)
                            bmp.setPixel(x,y,if(matrix[x,y])Color.BLACK else Color.WHITE)
                        val img=ImageView(this).apply{setImageBitmap(bmp);adjustViewBounds=true;maxHeight=UiKit.dp(this@QrAttendanceActivity,350)}
                        androidx.appcompat.app.AlertDialog.Builder(this).setTitle("QR for ${worker.getString("name")?:"Worker"}")
                            .setView(img).setPositiveButton("Close",null).show()
                    }catch(e:Exception){UiKit.toast(this,"Cannot generate QR: ${e.localizedMessage}")}
                })
                items.addView(c)
            }
            if(workers.isEmpty())items.addView(UiKit.label(this,"Add workers first."))
        }.addOnFailureListener{UiKit.toast(this,"Workers: ${it.localizedMessage}")}
    }
    private fun handleScan(raw:String){
        val parts=raw.split('|')
        if(parts.size!=3 || parts[0]!="BUILDTRACK" || parts[1]!=projectId){UiKit.toast(this,"This QR does not belong to the selected project");return}
        val uid=UiKit.uid?:return
        val workerId=parts[2]
        UiKit.db.collection("workers").document(workerId).get().addOnSuccessListener{worker->
            if(!worker.exists()||worker.getString("projectId")!=projectId||worker.getString("contractorId")!=uid){
                UiKit.toast(this,"Worker not found in this project");return@addOnSuccessListener
            }
            val date=UiKit.today()
            val data=hashMapOf<String,Any>("projectId" to projectId,"workerId" to workerId,
                "contractorId" to uid,"date" to date,"status" to "Present","updatedAt" to FieldValue.serverTimestamp())
            UiKit.db.collection("attendance").document("${date}_${workerId}").set(data)
                .addOnSuccessListener{UiKit.toast(this,"${worker.getString("name")?:"Worker"} marked Present for $date")}
                .addOnFailureListener{UiKit.toast(this,"Attendance failed: ${it.localizedMessage}")}
        }.addOnFailureListener{UiKit.toast(this,"Unable to verify scanned QR")}
    }
}
