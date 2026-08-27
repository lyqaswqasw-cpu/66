package com.example.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

object NotificationHelper {
    private const val TAG = "NotificationHelper"
    const val CHANNEL_ID = "plus90_notifications_channel"
    const val CHANNEL_NAME = "إشعارات تطبيق +90"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val existing = notificationManager?.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "قناة إشعارات البث المباشر والأخبار والمباريات"
                    enableLights(true)
                    enableVibration(true)
                }
                notificationManager?.createNotificationChannel(channel)
                Log.d(TAG, "Notification Channel '$CHANNEL_ID' ensured successfully.")
            }
        }
    }

    suspend fun showSystemNotification(
        context: Context,
        title: String,
        body: String,
        imageUrl: String? = null,
        targetScreen: String = "notifications",
        notificationId: Int = (System.currentTimeMillis() % 100000).toInt()
    ) = withContext(Dispatchers.IO) {
        try {
            ensureNotificationChannel(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("target_screen", targetScreen)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)

            if (!imageUrl.isNullOrBlank()) {
                try {
                    val url = URL(imageUrl)
                    val connection = url.openConnection()
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    connection.doInput = true
                    connection.connect()
                    val stream = connection.getInputStream()
                    val bitmap: Bitmap? = BitmapFactory.decodeStream(stream)
                    if (bitmap != null) {
                        builder.setStyle(
                            NotificationCompat.BigPictureStyle()
                                .bigPicture(bitmap)
                                .setSummaryText(body)
                        )
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to load notification image bitmap: ${e.message}")
                    builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
                }
            } else {
                builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.notify(notificationId, builder.build())
            Log.d(TAG, "System notification displayed successfully (ID=$notificationId)")
        } catch (e: Exception) {
            Log.e(TAG, "Error displaying system notification: ${e.message}", e)
        }
    }
}
