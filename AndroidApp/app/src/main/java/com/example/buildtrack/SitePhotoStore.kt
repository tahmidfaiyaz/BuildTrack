package com.example.buildtrack

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

/** Device-private photo library.
 * No Firebase Storage, no photo bytes in Firestore.
 */
data class SitePhoto(
    val id: String,
    val caption: String,
    val stage: String,
    val createdAt: Long,
    val filename: String,
    val cover: Boolean
)

object SitePhotoStore {

    private fun folder(
        context: Context,
        userId: String,
        projectId: String
    ): File {

        val key = MessageDigest.getInstance("SHA-256")
            .digest(
                "$userId::$projectId".toByteArray(Charsets.UTF_8)
            )
            .joinToString("") { "%02x".format(it) }

        return File(
            context.filesDir,
            "site_photos/$key"
        ).also { it.mkdirs() }
    }

    private fun index(
        context: Context,
        userId: String,
        projectId: String
    ) = File(
        folder(context, userId, projectId),
        "photos.json"
    )

    fun list(
        context: Context,
        userId: String,
        projectId: String
    ): List<SitePhoto> = try {

        val file = index(context, userId, projectId)

        if (!file.exists()) {
            emptyList()
        } else {

            val array = JSONArray(file.readText())

            (0 until array.length()).map { i ->

                val v = array.getJSONObject(i)

                SitePhoto(
                    v.getString("id"),
                    v.optString("caption"),
                    v.optString("stage"),
                    v.optLong("createdAt"),
                    v.getString("filename"),
                    v.optBoolean("cover")
                )

            }.sortedByDescending { it.createdAt }
        }

    } catch (_: Exception) {
        emptyList()
    }

    private fun saveIndex(
        context: Context,
        userId: String,
        projectId: String,
        photos: List<SitePhoto>
    ) {

        val arr = JSONArray()

        photos.forEach { photo ->

            arr.put(JSONObject().apply {
                put("id", photo.id)
                put("caption", photo.caption)
                put("stage", photo.stage)
                put("createdAt", photo.createdAt)
                put("filename", photo.filename)
                put("cover", photo.cover)
            })
        }

        val dest = index(context, userId, projectId)
        val temp = File(dest.parentFile, "photos.tmp")

        temp.writeText(arr.toString())

        if (!temp.renameTo(dest)) {
            dest.writeText(arr.toString())
            temp.delete()
        }
    }

    fun file(
        context: Context,
        userId: String,
        projectId: String,
        photo: SitePhoto
    ): File = File(
        folder(context, userId, projectId),
        photo.filename
    )

    fun cover(
        context: Context,
        userId: String,
        projectId: String
    ): File? {

        val list = list(context, userId, projectId)

        val chosen = list.firstOrNull { it.cover }
            ?: list.firstOrNull()

        return chosen?.let {
            file(context, userId, projectId, it)
        }?.takeIf { it.exists() }
    }

    fun add(
        context: Context,
        userId: String,
        projectId: String,
        source: Uri,
        caption: String,
        stage: String
    ): SitePhoto {

        // Read image dimensions first.
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        // FIX: Bounds-only decoding intentionally returns null.
        // Check the input stream instead of the decoder result.

        val boundsStream =
            context.contentResolver.openInputStream(source)
                ?: throw IllegalStateException(
                    "Cannot open selected photo"
                )

        boundsStream.use { stream ->
            BitmapFactory.decodeStream(
                stream,
                null,
                bounds
            )
        }

        // Validate image dimensions.
        if (bounds.outWidth < 1 || bounds.outHeight < 1) {
            throw IllegalStateException("Unsupported image")
        }

        // Reduce large images to save memory and storage.
        var sample = 1

        while (
            bounds.outWidth / sample > 1600 ||
            bounds.outHeight / sample > 1600
        ) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
        }

        // Decode the actual image.
        val bitmap =
            context.contentResolver.openInputStream(source)?.use {

                BitmapFactory.decodeStream(
                    it,
                    null,
                    options
                )

            } ?: throw IllegalStateException(
                "Cannot decode selected photo"
            )

        // Generate a unique image filename.
        val imageName =
            UUID.randomUUID().toString() + ".jpg"

        val output = File(
            folder(context, userId, projectId),
            imageName
        )

        // Save the image in private Android storage.
        try {

            FileOutputStream(output).use { stream ->

                if (!bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        80,
                        stream
                    )
                ) {
                    throw IllegalStateException(
                        "Unable to save JPEG"
                    )
                }
            }

        } catch (e: Exception) {

            output.delete()
            throw e

        } finally {

            bitmap.recycle()
        }

        // Retrieve existing photographs.
        val previous = list(
            context,
            userId,
            projectId
        )

        // Create the photo record.
        val item = SitePhoto(
            UUID.randomUUID().toString(),
            caption,
            stage,
            System.currentTimeMillis(),
            imageName,
            previous.isEmpty()
        )

        // Save photo metadata.
        saveIndex(
            context,
            userId,
            projectId,
            previous + item
        )

        return item
    }

    fun setCover(
        context: Context,
        userId: String,
        projectId: String,
        id: String
    ) {

        val photos = list(
            context,
            userId,
            projectId
        )

        if (photos.none { it.id == id }) return

        saveIndex(
            context,
            userId,
            projectId,
            photos.map {
                it.copy(cover = it.id == id)
            }
        )
    }

    fun remove(
        context: Context,
        userId: String,
        projectId: String,
        id: String
    ) {

        val previous = list(
            context,
            userId,
            projectId
        )

        val target = previous.find {
            it.id == id
        } ?: return

        val remaining = previous.filterNot {
            it.id == id
        }.toMutableList()

        // Assign another cover if the current cover is deleted.
        if (target.cover && remaining.isNotEmpty()) {

            val first = remaining[0]

            remaining[0] = first.copy(
                cover = true
            )
        }

        saveIndex(
            context,
            userId,
            projectId,
            remaining
        )

        file(
            context,
            userId,
            projectId,
            target
        ).delete()
    }
}