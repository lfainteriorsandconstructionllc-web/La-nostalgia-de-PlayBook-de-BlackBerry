package com.lfa.bbplaybook.clock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZoneId
import java.util.Locale

enum class ClockFaceStyle(val label: String) {
    ANALOG("Analog"),
    DIGITAL_FLIP("Digital Flip")
}

enum class ClockTab(val label: String) {
    ALARMS("Alarms"),
    WORLD("World"),
    STOPWATCH("Stopwatch"),
    TIMER("Timer")
}

data class PlayBookAlarm(
    val id: Int,
    val hour24: Int,
    val minute: Int,
    val label: String,
    val enabled: Boolean,
    val repeatDays: Set<Int> // 0 = Sun, 1 = Mon, ..., 6 = Sat
) {
    val displayHour12: Int
        get() {
            val h = hour24 % 12
            return if (h == 0) 12 else h
        }

    val amPm: String
        get() = if (hour24 < 12) "AM" else "PM"

    val formattedTime: String
        get() = String.format(Locale.US, "%02d:%02d", displayHour12, minute)

    val repeatSummary: String
        get() = when {
            repeatDays.isEmpty() -> "One time"
            repeatDays.size == 7 -> "Every day"
            repeatDays == setOf(1, 2, 3, 4, 5) -> "Mon – Fri"
            repeatDays == setOf(0, 6) -> "Weekends"
            else -> {
                val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                repeatDays.sorted().joinToString(", ") { names[it] }
            }
        }
}

data class WorldCity(
    val id: String,
    val name: String,
    val region: String,
    val zoneId: ZoneId,
    val isHq: Boolean = false
)

data class StopwatchLap(
    val number: Int,
    val splitMs: Long,
    val totalMs: Long
)

object ClockDefaults {
    val dayShortLabels = listOf("S", "M", "T", "W", "T", "F", "S")

    val initialAlarms = listOf(
        PlayBookAlarm(
            id = 1,
            hour24 = 6,
            minute = 30,
            label = "Executive Briefing",
            enabled = true,
            repeatDays = setOf(1, 2, 3, 4, 5)
        ),
        PlayBookAlarm(
            id = 2,
            hour24 = 7,
            minute = 15,
            label = "Morning Commute",
            enabled = true,
            repeatDays = setOf(1, 2, 3, 4, 5)
        ),
        PlayBookAlarm(
            id = 3,
            hour24 = 9,
            minute = 0,
            label = "Weekend Desk Alarm",
            enabled = false,
            repeatDays = setOf(0, 6)
        ),
        PlayBookAlarm(
            id = 4,
            hour24 = 14,
            minute = 30,
            label = "Waterloo Sync Call",
            enabled = false,
            repeatDays = setOf(3)
        )
    )

    val worldCities = listOf(
        WorldCity(
            id = "ny",
            name = "New York",
            region = "United States",
            zoneId = ZoneId.of("America/New_York")
        ),
        WorldCity(
            id = "lon",
            name = "London",
            region = "United Kingdom",
            zoneId = ZoneId.of("Europe/London")
        ),
        WorldCity(
            id = "wat",
            name = "Waterloo",
            region = "Ontario, Canada",
            zoneId = ZoneId.of("America/Toronto"),
            isHq = true
        ),
        WorldCity(
            id = "tok",
            name = "Tokyo",
            region = "Japan",
            zoneId = ZoneId.of("Asia/Tokyo")
        ),
        WorldCity(
            id = "mad",
            name = "Madrid",
            region = "Spain",
            zoneId = ZoneId.of("Europe/Madrid")
        )
    )

    fun formatStopwatch(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSeconds = clamped / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val centis = (clamped % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
    }

    fun formatTimer(ms: Long): String {
        val clamped = ((ms + 999L) / 1000L).coerceAtLeast(0L)
        val hours = clamped / 3600L
        val minutes = (clamped % 3600L) / 60L
        val seconds = clamped % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}

/**
 * SharedPreferences + org.json persistence for PlayBook Clock alarms and clock face preference.
 */
internal object PlayBookClockStore {
    private const val PREFS_NAME = "pb_clock_prefs"
    private const val KEY_ALARMS_JSON = "clock_alarms_json"
    private const val KEY_FACE_STYLE = "clock_face_style"

    fun loadAlarms(context: Context): List<PlayBookAlarm> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_ALARMS_JSON)) {
            return@runCatching ClockDefaults.initialAlarms
        }
        val raw = prefs.getString(KEY_ALARMS_JSON, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val result = ArrayList<PlayBookAlarm>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val daysArr = obj.optJSONArray("repeatDays")
            val days = mutableSetOf<Int>()
            if (daysArr != null) {
                for (d in 0 until daysArr.length()) {
                    val v = daysArr.optInt(d, -1)
                    if (v in 0..6) days.add(v)
                }
            }
            result.add(
                PlayBookAlarm(
                    id = obj.optInt("id", i + 1),
                    hour24 = obj.optInt("hour24", 7).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    label = obj.optString("label", "Alarm"),
                    enabled = obj.optBoolean("enabled", false),
                    repeatDays = days
                )
            )
        }
        result
    }.getOrDefault(ClockDefaults.initialAlarms)

    fun saveAlarms(context: Context, alarms: List<PlayBookAlarm>) {
        runCatching {
            val arr = JSONArray()
            alarms.forEach { alarm ->
                val daysArr = JSONArray()
                alarm.repeatDays.sorted().forEach { daysArr.put(it) }
                arr.put(
                    JSONObject().apply {
                        put("id", alarm.id)
                        put("hour24", alarm.hour24)
                        put("minute", alarm.minute)
                        put("label", alarm.label)
                        put("enabled", alarm.enabled)
                        put("repeatDays", daysArr)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ALARMS_JSON, arr.toString())
                .apply()
        }
    }

    fun loadFaceStyle(context: Context): ClockFaceStyle = runCatching {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FACE_STYLE, ClockFaceStyle.ANALOG.name)
        ClockFaceStyle.valueOf(raw ?: ClockFaceStyle.ANALOG.name)
    }.getOrDefault(ClockFaceStyle.ANALOG)

    fun saveFaceStyle(context: Context, style: ClockFaceStyle) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_FACE_STYLE, style.name)
                .apply()
        }
    }
}
