package dev.bg.octo.data.internal.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.bg.octo.data.internal.Notification

@Entity(tableName = "notifications")
data class Notification(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "provider")
    val provider: Notification.ProviderType,
    @ColumnInfo(name = "type")
    val type: Notification.NotificationType,
    @ColumnInfo(name = "scheduled_for")
    val scheduledFor: Long,
    @ColumnInfo(name = "price")
    val price: Float,
    @ColumnInfo(name = "c")
    val child: Boolean
)