package dev.bg.octo.util.ktx

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import dev.bg.octo.R
import dev.bg.octo.data.internal.Notification

fun Context.createNotificationChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        (this.getSystemService(Application.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
            NotificationChannel(
                Notification.TARIFF_ALERT_CHANNEL_ID,
                this.getString(R.string.tariff_price_alert_notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = this@createNotificationChannels.getString(R.string.tariff_price_alert_notification_channel_description)
            }
        )
    }
}