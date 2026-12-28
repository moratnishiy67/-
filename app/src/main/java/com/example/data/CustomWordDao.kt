package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomWordDao {
    @Query("SELECT * FROM custom_words ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<CustomWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(word: CustomWordEntity)

    @Query("DELETE FROM custom_words WHERE id = :id")
    suspend fun deleteById(id: Long)
}
