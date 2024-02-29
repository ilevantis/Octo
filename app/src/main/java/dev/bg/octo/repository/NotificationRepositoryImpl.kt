package dev.bg.octo.repository

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.bg.octo.MainActivity
import dev.bg.octo.R
import dev.bg.octo.api.NtfyApi
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.data.request.NtfyScheduledNotificationRequest
import dev.bg.octo.db.dao.NotificationDao
import dev.bg.octo.receiver.TariffAlarmReceiver
import dev.bg.octo.util.ktx.getTariffsFromNow
import dev.bg.octo.util.ktx.toDecimalPlaces
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import dev.bg.octo.data.internal.db.Notification as NotificationRecord

interface NotificationRepository {
    suspend fun getStoredNotifications(): List<NotificationRecord>
    fun getStoredNotificationsFlow(): Flow<List<NotificationRecord>>
    suspend fun scheduleNotification(
        notification: NotificationRecord,
        store: Boolean = true
    ): Exception?
    suspend fun scheduleNotification(
        type: Notification.NotificationType,
        delay: Long,
        price: Float,
    ): Exception?
    suspend fun scheduleNotification(
        title: String,
        type: Notification.NotificationType,
        delay: Long,
        price: Float,
    ): Exception?
    suspend fun scheduleNotification(
        title: String,
        message: String,
        type: Notification.NotificationType,
        delay: Long,
        price: Float,
        store: Boolean = true,
        child: Boolean = false
    ): Exception?
    suspend fun scheduleRecurringNotifications()
    suspend fun setupRecurringNotification(
        type: Notification.NotificationType,
        delay: Long,
        price: Float?
    )
    suspend fun deleteNotification(
        id: Long
    ): Int
    suspend fun deleteNotification(
        notification: NotificationRecord
    ): Int
    suspend fun deleteAllNotifications()
}

class NotificationRepositoryImpl @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val ntfyApi: NtfyApi,
    private val notificationDao: NotificationDao,
    private val octopusRepository: OctopusRepository,
    private val mmkvRepository: MMKVRepository,
    private val alarmManager: AlarmManager
): NotificationRepository {

    override suspend fun getStoredNotifications(): List<NotificationRecord> = withContext(Dispatchers.IO) {
        async(this.coroutineContext) {
            deleteOldNotifications()
        }.await()
        return@withContext notificationDao.getAllNotifications()
    }

    override fun getStoredNotificationsFlow(): Flow<List<NotificationRecord>> {
        return notificationDao
            .getAllNotificationsFlow()
            .distinctUntilChanged()
    }

    override suspend fun scheduleNotification(
        notification: NotificationRecord,
        store: Boolean
    ): Exception? {
        return scheduleNotification(
            ctx.getString(R.string.price_alert),
            ctx.getString(R.string.notification_message, "${notification.price.toDecimalPlaces(2)}p"),
            type = notification.type,
            delay = notification.scheduledFor,
            price = notification.price,
            store = store,
            child = notification.child
        )
    }

    override suspend fun scheduleNotification(
        type: Notification.NotificationType,
        delay: Long,
        price: Float,
    ): Exception? {
        return scheduleNotification(
            title = ctx.getString(R.string.price_alert),
            message = ctx.getString(R.string.notification_message, "${price.toDecimalPlaces(2)}p"),
            type = type,
            delay = delay,
            price = price,
        )
    }

    override suspend fun scheduleNotification(
        title: String,
        type: Notification.NotificationType,
        delay: Long,
        price: Float,
    ): Exception? {
        return scheduleNotification(
            title = title,
            message = ctx.getString(R.string.notification_message, "${price.toDecimalPlaces(2)}p"),
            type = type,
            delay = delay,
            price = price,
        )
    }

    // delay is unix seconds
    override suspend fun scheduleNotification(
        title: String,
        message: String,
        type: Notification.NotificationType,
        delay: Long,
        price: Float,
        store: Boolean,
        child: Boolean
    ): Exception? {
        if (doesNotificationExist(delay, price)) return null
        val regionCode = mmkvRepository.regionCode
        val provider = mmkvRepository.notificationProvider
        if (provider == Notification.ProviderType.Ntfy) {
            val storedUri = mmkvRepository.ntfyUrl
            if (storedUri != null) {
                val uri = Uri.parse(storedUri)
                val topic = if ((uri.path ?: Notification.getFallbackNtfyTopic(regionCode)).isEmpty()) Notification.getFallbackNtfyTopic(regionCode) else uri.path!!
                try {
                    ntfyApi.scheduleNtfyNotification(
                        "${uri.scheme}://${uri.host}",
                        NtfyScheduledNotificationRequest(
                            topic,
                            title,
                            message,
                            priority = 3,
                            delay.toString()
                        )
                    )
                    if (store) {
                        storeNotification(
                            NotificationRecord(
                                provider = Notification.ProviderType.Ntfy,
                                type = type,
                                scheduledFor = delay,
                                price = price,
                                child = child
                            )
                        )
                    }
                    Timber.d("Scheduled notification using ntfy")
                    return null
                } catch (e: Exception) {
                    Timber.d("scheduleNotification (ntfy) - caught $e")
                    return e
                }
            }
        }
        if (provider == Notification.ProviderType.Local) {
            val record = NotificationRecord(
                provider = Notification.ProviderType.Local,
                type = type,
                scheduledFor = delay,
                price = price,
                child = child
            )
            val intent = Intent(ctx, TariffAlarmReceiver::class.java).apply {
                putExtra("id", record.hashCode())
                putExtra("title", title)
                putExtra("message", message)
            }.let {
                buildPendingIntent(record)
            }
            if (mmkvRepository.notificationUseAlarmClock) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(
                        delay * 1000L,
                        buildPendingIntent(record)
                    ),
                    intent
                )
                Timber.d("Alarm mode: Precise")
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    delay * 1000L,
                    intent
                )
                Timber.d("Alarm mode: Normal")
            }
            if (store) {
                storeNotification(record)
            }
            Timber.d("Scheduled notification using local provider")
        }
        return null
    }

    override suspend fun scheduleRecurringNotifications() {
        val notifications = getStoredNotifications()
        val recurringNotifications = notifications.filter { n ->
            n.type != Notification.NotificationType.Custom &&
            !n.child
        }
        val tariffs = octopusRepository.getAgileTariffs()?.getTariffsFromNow(inclusive = false)

        if (recurringNotifications.isNotEmpty()) {
            recurringNotifications.forEach { n ->
                tariffs
                    ?.filter { t ->
                        when (n.type) {
                            Notification.NotificationType.PriceX -> (t.valueIncVat ?: Float.MAX_VALUE) < n.price
                            Notification.NotificationType.PriceNegative -> (t.valueIncVat ?: Float.MAX_VALUE) < 0f
                            else -> false
                        }
                    }
                    ?.forEach { t ->
                        val latestChild = getStoredNotifications()
                            .filter { x -> x.child && x.type == n.type }
                            .maxByOrNull { x -> x.scheduledFor }
                        latestChild?.also {
                            if (t.validFromAsUnix() >= it.scheduledFor + n.scheduledFor) {
                                scheduleNotification(
                                    NotificationRecord(
                                        provider = n.provider,
                                        type = n.type,
                                        scheduledFor = t.validFromAsUnix(),
                                        price = t.valueIncVat ?: if (n.type == Notification.NotificationType.PriceX) n.price else 0f,
                                        child = true
                                    ),
                                    store = true
                                )
                            }
                        }?: run {
                            scheduleNotification(
                                NotificationRecord(
                                    provider = n.provider,
                                    type = n.type,
                                    scheduledFor = t.validFromAsUnix(),
                                    price = t.valueIncVat ?: if (n.type == Notification.NotificationType.PriceX) n.price else 0f,
                                    child = true
                                ),
                                store = true
                            )
                        }
                    }
            }
        }
    }

    override suspend fun setupRecurringNotification(
        type: Notification.NotificationType,
        delay: Long,
        price: Float?
    ) {
        Timber.d("Setting up $type recurring notification with ${delay/ 60 / 60}h cooldown at price: $price")
        storeNotification(
            NotificationRecord(
                provider = mmkvRepository.notificationProvider,
                type = type,
                scheduledFor = delay,
                price = price ?: 0f,
                child = false
            )
        )
        return scheduleRecurringNotifications()
    }

    override suspend fun deleteNotification(
        id: Long
    ): Int = withContext(Dispatchers.IO) {
        val r = getNotificationById(id)
        if (r.provider == Notification.ProviderType.Local) {
            alarmManager.cancel(buildPendingIntent(r))
            Timber.d("Local notification cancelled $id")
        }
        return@withContext notificationDao.deleteNotification(id)
    }

    override suspend fun deleteNotification(
        notification: NotificationRecord
    ): Int = withContext(Dispatchers.IO) {
        if (notification.provider == Notification.ProviderType.Local) {
            alarmManager.cancel(buildPendingIntent(notification))
            Timber.d("Local notification cancelled $notification.id")
        }
        return@withContext notificationDao.deleteNotification(notification.id)
    }

    override suspend fun deleteAllNotifications() = withContext(Dispatchers.IO) {
        async {
            getStoredNotifications().forEach { n ->
                deleteNotification(n)
            }
        }.await()
    }

    private fun buildPendingIntent(
        notification: NotificationRecord,
        intent: Intent? = null
    ): PendingIntent {
        return PendingIntent.getBroadcast(
            ctx,
            notification.id.hashCode(),
            intent ?: Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private suspend fun getNotificationById(
        id: Long
    ) = withContext(Dispatchers.IO) {
        return@withContext notificationDao.getNotificationById(id)
    }

    private suspend fun storeNotification(
        notification: NotificationRecord
    ) = withContext(Dispatchers.IO) {
        return@withContext notificationDao.insertNotification(notification)
    }

    private suspend fun doesNotificationExist(
        time: Long,
        price: Float
    ): Boolean = withContext(Dispatchers.IO) {
        return@withContext notificationDao.doesNotificationExist(time, price)
    }

    private suspend fun deleteOldNotifications() = withContext(Dispatchers.IO) {
        return@withContext notificationDao.deleteOldNotifications(System.currentTimeMillis() / 1000L)
    }

}