package com.example.bigbank.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deposits")
data class Deposit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val amount: Long,          // сумма вклада в копейках
    val interestRate: Double,
    val termMonths: Int,
    val startDate: Long = System.currentTimeMillis()
)