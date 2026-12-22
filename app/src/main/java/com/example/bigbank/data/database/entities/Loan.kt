package com.example.bigbank.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "loans",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val amount: Long,
    val interestRate: Double,
    val termMonths: Int,
    val monthlyPayment: Long,
    val remainingDebt: Long,
    val paidMonths: Int = 0,
    val startDate: Long = System.currentTimeMillis()
)