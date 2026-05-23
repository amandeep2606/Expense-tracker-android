package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val date: Long,
    val description: String,
    val categoryId: Int,
    val source: String, // "Manual" or "SMS"
    val sender: String? = null
)
