package com.amanai.ai

import kotlin.math.*

class AudioProcessor(private val nMels: Int = 128, private val nFft: Int = 2048, private val sampleRate: Int = 22050) {

    private val melFilters: Array<FloatArray> = createMelFilterBank()
    private val hopSize = 512
    private val frameCount = 128

    // Reusable buffers to minimize allocations
    private val fftReal = FloatArray(nFft)
    private val fftImag = FloatArray(nFft)
    private val melValues = Array(frameCount) { FloatArray(nMels) }

    fun calculateMelSpectrogram(samples: FloatArray): Array<FloatArray> {
        var maxMelValue = 1e-10f
        
        for (i in 0 until frameCount) {
            val start = i * hopSize
            if (start + nFft > samples.size) break
            
            // Copy samples to real part, reset imaginary
            for (j in 0 until nFft) {
                fftReal[j] = samples[start + j]
                fftImag[j] = 0f
            }
            
            // In-place FFT
            computeFFT(fftReal, fftImag)
            
            for (m in 0 until nMels) {
                var melValue = 0f
                val filter = melFilters[m]
                for (j in filter.indices) {
                    val power = fftReal[j] * fftReal[j] + fftImag[j] * fftImag[j]
                    melValue += power * filter[j]
                }
                melValues[i][m] = melValue
                if (melValue > maxMelValue) maxMelValue = melValue
            }
        }
        
        val spectrogram = Array(frameCount) { FloatArray(nMels) }
        for (i in 0 until frameCount) {
            for (m in 0 until nMels) {
                val value = melValues[i][m]
                spectrogram[i][m] = 10 * log10(max(1e-10f, value) / maxMelValue)
            }
        }
        return spectrogram
    }

    /**
     * Optimized in-place FFT using primitive arrays to avoid object allocation.
     */
    private fun computeFFT(real: FloatArray, imag: FloatArray) {
        val n = real.size
        
        // Bit-reversal permutation
        var j = 0
        for (i in 0 until n) {
            if (i < j) {
                val tempReal = real[i]
                real[i] = real[j]
                real[j] = tempReal
                val tempImag = imag[i]
                imag[i] = imag[j]
                imag[j] = tempImag
            }
            var m = n shr 1
            while (m >= 1 && j >= m) {
                j -= m
                m = m shr 1
            }
            j += m
        }
        
        // Cooley-Tukey decimation-in-time
        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wlenReal = cos(angle).toFloat()
            val wlenImag = sin(angle).toFloat()
            for (i in 0 until n step len) {
                var wReal = 1f
                var wImag = 0f
                for (k in 0 until len / 2) {
                    val uReal = real[i + k]
                    val uImag = imag[i + k]
                    val vReal = wReal * real[i + k + len / 2] - wImag * imag[i + k + len / 2]
                    val vImag = wReal * imag[i + k + len / 2] + wImag * real[i + k + len / 2]
                    
                    real[i + k] = uReal + vReal
                    imag[i + k] = uImag + vImag
                    real[i + k + len / 2] = uReal - vReal
                    imag[i + k + len / 2] = uImag - vImag
                    
                    val nextWReal = wReal * wlenReal - wImag * wlenImag
                    wImag = wReal * wlenImag + wImag * wlenReal
                    wReal = nextWReal
                }
            }
            len = len shl 1
        }
    }

    private fun createMelFilterBank(): Array<FloatArray> {
        val filters = Array(nMels) { FloatArray(nFft / 2 + 1) }
        val minMel = 0f
        val maxMel = 2595f * log10(1f + (sampleRate / 2f) / 700f)
        val melPoints = FloatArray(nMels + 2) { i -> minMel + i * (maxMel - minMel) / (nMels + 1) }
        val freqPoints = melPoints.map { 700f * (10f.pow(it / 2595f) - 1f) }
        val binPoints = freqPoints.map { floor((nFft + 1) * it / sampleRate).toInt() }

        for (m in 1..nMels) {
            for (k in binPoints[m - 1] until binPoints[m]) {
                if (k < filters[m-1].size) {
                    filters[m - 1][k] = (k - binPoints[m - 1]).toFloat() / (binPoints[m] - binPoints[m - 1])
                }
            }
            for (k in binPoints[m] until binPoints[m + 1]) {
                if (k < filters[m-1].size) {
                    filters[m - 1][k] = (binPoints[m + 1] - k).toFloat() / (binPoints[m + 1] - binPoints[m])
                }
            }
        }
        return filters
    }
}

