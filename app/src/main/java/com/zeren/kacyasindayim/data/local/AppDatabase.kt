package com.zeren.kacyasindayim.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.zeren.kacyasindayim.data.local.dao.PredictionDao
import com.zeren.kacyasindayim.data.local.dao.UserDao
import com.zeren.kacyasindayim.data.local.entity.PredictionEntity
import com.zeren.kacyasindayim.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        PredictionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    abstract fun predictionDao(): PredictionDao

    companion object {

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).build().also { database ->
                    instance = database
                }
            }
        }

        private const val DATABASE_NAME =
            "kac_yasindayim_database"
    }
}