package dev.bg.octo.db

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.bg.octo.data.internal.db.Notification
import dev.bg.octo.data.internal.db.StoredTariff
import dev.bg.octo.db.dao.NotificationDao
import dev.bg.octo.db.dao.TariffHistoryDao

@Database(
    entities = [
        StoredTariff::class,
        Notification::class
    ],
    version = 1,
    exportSchema = true
)
abstract class OctoDatabase: RoomDatabase() {
    abstract fun tariffHistoryDao(): TariffHistoryDao
    abstract fun notificationDao(): NotificationDao
}