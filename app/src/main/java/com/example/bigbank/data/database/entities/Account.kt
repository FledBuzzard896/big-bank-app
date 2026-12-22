package com.example.bigbank.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.bigbank.utils.AccountNumberGenerator

@Entity(
    tableName = "accounts",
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
data class Account(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val type: String,          // CARD, SAVINGS
    val balance: Long,         // в копейках
    val currency: String = "RUB",
    val isDefault: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val accountNumber: String = AccountNumberGenerator.generate()
)