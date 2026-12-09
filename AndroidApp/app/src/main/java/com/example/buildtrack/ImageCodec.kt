package com.example.buildtrack

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.net.Uri
import java.io.ByteArrayOutputStream

/** Small Firestore-compatible thumbnails for prototype receipts and site photos. */
object ImageCodec {
    fun encode(c:Context,uri:Uri):String? {
        return try {
        val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,bounds)}
        val sample=BitmapFactory.Options().apply {
            var n=1
            while(bounds.outWidth/n>560 || bounds.outHeight/n>560) n*=2
            inSampleSize=n
        }
        val bmp=c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,sample)}?:return null
        val ratio=minOf(1.0,440.0/maxOf(bmp.width,bmp.height))
        val scaled=Bitmap.createScaledBitmap(bmp,(bmp.width*ratio).toInt().coerceAtLeast(1),(bmp.height*ratio).toInt().coerceAtLeast(1),true)
        val out=ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG,60,out)
        bmp.recycle();if(scaled!==bmp)scaled.recycle()
        Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP).takeIf{it.length<=180000}
    } catch(e:Exception){null}
    }
    fun decode(text:String):Bitmap? = try { val b=Base64.decode(text,Base64.DEFAULT);BitmapFactory.decodeByteArray(b,0,b.size) }catch(e:Exception){null}
}
