package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_words")
data class CustomWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ru: String,
    val dr: String,
    val createdAt: Long = System.currentTimeMillis(),
)
