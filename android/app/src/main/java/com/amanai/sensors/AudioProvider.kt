package com.amanai.sensors

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AudioProvider {
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private val sampleRate = 22050
    private val encoding = AudioFormat.ENCODING_PCM_16BIT
    
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        encoding
    ).let { size ->
        if (size <= 0) 1024 * 2 else size
    }

    // High-performance circular buffer
    private val maxSamples = sampleRate * 5 // 5 seconds to be safe
    private val circularBuffer = FloatArray(maxSamples)
    private var writeIndex = 0
    private var totalSamplesRead = 0L

    // For visual feedback (only latest level)
    private val _currentLevel = MutableStateFlow(0f)
    val currentLevel = _currentLevel.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        if (isRecording) return true
        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                encoding,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e("AMAN-AI", "AudioRecord initialization failed")
                return false
            }

            audioRecord?.startRecording()
            isRecording = true
            writeIndex = 0
            totalSamplesRead = 0L
            return true
        } catch (e: Exception) {
            Log.e("AMAN-AI", "Error starting audio recording: ${e.message}")
            return false
        }
    }

    suspend fun collectData() = withContext(Dispatchers.IO) {
        val audioData = ShortArray(bufferSize)
        while (isRecording) {
            val read = audioRecord?.read(audioData, 0, bufferSize) ?: 0
            if (read > 0) {
                var sumSq = 0f
                synchronized(this@AudioProvider) {
                    for (i in 0 until read) {
                        val sample = audioData[i].toFloat() / 32768f
                        circularBuffer[writeIndex] = sample
                        sumSq += sample * sample
                        writeIndex = (writeIndex + 1) % maxSamples
                        totalSamplesRead++
                    }
                }
                // Update visual level (RMS)
                _currentLevel.value = kotlin.math.sqrt(sumSq / read)
            }
            // No delay here, let audioRecord.read block as needed
        }
    }

    /**
     * Gets the latest [size] samples from the circular buffer.
     * Returns a new FloatArray containing the window in correct chronological order.
     */
    fun getLatestWindow(size: Int): FloatArray {
        val samplesAvailable = totalSamplesRead
        val actualSize = if (samplesAvailable > size) size else samplesAvailable.toInt()
        val result = FloatArray(size) // Pad with zeros at the beginning if not enough data
        
        if (actualSize == 0) return result

        synchronized(this) {
            var readIndex = (writeIndex - actualSize + maxSamples) % maxSamples
            for (i in (size - actualSize) until size) {
                result[i] = circularBuffer[readIndex]
                readIndex = (readIndex + 1) % maxSamples
            }
        }
        return result
    }

    fun stopRecording() {
        isRecording = false
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            Log.e("AMAN-AI", "Error stopping audio: ${e.message}")
        }
        audioRecord = null
    }
}
