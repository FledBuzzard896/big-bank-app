package com.example.bigbank.data.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val email: String,
    val passwordHash: String,
    val name: String,
    @ColumnInfo(defaultValue = "")
    val phone: String = "",
    val createdAt: Long = System.currentTimeMillis()
)