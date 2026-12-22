package com.example.bigbank.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId")]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val amount: Long,          // плюс — доход, минус — расход
    val date: Long = System.currentTimeMillis(),
    val category: String,
    val counterparty: String,
    val status: String = "COMPLETED",
    val description: String? = null,
    val type: String           // TRANSFER, PAYMENT, DEPOSIT, LOAN и т.д.
)