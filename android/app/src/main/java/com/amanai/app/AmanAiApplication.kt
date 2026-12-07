package com.amanai.app

import android.app.Application
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.work.*
import com.amanai.network.WeatherWorker
import java.util.concurrent.TimeUnit


class AmanAiApplication : Application() {

    companion object {
        lateinit var instance: AmanAiApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // Setup global crash handler for debugging
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            handleCrash(thread, throwable)
        }
        
        Log.i("AMAN-AI", "Application Started. Debugging enabled.")
        scheduleWeatherWork()
    }

    private fun scheduleWeatherWork() {
        val weatherRequest = PeriodicWorkRequestBuilder<WeatherWorker>(2, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "WeatherMonitoring",
            ExistingPeriodicWorkPolicy.KEEP,
            weatherRequest
        )
    }


    private fun handleCrash(thread: Thread, throwable: Throwable) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val crashLog = StringBuilder().apply {
            append("CRASH DETECTED AT: $timestamp\n")
            append("Thread: ${thread.name}\n")
            append("Message: ${throwable.message}\n")
            append("Stacktrace:\n")
            val sw = java.io.StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            append(sw.toString())
            append("\n" + "=".repeat(30) + "\n")
        }.toString()

        // 1. Log to Logcat
        Log.e("AMAN_CRASH", crashLog)

        // 2. Save to file in cache directory
        try {
            val file = File(cacheDir, "last_crash.txt")
            FileWriter(file, false).use { it.write(crashLog) }
            Log.i("AMAN-AI", "Crash log saved to: ${file.absolutePath}")
        } catch (e: Exception) {
            Log.e("AMAN-AI", "Failed to save crash log: ${e.message}")
        }

        // Let the system handle the crash after logging
        android.os.Process.killProcess(android.os.Process.myPid())
        System.exit(1)
    }
}
