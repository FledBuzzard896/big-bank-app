package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.bigbank.data.database.entities.Account
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    // Счета пользователя
    @Query("SELECT * FROM accounts WHERE userId = :userId")
    fun getAccountsByUser(userId: Long): Flow<List<Account>>

    // Счёт по id
    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): Account?

    // Создать счёт
    @Insert
    suspend fun insertAccount(account: Account): Long

    // Обновить счёт
    @Update
    suspend fun updateAccount(account: Account)
}