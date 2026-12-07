package net.neighborhoodclub.swimcheckin

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

internal object ReminderNotification {
    private const val CHANNEL_ID = "lap_lane_reminder"

    fun show(context: Context) {
        val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
        val url = prefs.getString("url", null) ?: return
        val notificationManager = context.getSystemService(NotificationManager::class.java)

        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Lap lane signup reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openSignup = PendingIntent.getActivity(
            context,
            1002,
            Intent(Intent.ACTION_VIEW, Uri.parse(url)),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Lap lane signup reminder")
            .setContentText("Tap to open the signup in your browser.")
            .setContentIntent(openSignup)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(1003, notification)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderNotification.show(context)
        ReminderScheduler.scheduleNext(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleNext(context)
    }
}
