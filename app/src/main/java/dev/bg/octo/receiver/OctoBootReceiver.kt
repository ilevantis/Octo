package dev.bg.octo.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import dagger.hilt.android.AndroidEntryPoint
import dev.bg.octo.BuildConfig
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.repository.NotificationRepository
import dev.bg.octo.util.ktx.asyncReceiver
import dev.bg.octo.util.ktx.createNotificationChannels
import javax.inject.Inject

@AndroidEntryPoint
class OctoBootReceiver: BroadcastReceiver() {

    @Inject
    lateinit var notificationRepository: NotificationRepository

    override fun onReceive(context: Context?, intent: Intent?) = asyncReceiver {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && context != null) {
            context.createNotificationChannels()
            val toCreate = notificationRepository
                .getStoredNotifications()
                .filter { n ->
                    n.provider == Notification.ProviderType.Local &&
                    (n.type == Notification.NotificationType.Custom || n.child)
                }
            toCreate.forEach { notification ->
                notificationRepository.scheduleNotification(notification, store = false)
            }
            if (BuildConfig.DEBUG) {
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "Octo scheduled ${toCreate.size} notifications", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

}