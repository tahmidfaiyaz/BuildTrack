package com.example.buildtrack

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat

/** Device-local alert at the moment stock crosses its configured minimum. */
object StockNotifications {
    private const val CHANNEL = "buildtrack_material_alerts"
    private const val PERMISSION_REQUEST = 2209

    fun requestPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.POST_NOTIFICATIONS), PERMISSION_REQUEST)
        }
    }

    fun notifyIfCrossed(context: Context, projectId: String, name: String,
                        before: Long, after: Long, minimum: Long, unit: String = "") {
        if (!StockMath.isNewLowStock(before, after, minimum)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Material stock warnings",
                NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Alerts when construction material reaches its minimum stock level"
            })
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val target = Intent(context, ProjectDetailsActivity::class.java)
            .putExtra("projectId", projectId)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, projectId.hashCode(), target,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(if (after == 0L) "Out of stock: $name" else "Low stock: $name")
            .setContentText("Only $after $unit left. Minimum: $minimum. Consider restocking.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                "$name has $after $unit remaining; the minimum stock threshold is $minimum. Consider restocking."))
            .setContentIntent(pending).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try { manager.notify((projectId + name).hashCode(), notification) }
        catch (_: SecurityException) { /* Permission can be revoked between checking and sending. */ }
    }
}
