package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppNotificationDao {

  @Query("SELECT * FROM app_notifications ORDER BY timestamp DESC")
  fun observeAllNotifications(): Flow<List<AppNotificationEntity>>

  @Query("SELECT COUNT(*) FROM app_notifications WHERE isRead = 0")
  fun observeUnreadCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(notification: AppNotificationEntity): Long

  @Query("UPDATE app_notifications SET isRead = 1 WHERE id = :id")
  suspend fun markAsRead(id: Long)

  @Query("UPDATE app_notifications SET isRead = 1 WHERE isRead = 0")
  suspend fun markAllAsRead()

  @Query("DELETE FROM app_notifications")
  suspend fun clearAll()
}
