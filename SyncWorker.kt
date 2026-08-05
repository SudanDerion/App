package com.example.parentalmonitor

import android.content.Context
import androidx.work.*
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class SyncWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("ParentalPrefs", Context.MODE_PRIVATE)
        val lastSync = prefs.getLong("LAST_SYNC", System.currentTimeMillis() - (24 * 60 * 60 * 1000))
        val now = System.currentTimeMillis()

        // 1. Fetch event timestamps from Android system memory
        val logger = UsageLogger(applicationContext)
        val events = logger.getEventsForRange(lastSync, now)

        if (events.isNotEmpty()) {
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val docRef = FirebaseFirestore.getInstance().collection("logs").document(dateKey)

            // 2. Append events into a single array on Firestore (saves daily quota)
            docRef.set(
                mapOf("lastUpdated" to now), 
                SetOptions.merge()
            )
            docRef.update("events", FieldValue.arrayUnion(*events.toTypedArray()))

            prefs.edit().putLong("LAST_SYNC", now).apply()
        }

        return Result.success()
    }

    companion object {
        fun scheduleDailySync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<SyncWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "DailyParentalSync",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}
