package com.zeren.kacyasindayim.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.zeren.kacyasindayim.data.local.dao.PredictionDao
import com.zeren.kacyasindayim.data.local.dao.UserDao
import com.zeren.kacyasindayim.data.local.entity.PredictionEntity
import com.zeren.kacyasindayim.data.storage.PredictionImageStorage
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class PredictionRepository(
    context: Context,
    private val userDao: UserDao,
    private val predictionDao: PredictionDao
) {
    private val imageStorage =
        PredictionImageStorage(context.applicationContext)

    suspend fun savePrediction(
        userEmail: String,
        photo: Bitmap,
        sleepHours: Float,
        smokingStatus: String,
        skinCareStatus: String,
        stressLevel: String,
        predictedAge: Int
    ): Long {
        val normalizedEmail = normalizeEmail(userEmail)

        val user = userDao.findUserByEmail(normalizedEmail)
            ?: throw IllegalStateException("Aktif kullanıcı bulunamadı.")

        val photoPath = imageStorage.saveImage(photo)

        return try {
            predictionDao.insertPrediction(
                PredictionEntity(
                    userId = user.id,
                    photoPath = photoPath,
                    sleepHours = sleepHours,
                    smokingStatus = smokingStatus,
                    skinCareStatus = skinCareStatus,
                    stressLevel = stressLevel,
                    predictedAge = predictedAge
                )
            )
        } catch (exception: Exception) {
            imageStorage.deleteImage(photoPath)
            throw exception
        }
    }

    fun observeLatestFivePredictions(
        userEmail: String
    ): Flow<List<PredictionEntity>> {
        return predictionDao.observeLatestFivePredictions(
            email = normalizeEmail(userEmail)
        )
    }

    suspend fun loadPredictionImage(
        photoPath: String
    ): Bitmap? {
        return imageStorage.loadImage(photoPath)
    }

    suspend fun deletePrediction(
        prediction: PredictionEntity
    ) {
        predictionDao.deletePrediction(prediction)
        imageStorage.deleteImage(prediction.photoPath)
    }

    suspend fun deleteUserAccount(
        userEmail: String
    ): Boolean {
        val normalizedEmail = normalizeEmail(userEmail)

        val user = userDao.findUserByEmail(normalizedEmail)
            ?: return false

        val photoPaths = predictionDao.getPhotoPathsForUser(
            userId = user.id
        )

        /*
         * UserEntity silindiğinde PredictionEntity içindeki foreign key
         * CASCADE ayarı kullanıcının bütün tahmin satırlarını da siler.
         */
        userDao.deleteUser(user)

        for (photoPath in photoPaths) {
            imageStorage.deleteImage(photoPath)
        }

        return true
    }

    private fun normalizeEmail(email: String): String {
        return email.trim().lowercase(Locale.ROOT)
    }
}