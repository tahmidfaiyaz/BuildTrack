package com.example.buildtrack

import android.Manifest
import android.app.AlertDialog
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.net.Uri
import android.os.Bundle
import android.graphics.BitmapFactory
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File

/** Private local gallery: intentionally does not upload images to Cloud Storage. */
class SitePhotosActivity : AppCompatActivity() {
    private var projectId = ""
    private var selected: Uri? = null
    private var cameraFile: File? = null
    private lateinit var preview: ImageView
    private lateinit var caption: android.widget.EditText
    private lateinit var stage: android.widget.Spinner
    private lateinit var gallery: LinearLayout
    private lateinit var status: TextView

    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) { selected = uri; updatePreview() }
    }
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera() else UiKit.toast(this, "Camera permission denied; select a gallery photo instead")
    }
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            cameraFile?.let {
                selected = FileProvider.getUriForFile(this, "$packageName.fileprovider", it)
                updatePreview()
            }
        } else cameraFile?.delete()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectId = UiKit.projectId(this)
        val root = UiKit.root(this, "Project Site Photos")
        root.addView(UiKit.label(this,
            "Photos are stored privately on THIS phone. No Firebase Storage and no billing. They are not synced to other devices.", 13))
        caption = UiKit.input(this, "Caption (e.g., Foundation completed)")
        stage = UiKit.drop(this, listOf("Foundation", "Structure", "Brickwork", "Electrical", "Finishing", "Other"))
        root.addView(UiKit.label(this, "Photo details", 17, true))
        root.addView(caption)
        root.addView(stage)
        root.addView(UiKit.button(this, "Choose Photo from Gallery") {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        })
        root.addView(UiKit.button(this, "Take Site Photo with Camera") {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else cameraPermission.launch(Manifest.permission.CAMERA)
        })
        preview = ImageView(this).apply {
            adjustViewBounds = true
            maxHeight = UiKit.dp(this@SitePhotosActivity, 240)
            visibility = View.GONE
        }
        root.addView(preview)
        root.addView(UiKit.button(this, "Save Selected Photo") { savePhoto() })
        status = UiKit.label(this, "", 13)
        root.addView(status)
        root.addView(UiKit.button(this, "Compare before & after photos") { comparePhotos() })
        root.addView(UiKit.label(this, "Site Photo Timeline", 21, true))
        gallery = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(gallery)
        root.addView(UiKit.button(this, "Back to Project") { finish() })
    }

    private fun openCamera() {
        try {
            val folder = File(cacheDir, "camera").apply { mkdirs() }
            val temp = File.createTempFile("site_", ".jpg", folder)
            cameraFile = temp
            camera.launch(FileProvider.getUriForFile(this, "$packageName.fileprovider", temp))
        } catch (e: Exception) { UiKit.toast(this, "Unable to open camera: ${e.localizedMessage}") }
    }

    override fun onResume() {
        super.onResume()
        UiKit.requireProject(this, projectId) { refresh() }
    }
    private fun updatePreview() {
        val uri = selected ?: return
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var factor = 1
            while (bounds.outWidth / factor > 640 || bounds.outHeight / factor > 640) factor *= 2
            val bitmap = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = factor })
            }
            if (bitmap == null) throw IllegalStateException("Unsupported photo")
            preview.setImageBitmap(bitmap)
            preview.visibility = View.VISIBLE
            status.text = "Photo selected. Add caption and save it."
        } catch (e: Exception) { UiKit.toast(this, "Cannot preview photo: ${e.localizedMessage}") }
    }
    private fun savePhoto() {
        val uri = selected
        val uid = UiKit.uid
        if (uri == null || uid == null) { UiKit.toast(this, "Choose a photo first"); return }
        try {
            SitePhotoStore.add(this, uid, projectId, uri,
                caption.text.toString().trim().take(250), stage.selectedItem.toString())
            selected = null
            preview.visibility = View.GONE
            caption.text.clear()
            cameraFile?.delete(); cameraFile = null
            status.text = "Saved on this device (not uploaded to Firestore)"
            refresh()
        } catch (e: Exception) { UiKit.toast(this, "Photo save failed: ${e.localizedMessage}") }
    }
    private fun comparePhotos() {
        val uid=UiKit.uid ?: return
        val photos=SitePhotoStore.list(this,uid,projectId).sortedBy{it.createdAt}
        if(photos.size<2){UiKit.toast(this,"Save at least two site photos first");return}
        val date=java.text.SimpleDateFormat("dd MMM yyyy HH:mm",java.util.Locale.getDefault())
        val labels=photos.map{"${date.format(java.util.Date(it.createdAt))} • ${it.stage} • ${it.caption.take(40)}"}.toTypedArray()
        AlertDialog.Builder(this).setTitle("Choose before photo").setItems(labels){_,first->
            val later=photos.indices.filter{it>first}
            if(later.isEmpty()){UiKit.toast(this,"Choose an earlier photo");return@setItems}
            AlertDialog.Builder(this).setTitle("Choose after photo").setItems(later.map{labels[it]}.toTypedArray()){_,second->
                val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;setPadding(UiKit.dp(this@SitePhotosActivity,12),0,UiKit.dp(this@SitePhotosActivity,12),0)}
                listOf("BEFORE" to photos[first],"AFTER" to photos[later[second]]).forEach{(title,photo)->
                    val column=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(4,0,4,0)}
                    column.addView(UiKit.label(this,title,15,true));column.addView(ImageView(this).apply{layoutParams=LinearLayout.LayoutParams(-1,UiKit.dp(this@SitePhotosActivity,180));scaleType=ImageView.ScaleType.CENTER_INSIDE;setImageBitmap(BitmapFactory.decodeFile(SitePhotoStore.file(this@SitePhotosActivity,uid,projectId,photo).absolutePath,BitmapFactory.Options().apply{inSampleSize=2}))});column.addView(UiKit.label(this,date.format(java.util.Date(photo.createdAt))+"\n"+photo.stage+"\n"+photo.caption,12));row.addView(column,LinearLayout.LayoutParams(0,-2,1f))
                }
                val scroll=android.widget.ScrollView(this).apply{addView(row)};AlertDialog.Builder(this).setTitle("Site progress comparison").setView(scroll).setPositiveButton("Done",null).show()
            }.setNegativeButton("Cancel",null).show()
        }.setNegativeButton("Cancel",null).show()
    }
    private fun refresh() {
        val uid = UiKit.uid ?: return
        gallery.removeAllViews()
        val items = SitePhotoStore.list(this, uid, projectId)
        if (items.isEmpty()) gallery.addView(UiKit.label(this, "No photos yet. Add a photo to document site progress."))
        items.forEach { item ->
            val card = UiKit.card(this)
            val image = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(-1, UiKit.dp(this@SitePhotosActivity, 190))
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundResource(R.drawable.pr_blueprint)
                clipToOutline = true
                val file = SitePhotoStore.file(this@SitePhotosActivity, uid, projectId, item)
                val bounds = BitmapFactory.Options().apply { inSampleSize = 2 }
                setImageBitmap(BitmapFactory.decodeFile(file.absolutePath, bounds))
                setOnClickListener {
                    val full = ImageView(this@SitePhotosActivity).apply {
                        adjustViewBounds = true
                        setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
                    }
                    AlertDialog.Builder(this@SitePhotosActivity).setView(full).setPositiveButton("Close", null).show()
                }
            }
            card.addView(image)
            card.addView(UiKit.label(this, (if (item.cover) "★ COVER PHOTO  •  " else "") + item.stage, 15, true))
            card.addView(UiKit.label(this, if (item.caption.isBlank()) "No caption" else item.caption, 14))
            card.addView(UiKit.label(this,
                java.text.SimpleDateFormat("dd MMM yyyy • HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date(item.createdAt)), 12))
            if (!item.cover) card.addView(UiKit.button(this, "Use as Project Cover") {
                SitePhotoStore.setCover(this, uid, projectId, item.id); refresh()
            })
            card.addView(UiKit.button(this, "Delete Photo") {
                AlertDialog.Builder(this).setTitle("Delete this photo?")
                    .setMessage("The local photo cannot be recovered after deletion.")
                    .setPositiveButton("Delete") { _, _ ->
                        SitePhotoStore.remove(this, uid, projectId, item.id); refresh()
                    }.setNegativeButton("Cancel", null).show()
            })
            gallery.addView(card)
        }
    }
}
