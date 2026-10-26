package com.amanai.ai

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

class TFLiteClassifier(private val context: Context, private val modelName: String) {
    private var interpreter: Interpreter? = null

    private fun loadModelFile(): java.nio.ByteBuffer {
        val assetManager = context.assets
        val fileDescriptor = assetManager.openFd(modelName)
        val inputStream = java.io.FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(java.nio.channels.FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }

    init {
        try {
            val model = loadModelFile()
            val options = Interpreter.Options()
            interpreter = Interpreter(model, options)
            android.util.Log.i("AMAN-AI", "Successfully loaded TFLite model: $modelName")
        } catch (e: Exception) {
            android.util.Log.e("AMAN-AI", "Error loading TFLite model $modelName: ${e.message}")
            e.printStackTrace()
        }
    }

    fun classify(input: Any, output: Any) {
        interpreter?.run(input, output)
    }

    fun close() {
        interpreter?.close()
    }
}
