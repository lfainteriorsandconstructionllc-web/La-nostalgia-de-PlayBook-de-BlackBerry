package com.lfa.bbplaybook.calendar

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookBevelKey
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookKeyStyle
import com.lfa.bbplaybook.designsystem.PlayBookLightSplitPane
import com.lfa.bbplaybook.designsystem.PlayBookSilverHeader
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PlayBookCalendarScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var heatmapEnabled by remember { mutableStateOf(false) }
    var enabledCategories by remember { mutableStateOf(CalendarCategory.entries.toSet()) }
    var events by remember { mutableStateOf(PlayBookCalendarStore.loadEvents(context, today)) }
    var selectedEventId by remember { mutableStateOf<String?>(events.firstOrNull { it.date == today }?.id) }
    var showNewEventModal by remember { mutableStateOf(false) }

    // Auto-persist all created/deleted calendar events permanently
    LaunchedEffect(events) {
        PlayBookCalendarStore.saveEvents(context, events)
    }

    fun shareEvent(ev: CalendarEvent) {
        val dateFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US)
        val payload = buildString {
            append(ev.title)
            append("\nDate: ${ev.date.format(dateFmt)}")
            append("\nTime: ${ev.formattedTimeRange()} (${ev.durationMinutes} min)")
            if (ev.location.isNotBlank()) append("\nLocation: ${ev.location}")
            append("\nCalendar: ${ev.category.label} (${ev.category.accountLabel})")
            if (ev.attendees.isNotEmpty()) append("\nAttendees: ${ev.attendees.joinToString(", ")}")
            if (ev.notes.isNotBlank()) append("\n\nNotes:\n${ev.notes}")
        }
        val ok = runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, ev.title)
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Event").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.isSuccess
        if (!ok) {
            runCatching {
                Toast.makeText(context, "No share handler available", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val filteredEvents = remember(events, enabledCategories) {
        events.filter { it.category in enabledCategories }
    }
    val eventsByDate = remember(filteredEvents) {
        filteredEvents.groupBy { it.date }.mapValues { (_, list) -> list.sortedBy { it.startTime } }
    }
    val selectedDayEvents = remember(eventsByDate, selectedDate) {
        eventsByDate[selectedDate].orEmpty()
    }
    val activeSelectedEvent = remember(selectedDayEvents, selectedEventId) {
        selectedDayEvents.firstOrNull { it.id == selectedEventId } ?: selectedDayEvents.firstOrNull()
    }

    val headerMonthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US) }
    val headerDaySubFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US) }
    val weekRangeFmt = remember { DateTimeFormatter.ofPattern("MMM d", Locale.US) }

    val headerTitle = remember(viewMode, displayedMonth, selectedDate) {
        when (viewMode) {
            CalendarViewMode.MONTH -> displayedMonth.format(headerMonthFmt)
            CalendarViewMode.WEEK -> {
                val wkStart = selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong())
                val wkEnd = wkStart.plusDays(6)
                "${wkStart.format(weekRangeFmt)} – ${wkEnd.format(weekRangeFmt)}, ${wkEnd.year}"
            }
            CalendarViewMode.DAY -> selectedDate.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US))
        }
    }

    val headerSubtitle = remember(selectedDate, selectedDayEvents.size, enabledCategories.size) {
        "${selectedDate.format(headerDaySubFmt)} • ${selectedDayEvents.size} event${if (selectedDayEvents.size == 1) "" else "s"} • ${enabledCategories.size} calendars active"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        PlayBookLightSplitPane(
            leftWeight = 0.30f,
            leftContent = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayBookColors.SidebarSilver)
                ) {
                    // Left Pane Brushed Silver Title Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                                )
                            )
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = PlayBookColors.PlayBookRoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Calendar",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = PlayBookColors.InkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        PlayBookCompactBevelIcon(
                            icon = Icons.Filled.CloseFullscreen,
                            contentDescription = "Minimize Calendar",
                            onClick = onMinimize,
                            size = 28.dp,
                            tint = PlayBookColors.InkPrimary
                        )
                    }
                    PlayBookDivider(color = PlayBookColors.LightBorder)

                    // Compact White Mini-Month Calendar Card
                    MiniMonthCalendar(
                        displayedMonth = displayedMonth,
                        selectedDate = selectedDate,
                        today = today,
                        eventsByDate = eventsByDate,
                        onPreviousMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                        onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                        onSelectDate = { date ->
                            selectedDate = date
                            displayedMonth = YearMonth.from(date)
                            selectedEventId = eventsByDate[date]?.firstOrNull()?.id
                        }
                    )

                    PlayBookDivider(color = PlayBookColors.LightBorder)

                    // Colorful Calendars Filter
                    CalendarCategoriesSection(
                        enabledCategories = enabledCategories,
                        allEvents = events,
                        onToggleCategory = { cat ->
                            enabledCategories = if (cat in enabledCategories) {
                                if (enabledCategories.size > 1) enabledCategories - cat else enabledCategories
                            } else {
                                enabledCategories + cat
                            }
                        }
                    )

                    PlayBookDivider(color = PlayBookColors.LightBorder)

                    // Scrollable Today / Selected-Day Quick Agenda
                    QuickDayAgendaSection(
                        selectedDate = selectedDate,
                        today = today,
                        dayEvents = selectedDayEvents,
                        selectedEventId = activeSelectedEvent?.id,
                        onSelectEvent = { ev ->
                            selectedDate = ev.date
                            displayedMonth = YearMonth.from(ev.date)
                            selectedEventId = ev.id
                            viewMode = CalendarViewMode.DAY
                        },
                        onQuickAdd = { showNewEventModal = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            rightContent = {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayBookColors.PaperWhite)
                ) {
                    PlayBookSilverHeader(
                        title = headerTitle,
                        subtitle = headerSubtitle,
                        actions = {
                            PlayBookBevelKey(
                                label = "Today",
                                onClick = {
                                    selectedDate = today
                                    displayedMonth = YearMonth.from(today)
                                    selectedEventId = eventsByDate[today]?.firstOrNull()?.id
                                },
                                style = PlayBookKeyStyle.FUNCTION_SLATE,
                                fontSize = 12.sp,
                                cornerRadius = 5.dp,
                                modifier = Modifier
                                    .width(58.dp)
                                    .height(34.dp)
                            )
                            // Iconic PlayBook OS 2.0 Month Heatmap Toggle
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        if (heatmapEnabled && viewMode == CalendarViewMode.MONTH) {
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C))
                                            )
                                        } else {
                                            Brush.verticalGradient(
                                                listOf(PlayBookColors.PaperWhite, Color(0xFFE4EAF1), PlayBookColors.ChromeToolbarBottom)
                                            )
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (heatmapEnabled && viewMode == CalendarViewMode.MONTH) Color(0xFF0E4578) else Color(0xFF9AA7B6),
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable {
                                        if (viewMode != CalendarViewMode.MONTH) {
                                            viewMode = CalendarViewMode.MONTH
                                            heatmapEnabled = true
                                        } else {
                                            heatmapEnabled = !heatmapEnabled
                                        }
                                    }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridView,
                                    contentDescription = "Heatmap View",
                                    tint = if (heatmapEnabled && viewMode == CalendarViewMode.MONTH) Color.White else PlayBookColors.PlayBookRoyalBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Heatmap",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (heatmapEnabled && viewMode == CalendarViewMode.MONTH) Color.White else PlayBookColors.InkPrimary,
                                    maxLines = 1
                                )
                            }
                            PlayBookCalendarSegmentedToggle(
                                selectedMode = viewMode,
                                onSelect = { viewMode = it }
                            )
                            PlayBookBevelButton(
                                text = "+ New",
                                onClick = { showNewEventModal = true },
                                accent = false,
                                modifier = Modifier.width(74.dp)
                            )
                        }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (viewMode) {
                            CalendarViewMode.MONTH -> {
                                MonthCalendarView(
                                    displayedMonth = displayedMonth,
                                    selectedDate = selectedDate,
                                    today = today,
                                    eventsByDate = eventsByDate,
                                    heatmapEnabled = heatmapEnabled,
                                    onSelectDate = { date ->
                                        selectedDate = date
                                        displayedMonth = YearMonth.from(date)
                                        selectedEventId = eventsByDate[date]?.firstOrNull()?.id
                                    },
                                    onOpenEvent = { ev ->
                                        selectedDate = ev.date
                                        displayedMonth = YearMonth.from(ev.date)
                                        selectedEventId = ev.id
                                        viewMode = CalendarViewMode.DAY
                                    }
                                )
                            }

                            CalendarViewMode.WEEK -> {
                                WeekCalendarView(
                                    selectedDate = selectedDate,
                                    today = today,
                                    eventsByDate = eventsByDate,
                                    onSelectDate = { date ->
                                        selectedDate = date
                                        displayedMonth = YearMonth.from(date)
                                        selectedEventId = eventsByDate[date]?.firstOrNull()?.id
                                    },
                                    onShiftWeek = { days ->
                                        selectedDate = selectedDate.plusDays(days)
                                        displayedMonth = YearMonth.from(selectedDate)
                                    },
                                    onOpenEvent = { ev ->
                                        selectedDate = ev.date
                                        displayedMonth = YearMonth.from(ev.date)
                                        selectedEventId = ev.id
                                        viewMode = CalendarViewMode.DAY
                                    }
                                )
                            }

                            CalendarViewMode.DAY -> {
                                DayCalendarView(
                                    selectedDate = selectedDate,
                                    dayEvents = selectedDayEvents,
                                    selectedEvent = activeSelectedEvent,
                                    onShiftDay = { days ->
                                        selectedDate = selectedDate.plusDays(days)
                                        displayedMonth = YearMonth.from(selectedDate)
                                        selectedEventId = eventsByDate[selectedDate]?.firstOrNull()?.id
                                    },
                                    onSelectEvent = { ev ->
                                        selectedEventId = ev.id
                                    },
                                    onShareEvent = { ev ->
                                        shareEvent(ev)
                                    },
                                    onDeleteEvent = { ev ->
                                        events = events.filterNot { it.id == ev.id }
                                        selectedEventId = null
                                    },
                                    onNewEventClick = { showNewEventModal = true }
                                )
                            }
                        }
                    }
                }
            }
        )

        if (showNewEventModal) {
            NewEventModalOverlay(
                initialDate = selectedDate,
                onDismiss = { showNewEventModal = false },
                onSaveEvent = { newEvent ->
                    events = events + newEvent
                    if (newEvent.category !in enabledCategories) {
                        enabledCategories = enabledCategories + newEvent.category
                    }
                    selectedDate = newEvent.date
                    displayedMonth = YearMonth.from(newEvent.date)
                    selectedEventId = newEvent.id
                    showNewEventModal = false
                }
            )
        }
    }
}
