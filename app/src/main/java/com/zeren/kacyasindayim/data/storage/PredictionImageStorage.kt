package com.zeren.kacyasindayim.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

class PredictionImageStorage(
    context: Context
) {
    private val imageDirectory = File(
        context.applicationContext.filesDir,
        IMAGE_DIRECTORY_NAME
    )

    suspend fun saveImage(bitmap: Bitmap): String {
        return withContext(Dispatchers.IO) {
            ensureImageDirectoryExists()

            val imageFile = File(
                imageDirectory,
                "prediction_${UUID.randomUUID()}.jpg"
            )

            try {
                FileOutputStream(imageFile).use { outputStream ->
                    val savedSuccessfully = bitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        IMAGE_QUALITY,
                        outputStream
                    )

                    if (!savedSuccessfully) {
                        throw IOException(
                            "Tahmin fotoğrafı kaydedilemedi."
                        )
                    }
                }

                imageFile.absolutePath
            } catch (exception: Exception) {
                imageFile.delete()
                throw exception
            }
        }
    }

    suspend fun loadImage(photoPath: String): Bitmap? {
        return withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(photoPath)
        }
    }

    suspend fun deleteImage(photoPath: String) {
        withContext(Dispatchers.IO) {
            val imageFile = File(photoPath)

            if (imageFile.exists()) {
                imageFile.delete()
            }
        }
    }

    private fun ensureImageDirectoryExists() {
        if (
            !imageDirectory.exists() &&
            !imageDirectory.mkdirs()
        ) {
            throw IOException(
                "Tahmin fotoğrafları için klasör oluşturulamadı."
            )
        }
    }

    private companion object {
        const val IMAGE_DIRECTORY_NAME = "prediction_images"
        const val IMAGE_QUALITY = 90
    }
}