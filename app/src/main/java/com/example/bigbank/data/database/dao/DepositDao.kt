package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.bigbank.data.database.entities.Deposit
import kotlinx.coroutines.flow.Flow

@Dao
interface DepositDao {
    // Вклады пользователя
    @Query("SELECT * FROM deposits WHERE userId = :userId")
    fun getDepositsByUser(userId: Long): Flow<List<Deposit>>

    // Открыть вклад
    @Insert
    suspend fun insertDeposit(deposit: Deposit)

    // Закрыть вклад
    @Query("DELETE FROM deposits WHERE id = :id")
    suspend fun deleteDeposit(id: Long)
}