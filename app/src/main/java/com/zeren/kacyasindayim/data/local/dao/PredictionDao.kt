package com.zeren.kacyasindayim.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.zeren.kacyasindayim.data.local.entity.PredictionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PredictionDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPrediction(
        prediction: PredictionEntity
    ): Long

    @Query(
        """
        SELECT predictions.* FROM predictions
        INNER JOIN users
            ON users.id = predictions.userId
        WHERE users.email = :email
        ORDER BY predictions.createdAt DESC,
                 predictions.id DESC
        LIMIT 5
        """
    )
    fun observeLatestFivePredictions(
        email: String
    ): Flow<List<PredictionEntity>>

    @Query(
        """
        SELECT photoPath FROM predictions
        WHERE userId = :userId
        """
    )
    suspend fun getPhotoPathsForUser(
        userId: Long
    ): List<String>

    @Delete
    suspend fun deletePrediction(
        prediction: PredictionEntity
    )
}