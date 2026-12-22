package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.bigbank.data.database.entities.BudgetCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    // Бюджеты пользователя
    @Query("SELECT * FROM budgets WHERE userId = :userId")
    fun getBudgetsByUser(userId: Long): Flow<List<BudgetCategory>>

    // Добавить или заменить бюджет
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetCategory)

    // Удалить бюджет
    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudget(id: Long)
}