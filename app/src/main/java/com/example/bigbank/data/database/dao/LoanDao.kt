package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.bigbank.data.database.entities.Loan
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanDao {
    // Кредиты пользователя, новые сверху
    @Query("SELECT * FROM loans WHERE userId = :userId ORDER BY startDate DESC")
    fun getLoansByUser(userId: Long): Flow<List<Loan>>

    // Кредит по id
    @Query("SELECT * FROM loans WHERE id = :id LIMIT 1")
    suspend fun getLoanById(id: Long): Loan?

    // Оформить кредит
    @Insert
    suspend fun insertLoan(loan: Loan): Long

    // Обновить кредит
    @Update
    suspend fun updateLoan(loan: Loan)

    // Удалить кредит после погашения
    @Query("DELETE FROM loans WHERE id = :id")
    suspend fun deleteLoan(id: Long)
}