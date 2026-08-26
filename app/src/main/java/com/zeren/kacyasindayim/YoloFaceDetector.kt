package com.zeren.kacyasindayim

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.Closeable
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

data class FaceDetectionResult(
    val croppedFace: Bitmap,
    val confidence: Float,
    val faceRectangle: RectF
)

class YoloFaceDetector(
    context: Context
) : Closeable {

    private val interpreter: Interpreter

    val inputShape: IntArray
    val outputShape: IntArray
    val inputDataType: String
    val outputDataType: String

    private val modelHeight: Int
    private val modelWidth: Int
    private val candidateCount: Int

    init {
        val modelBuffer = loadModelFile(
            context = context,
            modelName = MODEL_NAME
        )

        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }

        interpreter = Interpreter(modelBuffer, options)

        val inputTensor = interpreter.getInputTensor(0)
        val outputTensor = interpreter.getOutputTensor(0)

        inputShape = inputTensor.shape()
        outputShape = outputTensor.shape()

        inputDataType = inputTensor.dataType().toString()
        outputDataType = outputTensor.dataType().toString()

        require(
            inputShape.size == 4 &&
                    inputShape[0] == 1 &&
                    inputShape[1] == 3
        ) {
            "Beklenmeyen YOLO giriş şekli: ${inputShape.contentToString()}"
        }

        require(
            outputShape.size == 3 &&
                    outputShape[0] == 1 &&
                    outputShape[1] >= OUTPUT_FEATURE_COUNT
        ) {
            "Beklenmeyen YOLO çıkış şekli: ${outputShape.contentToString()}"
        }

        modelHeight = inputShape[2]
        modelWidth = inputShape[3]
        candidateCount = outputShape[2]

        Log.i(TAG, "YOLO modeli başarıyla yüklendi.")
        Log.i(TAG, "Giriş: ${inputShape.contentToString()}")
        Log.i(TAG, "Çıkış: ${outputShape.contentToString()}")
    }

    /**
     * Görseldeki en güvenilir yüzü bulur ve kenarlarda
     * yüzde 10 pay bırakarak kırpar.
     *
     * Yüz bulunamazsa null döndürür.
     */
    @Synchronized
    fun detectAndCropFace(
        bitmap: Bitmap
    ): FaceDetectionResult? {

        if (bitmap.width <= 0 || bitmap.height <= 0) {
            return null
        }

        val scale = min(
            modelWidth.toFloat() / bitmap.width,
            modelHeight.toFloat() / bitmap.height
        )

        val resizedWidth =
            (bitmap.width * scale).roundToInt()

        val resizedHeight =
            (bitmap.height * scale).roundToInt()

        val horizontalPadding =
            (modelWidth - resizedWidth) / 2f

        val verticalPadding =
            (modelHeight - resizedHeight) / 2f

        val modelBitmap = createLetterboxBitmap(
            source = bitmap,
            resizedWidth = resizedWidth,
            resizedHeight = resizedHeight,
            horizontalPadding = horizontalPadding,
            verticalPadding = verticalPadding
        )

        val inputBuffer = bitmapToInputBuffer(modelBitmap)

        val outputBuffer = ByteBuffer.allocateDirect(
            outputShape.reduce { total, dimension ->
                total * dimension
            } * FLOAT_BYTE_SIZE
        ).order(ByteOrder.nativeOrder())

        interpreter.run(inputBuffer, outputBuffer)

        modelBitmap.recycle()

        outputBuffer.rewind()

        val outputValues = FloatArray(
            outputShape.reduce { total, dimension ->
                total * dimension
            }
        )

        for (index in outputValues.indices) {
            outputValues[index] = outputBuffer.getFloat()
        }

        var bestCandidateIndex = -1
        var bestConfidence = 0f

        for (candidateIndex in 0 until candidateCount) {
            val confidence = outputValues[
                (CONFIDENCE_INDEX * candidateCount) +
                        candidateIndex
            ]

            if (
                confidence >= CONFIDENCE_THRESHOLD &&
                confidence > bestConfidence
            ) {
                bestConfidence = confidence
                bestCandidateIndex = candidateIndex
            }
        }

        if (bestCandidateIndex == -1) {
            Log.w(TAG, "Görselde yeterli güvene sahip yüz bulunamadı.")
            return null
        }

        var centerX = outputValues[
            bestCandidateIndex
        ]

        var centerY = outputValues[
            candidateCount + bestCandidateIndex
        ]

        var boxWidth = outputValues[
            (2 * candidateCount) + bestCandidateIndex
        ]

        var boxHeight = outputValues[
            (3 * candidateCount) + bestCandidateIndex
        ]

        val coordinatesAreNormalized =
            abs(centerX) <= 2f &&
                    abs(centerY) <= 2f &&
                    abs(boxWidth) <= 2f &&
                    abs(boxHeight) <= 2f

        if (coordinatesAreNormalized) {
            centerX *= modelWidth
            centerY *= modelHeight
            boxWidth *= modelWidth
            boxHeight *= modelHeight
        }

        var left =
            (centerX - boxWidth / 2f - horizontalPadding) /
                    scale

        var top =
            (centerY - boxHeight / 2f - verticalPadding) /
                    scale

        var right =
            (centerX + boxWidth / 2f - horizontalPadding) /
                    scale

        var bottom =
            (centerY + boxHeight / 2f - verticalPadding) /
                    scale

        left = left.coerceIn(
            0f,
            bitmap.width.toFloat()
        )

        top = top.coerceIn(
            0f,
            bitmap.height.toFloat()
        )

        right = right.coerceIn(
            0f,
            bitmap.width.toFloat()
        )

        bottom = bottom.coerceIn(
            0f,
            bitmap.height.toFloat()
        )

        if (right <= left || bottom <= top) {
            Log.w(TAG, "YOLO geçersiz bir yüz kutusu üretti.")
            return null
        }

        // Yüzün çevresinde yüzde 10 kenar payı bırakıyoruz.
        val horizontalMargin =
            (right - left) * FACE_MARGIN_RATIO

        val verticalMargin =
            (bottom - top) * FACE_MARGIN_RATIO

        val expandedLeft =
            (left - horizontalMargin).coerceAtLeast(0f)

        val expandedTop =
            (top - verticalMargin).coerceAtLeast(0f)

        val expandedRight =
            (right + horizontalMargin)
                .coerceAtMost(bitmap.width.toFloat())

        val expandedBottom =
            (bottom + verticalMargin)
                .coerceAtMost(bitmap.height.toFloat())

        val cropLeft = expandedLeft
            .roundToInt()
            .coerceIn(0, bitmap.width - 1)

        val cropTop = expandedTop
            .roundToInt()
            .coerceIn(0, bitmap.height - 1)

        val cropRight = expandedRight
            .roundToInt()
            .coerceIn(cropLeft + 1, bitmap.width)

        val cropBottom = expandedBottom
            .roundToInt()
            .coerceIn(cropTop + 1, bitmap.height)

        val croppedFace = Bitmap.createBitmap(
            bitmap,
            cropLeft,
            cropTop,
            cropRight - cropLeft,
            cropBottom - cropTop
        )

        val finalFaceRectangle = RectF(
            cropLeft.toFloat(),
            cropTop.toFloat(),
            cropRight.toFloat(),
            cropBottom.toFloat()
        )

        Log.i(
            TAG,
            "Yüz bulundu. Güven: $bestConfidence, " +
                    "kutu: $finalFaceRectangle"
        )

        return FaceDetectionResult(
            croppedFace = croppedFace,
            confidence = bestConfidence,
            faceRectangle = finalFaceRectangle
        )
    }

    fun getModelInformation(): String {
        return """
            YOLO modeli başarıyla yüklendi.
            Giriş: ${inputShape.contentToString()}
            Giriş türü: $inputDataType
            Çıkış: ${outputShape.contentToString()}
            Çıkış türü: $outputDataType
        """.trimIndent()
    }

    override fun close() {
        interpreter.close()
    }

    private fun createLetterboxBitmap(
        source: Bitmap,
        resizedWidth: Int,
        resizedHeight: Int,
        horizontalPadding: Float,
        verticalPadding: Float
    ): Bitmap {
        val resultBitmap = Bitmap.createBitmap(
            modelWidth,
            modelHeight,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(resultBitmap)

        canvas.drawColor(
            Color.rgb(114, 114, 114)
        )

        val destinationRectangle = RectF(
            horizontalPadding,
            verticalPadding,
            horizontalPadding + resizedWidth,
            verticalPadding + resizedHeight
        )

        val paint = Paint(
            Paint.ANTI_ALIAS_FLAG or
                    Paint.FILTER_BITMAP_FLAG
        )

        canvas.drawBitmap(
            source,
            null,
            destinationRectangle,
            paint
        )

        return resultBitmap
    }

    /**
     * Modelin giriş yapısı [1, 3, 640, 640] olduğu için
     * verileri RGB kanal sırasıyla NCHW biçiminde hazırlar.
     */
    private fun bitmapToInputBuffer(
        bitmap: Bitmap
    ): ByteBuffer {
        val inputBuffer = ByteBuffer.allocateDirect(
            modelWidth *
                    modelHeight *
                    RGB_CHANNEL_COUNT *
                    FLOAT_BYTE_SIZE
        ).order(ByteOrder.nativeOrder())

        val pixels = IntArray(
            modelWidth * modelHeight
        )

        bitmap.getPixels(
            pixels,
            0,
            modelWidth,
            0,
            0,
            modelWidth,
            modelHeight
        )

        // Kırmızı kanal
        for (pixel in pixels) {
            inputBuffer.putFloat(
                Color.red(pixel) / 255f
            )
        }

        // Yeşil kanal
        for (pixel in pixels) {
            inputBuffer.putFloat(
                Color.green(pixel) / 255f
            )
        }

        // Mavi kanal
        for (pixel in pixels) {
            inputBuffer.putFloat(
                Color.blue(pixel) / 255f
            )
        }

        inputBuffer.rewind()
        return inputBuffer
    }

    private fun loadModelFile(
        context: Context,
        modelName: String
    ): MappedByteBuffer {
        return context.assets
            .openFd(modelName)
            .use { assetFileDescriptor ->

                FileInputStream(
                    assetFileDescriptor.fileDescriptor
                ).use { inputStream ->

                    inputStream.channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        assetFileDescriptor.startOffset,
                        assetFileDescriptor.declaredLength
                    )
                }
            }
    }

    companion object {
        private const val TAG = "YOLO_FACE"

        private const val MODEL_NAME =
            "yolov8n-face-lindevs.tflite"

        private const val RGB_CHANNEL_COUNT = 3
        private const val FLOAT_BYTE_SIZE = 4

        // Çıktı: merkezX, merkezY, genişlik, yükseklik, güven
        private const val OUTPUT_FEATURE_COUNT = 5
        private const val CONFIDENCE_INDEX = 4

        private const val CONFIDENCE_THRESHOLD = 0.40f
        private const val FACE_MARGIN_RATIO = 0.10f
    }
}