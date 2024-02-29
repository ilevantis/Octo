package dev.bg.octo.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.bg.octo.data.internal.db.Notification
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications")
    fun getAllNotifications(): List<Notification>

    @Query("SELECT * FROM notifications")
    fun getAllNotificationsFlow(): Flow<List<Notification>>

    @Query("SELECT * FROM notifications WHERE id = :id")
    fun getNotificationById(id: Long): Notification

    @Query("SELECT EXISTS(SELECT id FROM notifications WHERE scheduled_for = :time AND price = :price)")
    fun doesNotificationExist(
        time: Long,
        price: Float
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertNotification(notification: Notification)

    @Query("DELETE FROM notifications WHERE id = :id")
    fun deleteNotification(id: Long): Int

    @Query("DELETE FROM notifications WHERE scheduled_for < :time AND (type = 'Custom' OR c = 1)")
    fun deleteOldNotifications(time: Long): Int

    @Query("DELETE FROM notifications")
    fun deleteAllNotifications(): Int

}