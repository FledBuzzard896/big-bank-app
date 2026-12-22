package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.bigbank.data.database.entities.AppNotification
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    // Сохранить уведомление
    @Insert
    suspend fun insert(notification: AppNotification): Long

    // Все уведомления, новые сверху
    @Query("SELECT * FROM notifications ORDER BY date DESC")
    fun getAll(): Flow<List<AppNotification>>

    // Отметить прочитанным
    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    // Очистить историю
    @Query("DELETE FROM notifications")
    suspend fun clearAll()

    // Количество непрочитанных
    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>
}