package dev.bg.octo.receiver

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.bg.octo.MainActivity
import dev.bg.octo.R
import dev.bg.octo.data.internal.Notification

class TariffAlarmReceiver: BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        with(NotificationManagerCompat.from(context)) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                notify(
                    intent?.getIntExtra("id", 0) ?: 0,
                    NotificationCompat.Builder(context, Notification.TARIFF_ALERT_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle(intent?.getStringExtra("title"))
                        .setContentText(intent?.getStringExtra("message"))
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setContentIntent(
                            Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }.let {
                                PendingIntent.getBroadcast(
                                    context,
                                    0,
                                    it,
                                    PendingIntent.FLAG_IMMUTABLE
                                )
                            }
                        )
                        .setAutoCancel(true)
                        .build()
                )
            }
        }
    }

}