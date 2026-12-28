package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CustomWordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DrunskyDatabase : RoomDatabase() {
    abstract fun customWordDao(): CustomWordDao

    companion object {
        @Volatile
        private var instance: DrunskyDatabase? = null

        fun getInstance(context: Context): DrunskyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DrunskyDatabase::class.java,
                    "drunsky_translator.db",
                ).build().also { instance = it }
            }
        }
    }
}
