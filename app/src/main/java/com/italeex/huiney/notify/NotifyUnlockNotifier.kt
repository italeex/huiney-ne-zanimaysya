package com.italeex.huiney.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.italeex.huiney.R

object NotifyUnlockNotifier {

    private const val CHANNEL_ID = "unlock_offer"
    private const val NOTIFICATION_ID = 1001

    fun offer(context: Context, packageName: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(context, manager)

        val label = runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)

        val action = PendingIntent.getBroadcast(
            context,
            packageName.hashCode(),
            Intent(context, NotifyUnlockActionReceiver::class.java)
                .setAction(NotifyUnlockActionReceiver.ACTION_GRANT)
                .putExtra(NotifyUnlockActionReceiver.EXTRA_PACKAGE, packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(context.getString(R.string.notify_unlock_title, label))
            .setContentText(context.getString(R.string.notify_unlock_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.notify_unlock_action), action)
            .setContentIntent(action)
            .build()

        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    fun denied(context: Context, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(context, manager)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(context.getString(R.string.notify_unlock_denied_title))
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching { manager.notify(NOTIFICATION_ID + 1, notification) }
    }

    private fun createChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notify_unlock_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )
        manager.createNotificationChannel(channel)
    }
}
