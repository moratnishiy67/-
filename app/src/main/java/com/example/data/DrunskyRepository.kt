package com.example.data

import kotlinx.coroutines.flow.Flow

class DrunskyRepository(private val customWordDao: CustomWordDao) {
    val customWords: Flow<List<CustomWordEntity>> = customWordDao.observeAll()

    suspend fun addWord(ru: String, dr: String) {
        customWordDao.insert(
            CustomWordEntity(
                ru = ru.trim(),
                dr = dr.trim(),
            )
        )
    }

    suspend fun deleteWord(id: Long) {
        customWordDao.deleteById(id)
    }
}
