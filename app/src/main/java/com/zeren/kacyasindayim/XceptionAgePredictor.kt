package com.zeren.kacyasindayim

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

class XceptionAgePredictor(context: Context) : AutoCloseable {

    companion object {
        private const val MODEL_NAME =
            "xception_299_yas_tahmini_float32.tflite"

        private const val INPUT_SIZE = 299
        private const val PIXEL_SIZE = 3
        private const val FLOAT_SIZE = 4
    }

    private val interpreter: Interpreter

    init {
        val options = Interpreter.Options().apply {
            setNumThreads(4)
        }

        interpreter = Interpreter(
            loadModelFile(context, MODEL_NAME),
            options
        )
    }

    /**
     * YOLO tarafından kırpılan yüz Bitmap'ini alır
     * ve ham yaş tahminini döndürür.
     */
    fun predictAge(faceBitmap: Bitmap): Float {
        val inputBuffer = bitmapToInputBuffer(faceBitmap)

        // Xception modelinin çıkışı: [1, 1]
        val output = Array(1) { FloatArray(1) }

        interpreter.run(inputBuffer, output)

        return output[0][0]
    }

    private fun bitmapToInputBuffer(bitmap: Bitmap): ByteBuffer {
        val resizedBitmap = Bitmap.createScaledBitmap(
            bitmap,
            INPUT_SIZE,
            INPUT_SIZE,
            true
        )

        val inputBuffer = ByteBuffer.allocateDirect(
            1 * INPUT_SIZE * INPUT_SIZE * PIXEL_SIZE * FLOAT_SIZE
        ).apply {
            order(ByteOrder.nativeOrder())
        }

        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)

        resizedBitmap.getPixels(
            pixels,
            0,
            INPUT_SIZE,
            0,
            0,
            INPUT_SIZE,
            INPUT_SIZE
        )

        for (pixel in pixels) {
            val red = (pixel shr 16) and 0xFF
            val green = (pixel shr 8) and 0xFF
            val blue = pixel and 0xFF

            // Xception preprocess_input:
            // 0–255 piksel değerlerini -1 ile 1 arasına getirir.
            inputBuffer.putFloat((red / 127.5f) - 1.0f)
            inputBuffer.putFloat((green / 127.5f) - 1.0f)
            inputBuffer.putFloat((blue / 127.5f) - 1.0f)
        }

        inputBuffer.rewind()
        return inputBuffer
    }

    private fun loadModelFile(
        context: Context,
        modelName: String
    ): ByteBuffer {
        val assetFileDescriptor =
            context.assets.openFd(modelName)

        FileInputStream(assetFileDescriptor.fileDescriptor).use { inputStream ->
            val fileChannel = inputStream.channel

            return fileChannel.map(
                FileChannel.MapMode.READ_ONLY,
                assetFileDescriptor.startOffset,
                assetFileDescriptor.declaredLength
            )
        }
    }

    override fun close() {
        interpreter.close()
    }
}