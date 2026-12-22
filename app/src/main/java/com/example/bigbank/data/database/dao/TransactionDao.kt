package com.example.bigbank.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.bigbank.data.database.entities.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    // Последние 10 операций
    @Query(
        """
        SELECT * FROM transactions
        WHERE accountId IN (SELECT id FROM accounts WHERE userId = :userId)
        ORDER BY date DESC
        LIMIT 10
        """
    )
    fun getRecentTransactions(userId: Long): Flow<List<Transaction>>

    // Все операции по дате
    @Query(
        """
        SELECT * FROM transactions
        WHERE accountId IN (SELECT id FROM accounts WHERE userId = :userId)
        ORDER BY date DESC
        """
    )
    fun getAllTransactionsByDate(userId: Long): Flow<List<Transaction>>

    // Все операции по сумме
    @Query(
        """
        SELECT * FROM transactions
        WHERE accountId IN (SELECT id FROM accounts WHERE userId = :userId)
        ORDER BY ABS(amount) DESC
        """
    )
    fun getAllTransactionsByAmount(userId: Long): Flow<List<Transaction>>

    // Операция по id
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): Transaction?

    // Добавить операцию
    @Insert
    suspend fun insertTransaction(transaction: Transaction)
}