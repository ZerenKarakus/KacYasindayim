package com.zeren.kacyasindayim

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import java.io.Closeable
import kotlin.math.roundToInt

data class AgePredictionResult(
    val predictedAge: Float,
    val roundedAge: Int,
    val croppedFace: Bitmap,
    val yoloConfidence: Float,
    val faceRectangle: RectF
)

class AgePredictionPipeline(
    context: Context
) : Closeable {

    private val yoloFaceDetector =
        YoloFaceDetector(context.applicationContext)

    private val xceptionAgePredictor =
        XceptionAgePredictor(context.applicationContext)

    /**
     * İşlem sırası:
     * 1. YOLO ile yüzü tespit eder.
     * 2. Yüzü fotoğraftan kırpar.
     * 3. Kırpılmış yüzü Xception modeline verir.
     * 4. Yaş tahminini döndürür.
     *
     * Yüz bulunamazsa null döndürür.
     */
    @Synchronized
    fun predict(bitmap: Bitmap): AgePredictionResult? {
        val faceDetectionResult =
            yoloFaceDetector.detectAndCropFace(bitmap)
                ?: return null

        val predictedAge =
            xceptionAgePredictor.predictAge(
                faceDetectionResult.croppedFace
            )

        if (!predictedAge.isFinite()) {
            faceDetectionResult.croppedFace.recycle()
            return null
        }

        return AgePredictionResult(
            predictedAge = predictedAge,
            roundedAge = predictedAge.roundToInt(),
            croppedFace = faceDetectionResult.croppedFace,
            yoloConfidence = faceDetectionResult.confidence,
            faceRectangle = faceDetectionResult.faceRectangle
        )
    }

    override fun close() {
        yoloFaceDetector.close()
        xceptionAgePredictor.close()
    }
}