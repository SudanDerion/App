package com.example.parentalmonitor

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import java.text.SimpleDateFormat
import java.util.*

data class UsageEventLog(
    val packageName: String = "",
    val eventType: String = "", // "APP_OPENED" or "APP_CLOSED"
    val timestamp: Long = 0L,
    val timeFormatted: String = ""
)

class UsageLogger(private val context: Context) {

    fun getEventsForRange(startTimeMs: Long, endTimeMs: Long): List<Map<String, Any>> {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val usageEvents = usm.queryEvents(startTimeMs, endTimeMs)
        val event = UsageEvents.Event()
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        
        val logs = mutableListOf<Map<String, Any>>()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            
            val type = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> "APP_OPENED"
                UsageEvents.Event.ACTIVITY_PAUSED -> "APP_CLOSED"
                else -> null
            }

            if (type != null && !event.packageName.isNullOrEmpty()) {
                logs.add(
                    mapOf(
                        "packageName" to event.packageName,
                        "eventType" to type,
                        "timestamp" to event.timeStamp,
                        "timeFormatted" to sdf.format(Date(event.timeStamp))
                    )
                )
            }
        }
        return logs
    }
}
