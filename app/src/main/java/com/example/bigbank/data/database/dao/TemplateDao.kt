package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.bigbank.data.database.entities.Template
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {
    // Шаблоны пользователя
    @Query("SELECT * FROM templates WHERE userId = :userId")
    fun getTemplatesByUser(userId: Long): Flow<List<Template>>

    // Сохранить шаблон
    @Insert
    suspend fun insertTemplate(template: Template)

    // Удалить шаблон
    @Delete
    suspend fun deleteTemplate(template: Template)
}