package com.lfa.bbplaybook.calendar

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.lfa.bbplaybook.designsystem.PlayBookColors
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class CalendarViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    DAY("Day")
}

enum class CalendarCategory(
    val label: String,
    val accentColor: Color,
    val accountLabel: String
) {
    WORK("Work", PlayBookColors.PlayBookRoyalBlue, "exchange@qnx-corp.net"),
    PERSONAL("Personal", Color(0xFF1F8E50), "personal@bbid.net"),
    PROJECTS("Projects", PlayBookColors.PlayBookOrange, "tablet-os@rim-labs.io")
}

data class CalendarEvent(
    val id: String,
    val title: String,
    val date: LocalDate,
    val startHour: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val location: String,
    val category: CalendarCategory,
    val notes: String,
    val attendees: List<String> = emptyList()
) {
    val startTime: LocalTime
        get() = LocalTime.of(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))

    val endTime: LocalTime
        get() = startTime.plusMinutes(durationMinutes.toLong())

    fun formattedTimeRange(): String {
        val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        return "${startTime.format(fmt)} – ${endTime.format(fmt)}"
    }

    fun formattedStart(): String {
        val fmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        return startTime.format(fmt)
    }
}

object CalendarSeedData {
    fun createInitialEvents(anchorDate: LocalDate = LocalDate.now()): List<CalendarEvent> {
        val weekStart = anchorDate.minusDays((anchorDate.dayOfWeek.value % 7).toLong())
        return listOf(
            CalendarEvent(
                id = "evt-1",
                title = "QNX Kernel Architecture Sync",
                date = anchorDate,
                startHour = 9,
                startMinute = 0,
                durationMinutes = 90,
                location = "Waterloo Conf Room B",
                category = CalendarCategory.WORK,
                notes = "Review microkernel IPC latency benchmarks and GPU compositor frame pacing for Tablet OS 2.1.",
                attendees = listOf("Elena Vance", "Marcus Chen", "David Brooks")
            ),
            CalendarEvent(
                id = "evt-2",
                title = "PlayBook UX Design Review",
                date = anchorDate,
                startHour = 11,
                startMinute = 30,
                durationMinutes = 60,
                location = "Studio 4 • Landscape Lab",
                category = CalendarCategory.PROJECTS,
                notes = "Audit metallic bevel shaders, split-pane ratios, and bezel swipe gesture latency.",
                attendees = listOf("Sofia Patel", "Liam O'Connor")
            ),
            CalendarEvent(
                id = "evt-3",
                title = "Executive Briefing: Enterprise Bridge",
                date = anchorDate,
                startHour = 14,
                startMinute = 30,
                durationMinutes = 60,
                location = "Boardroom 204",
                category = CalendarCategory.WORK,
                notes = "Bluetooth Bridge encryption demo with Z30 handset and BES10 security policy walkthrough.",
                attendees = listOf("VP Engineering", "Security Team")
            ),
            CalendarEvent(
                id = "evt-4",
                title = "Evening Squash Match",
                date = anchorDate,
                startHour = 17,
                startMinute = 0,
                durationMinutes = 60,
                location = "Athletic Club Court 3",
                category = CalendarCategory.PERSONAL,
                notes = "Bring spare racquet grips and towel.",
                attendees = listOf("Alex Rivera")
            ),
            CalendarEvent(
                id = "evt-5",
                title = "Sprint 14 Release Readiness",
                date = anchorDate.plusDays(1),
                startHour = 10,
                startMinute = 0,
                durationMinutes = 60,
                location = "Engineering War Room",
                category = CalendarCategory.PROJECTS,
                notes = "Sign off on Calendar, File Browser, and Hub memory profiling targets.",
                attendees = listOf("QA Lead", "Build Ops")
            ),
            CalendarEvent(
                id = "evt-6",
                title = "Client Deployment Call — EMEA",
                date = anchorDate.plusDays(1),
                startHour = 13,
                startMinute = 0,
                durationMinutes = 90,
                location = "BBM Video Bridge #882",
                category = CalendarCategory.WORK,
                notes = "Fleet provisioning schedule for 1,200 PlayBook enterprise tablets.",
                attendees = listOf("Hannah Meyer", "Enterprise Ops")
            ),
            CalendarEvent(
                id = "evt-7",
                title = "Hardware Display Calibration",
                date = anchorDate.plusDays(2),
                startHour = 9,
                startMinute = 30,
                durationMinutes = 90,
                location = "Optics Lab 1",
                category = CalendarCategory.PROJECTS,
                notes = "Measure 1024x600 IPS panel contrast ratio under low-light bedside mode.",
                attendees = listOf("Hardware Team")
            ),
            CalendarEvent(
                id = "evt-8",
                title = "Dinner with Family",
                date = anchorDate.plusDays(2),
                startHour = 16,
                startMinute = 30,
                durationMinutes = 90,
                location = "Bistro Harbor",
                category = CalendarCategory.PERSONAL,
                notes = "Reservation confirmed under LFA for 4 guests.",
                attendees = listOf("Family")
            ),
            CalendarEvent(
                id = "evt-9",
                title = "Quarterly Security Audit",
                date = anchorDate.minusDays(1),
                startHour = 10,
                startMinute = 30,
                durationMinutes = 90,
                location = "SecOps Room 12",
                category = CalendarCategory.WORK,
                notes = "Verify AES-256 container sandboxing and TLS certificate pinning.",
                attendees = listOf("InfoSec")
            ),
            CalendarEvent(
                id = "evt-10",
                title = "Dentist Checkup",
                date = anchorDate.minusDays(2),
                startHour = 15,
                startMinute = 0,
                durationMinutes = 60,
                location = "Downtown Medical Plaza",
                category = CalendarCategory.PERSONAL,
                notes = "Routine semi-annual cleaning.",
                attendees = emptyList()
            ),
            CalendarEvent(
                id = "evt-11",
                title = "OpenGL ES Compositor Workshop",
                date = weekStart.plusDays(4),
                startHour = 11,
                startMinute = 0,
                durationMinutes = 120,
                location = "Tech Auditorium",
                category = CalendarCategory.PROJECTS,
                notes = "Multi-tasking Active Frames thumbnail rendering at 60 FPS.",
                attendees = listOf("Graphics Core")
            ),
            CalendarEvent(
                id = "evt-12",
                title = "Product Roadmap Sync",
                date = anchorDate.plusDays(5),
                startHour = 9,
                startMinute = 0,
                durationMinutes = 60,
                location = "Executive Suite A",
                category = CalendarCategory.WORK,
                notes = "H2 milestone review and partner SDK timelines.",
                attendees = listOf("Product Leadership")
            ),
            CalendarEvent(
                id = "evt-13",
                title = "Weekend Photography Walk",
                date = anchorDate.plusDays(6),
                startHour = 10,
                startMinute = 0,
                durationMinutes = 120,
                location = "Waterfront Pier",
                category = CalendarCategory.PERSONAL,
                notes = "Test HDR capture samples and transfer directly to PlayBook Gallery.",
                attendees = emptyList()
            )
        )
    }
}

/**
 * SharedPreferences + org.json persistence for PlayBook Calendar events.
 */
internal object PlayBookCalendarStore {
    private const val PREFS_NAME = "pb_calendar_prefs"
    private const val KEY_EVENTS_JSON = "calendar_events_json"

    fun loadEvents(context: Context, anchorDate: LocalDate = LocalDate.now()): List<CalendarEvent> = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_EVENTS_JSON)) {
            return@runCatching CalendarSeedData.createInitialEvents(anchorDate)
        }
        val raw = prefs.getString(KEY_EVENTS_JSON, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val result = ArrayList<CalendarEvent>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val parsedDate = runCatching {
                LocalDate.parse(obj.optString("date", anchorDate.toString()))
            }.getOrDefault(anchorDate)
            val cat = runCatching {
                CalendarCategory.valueOf(obj.optString("category", CalendarCategory.WORK.name))
            }.getOrDefault(CalendarCategory.WORK)
            val attArr = obj.optJSONArray("attendees")
            val attendees = mutableListOf<String>()
            if (attArr != null) {
                for (a in 0 until attArr.length()) {
                    val s = attArr.optString(a, "")
                    if (s.isNotBlank()) attendees.add(s)
                }
            }
            result.add(
                CalendarEvent(
                    id = obj.optString("id", "evt-$i"),
                    title = obj.optString("title", "Untitled Event"),
                    date = parsedDate,
                    startHour = obj.optInt("startHour", 9).coerceIn(0, 23),
                    startMinute = obj.optInt("startMinute", 0).coerceIn(0, 59),
                    durationMinutes = obj.optInt("durationMinutes", 60).coerceAtLeast(15),
                    location = obj.optString("location", ""),
                    category = cat,
                    notes = obj.optString("notes", ""),
                    attendees = attendees
                )
            )
        }
        result
    }.getOrDefault(CalendarSeedData.createInitialEvents(anchorDate))

    fun saveEvents(context: Context, events: List<CalendarEvent>) {
        runCatching {
            val arr = JSONArray()
            events.forEach { ev ->
                val attArr = JSONArray()
                ev.attendees.forEach { attArr.put(it) }
                arr.put(
                    JSONObject().apply {
                        put("id", ev.id)
                        put("title", ev.title)
                        put("date", ev.date.toString())
                        put("startHour", ev.startHour)
                        put("startMinute", ev.startMinute)
                        put("durationMinutes", ev.durationMinutes)
                        put("location", ev.location)
                        put("category", ev.category.name)
                        put("notes", ev.notes)
                        put("attendees", attArr)
                    }
                )
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EVENTS_JSON, arr.toString())
                .apply()
        }
    }
}
