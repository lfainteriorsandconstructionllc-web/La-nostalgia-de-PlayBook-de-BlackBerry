package com.lfa.bbplaybook.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val GRID_START_HOUR = 8
private const val GRID_END_HOUR = 18
private val HOUR_HEIGHT_DP = 58.dp

private fun CalendarCategory.eventBlockGradient(): List<Color> = when (this) {
    CalendarCategory.WORK -> listOf(Color(0xFF3393DE), PlayBookColors.PlayBookRoyalBlue)
    CalendarCategory.PERSONAL -> listOf(Color(0xFF28A45E), Color(0xFF1A7D45))
    CalendarCategory.PROJECTS -> listOf(Color(0xFFF3932E), Color(0xFFD9700E))
}

@Composable
fun MonthCalendarView(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    heatmapEnabled: Boolean = false,
    onSelectDate: (LocalDate) -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val dayHeaders = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
    val firstOfMonth = displayedMonth.atDay(1)
    val startOffset = firstOfMonth.dayOfWeek.value % 7
    val gridStart = firstOfMonth.minusDays(startOffset.toLong())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // Brushed Silver Day-of-Week Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                    )
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            dayHeaders.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(0.5.dp, PlayBookColors.LightBorder),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = if (index == 0 || index == 6) PlayBookColors.PlayBookRoyalBlue
                        else PlayBookColors.InkPrimary
                    )
                }
            }
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        // 6-row widescreen month cells on PaperWhite
        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
            for (weekRow in 0 until 6) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    for (col in 0 until 7) {
                        val cellDate = gridStart.plusDays((weekRow * 7 + col).toLong())
                        val isCurrentMonth = cellDate.month == displayedMonth.month
                        val isSelected = cellDate == selectedDate
                        val isToday = cellDate == today
                        val isWeekend = col == 0 || col == 6
                        val cellEvents = eventsByDate[cellDate].orEmpty().sortedBy { it.startTime }

                        val eventCount = cellEvents.size
                        val cellBg = when {
                            isSelected -> Color(0xFFEAF4FD)
                            heatmapEnabled && isCurrentMonth && eventCount >= 3 -> Color(0xFFD6E9FB)
                            heatmapEnabled && isCurrentMonth && eventCount == 2 -> Color(0xFFE5F1FC)
                            heatmapEnabled && isCurrentMonth && eventCount == 1 -> Color(0xFFF2F8FE)
                            !isCurrentMonth -> Color(0xFFF0F3F7)
                            isWeekend -> Color(0xFFF8FAFC)
                            else -> PlayBookColors.PaperWhite
                        }

                        if (heatmapEnabled) {
                            // Iconic BlackBerry PlayBook OS 2.0 Heatmap Month View:
                            // Date numerals scale dynamically by event density (14 / 18 / 22 / 26.sp bold royal-blue)
                            val heatFontSize = when {
                                eventCount >= 3 -> 26.sp
                                eventCount == 2 -> 22.sp
                                eventCount == 1 -> 18.sp
                                else -> 14.sp
                            }
                            val heatWeight = when {
                                eventCount >= 3 -> FontWeight.ExtraBold
                                eventCount == 2 -> FontWeight.Bold
                                eventCount == 1 -> FontWeight.SemiBold
                                isToday || isSelected -> FontWeight.Bold
                                else -> FontWeight.Normal
                            }
                            val heatColor = when {
                                !isCurrentMonth -> PlayBookColors.InkMuted
                                eventCount >= 3 -> PlayBookColors.PlayBookRoyalBlue
                                eventCount == 2 -> Color(0xFF1A6AB3)
                                isToday -> PlayBookColors.PlayBookRoyalBlue
                                eventCount == 1 -> PlayBookColors.InkPrimary
                                else -> PlayBookColors.InkSecondary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(cellBg)
                                    .border(
                                        width = if (isSelected || isToday) 1.5.dp else 0.5.dp,
                                        color = when {
                                            isSelected -> PlayBookColors.PlayBookRoyalBlue
                                            isToday -> PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.65f)
                                            else -> PlayBookColors.LightBorder
                                        }
                                    )
                                    .clickable {
                                        onSelectDate(cellDate)
                                        if (cellEvents.isNotEmpty() && isSelected) {
                                            onOpenEvent(cellEvents.first())
                                        }
                                    }
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isToday) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(PlayBookColors.PlayBookRoyalBlue)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "TODAY",
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = cellDate.dayOfMonth.toString(),
                                        fontSize = heatFontSize,
                                        fontWeight = heatWeight,
                                        color = heatColor,
                                        lineHeight = heatFontSize
                                    )
                                    if (eventCount > 0) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            cellEvents.take(4).forEach { ev ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (eventCount >= 3) 5.5.dp else 4.5.dp)
                                                        .clip(CircleShape)
                                                        .background(ev.category.accentColor)
                                                )
                                            }
                                            if (eventCount > 4) {
                                                Text(
                                                    text = "+${eventCount - 4}",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PlayBookColors.PlayBookRoyalBlue
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(cellBg)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.5.dp,
                                        color = if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder
                                    )
                                    .clickable { onSelectDate(cellDate) }
                                    .padding(horizontal = 5.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when {
                                                    isToday -> PlayBookColors.PlayBookRoyalBlue
                                                    isSelected -> Color(0xFFD5E9FA)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = cellDate.dayOfMonth.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = when {
                                                isToday -> Color.White
                                                isSelected -> PlayBookColors.PlayBookRoyalBlue
                                                isCurrentMonth -> PlayBookColors.InkPrimary
                                                else -> PlayBookColors.InkMuted
                                            }
                                        )
                                    }
                                    if (cellEvents.size > 2) {
                                        Text(
                                            text = "+${cellEvents.size - 2}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PlayBookColors.PlayBookRoyalBlue
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))

                                // Vibrant event pills with crisp white high-contrast text
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    cellEvents.take(2).forEach { ev ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(Brush.verticalGradient(ev.category.eventBlockGradient()))
                                                .clickable { onOpenEvent(ev) }
                                                .padding(horizontal = 4.dp, vertical = 1.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${ev.formattedStart()} ${ev.title}",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeekCalendarView(
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Long) -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekStart = remember(selectedDate) {
        selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong())
    }
    val weekDays = remember(weekStart) { (0L..6L).map { weekStart.plusDays(it) } }
    val dayShortFmt = remember { DateTimeFormatter.ofPattern("EEE", Locale.US) }
    val scrollState = rememberScrollState()
    val totalHours = GRID_END_HOUR - GRID_START_HOUR + 1
    val nowTime = remember { LocalTime.now() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // Light Silver Week Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PlayBookCompactBevelIcon(
                    icon = Icons.Filled.ChevronLeft,
                    contentDescription = "Previous Week",
                    onClick = { onShiftWeek(-7L) },
                    size = 24.dp
                )
                PlayBookCompactBevelIcon(
                    icon = Icons.Filled.ChevronRight,
                    contentDescription = "Next Week",
                    onClick = { onShiftWeek(7L) },
                    size = 24.dp
                )
            }

            weekDays.forEach { day ->
                val isSelected = day == selectedDate
                val isToday = day == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (isSelected) Color(0xFFD8ECFC) else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder
                        )
                        .clickable { onSelectDate(day) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = day.format(dayShortFmt).uppercase(Locale.US),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday || isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isToday || isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkPrimary
                    )
                }
            }
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        // Scrollable 08:00 - 18:00 hourly grid on PaperWhite
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
        ) {
            val gridHeight = HOUR_HEIGHT_DP * totalHours
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
            ) {
                // Left Hour Labels Column
                Column(
                    modifier = Modifier
                        .width(58.dp)
                        .fillMaxHeight()
                        .background(PlayBookColors.PaperOffWhite)
                ) {
                    for (hour in GRID_START_HOUR..GRID_END_HOUR) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(HOUR_HEIGHT_DP)
                                .border(0.5.dp, PlayBookColors.LightBorder)
                                .padding(top = 4.dp, end = 6.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Text(
                                text = String.format(Locale.US, "%02d:00", hour),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayBookColors.InkSecondary
                            )
                        }
                    }
                }

                // 7 Day Columns
                weekDays.forEach { day ->
                    val isSelected = day == selectedDate
                    val dayEvents = eventsByDate[day].orEmpty()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (isSelected) Color(0xFFF3F9FE) else PlayBookColors.PaperWhite)
                            .clickable { onSelectDate(day) }
                    ) {
                        // Crisp #C5CED9 Hour & Half-Hour Gridlines
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val hourPx = HOUR_HEIGHT_DP.toPx()
                            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                            for (i in 0..totalHours) {
                                val y = i * hourPx
                                drawLine(
                                    color = PlayBookColors.LightBorder,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                if (i < totalHours) {
                                    drawLine(
                                        color = Color(0xFFE3E8EF),
                                        start = Offset(0f, y + hourPx / 2f),
                                        end = Offset(size.width, y + hourPx / 2f),
                                        strokeWidth = 0.8f,
                                        pathEffect = dash
                                    )
                                }
                            }
                            drawLine(
                                color = PlayBookColors.LightBorder,
                                start = Offset(size.width, 0f),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1f
                            )
                        }

                        // Current time indicator line if today
                        if (day == today && nowTime.hour in GRID_START_HOUR..GRID_END_HOUR) {
                            val minutesFromStart =
                                (nowTime.hour - GRID_START_HOUR) * 60 + nowTime.minute
                            val topOffset = HOUR_HEIGHT_DP * (minutesFromStart / 60f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = topOffset)
                                    .height(2.dp)
                                    .background(PlayBookColors.PlayBookRed)
                            )
                        }

                        // Vibrant Event Cards positioned by time
                        dayEvents.forEach { ev ->
                            val startOffsetHours =
                                ((ev.startHour - GRID_START_HOUR) + ev.startMinute / 60f).coerceIn(
                                    0f,
                                    (totalHours - 0.5f)
                                )
                            val durationHours = (ev.durationMinutes / 60f).coerceAtLeast(0.55f)
                            val topDp = HOUR_HEIGHT_DP * startOffsetHours
                            val cardHeightDp = (HOUR_HEIGHT_DP * durationHours - 3.dp).coerceAtLeast(28.dp)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 3.dp)
                                    .offset(y = topDp + 1.dp)
                                    .height(cardHeightDp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Brush.verticalGradient(ev.category.eventBlockGradient()))
                                    .border(
                                        1.dp,
                                        Color.Black.copy(alpha = 0.16f),
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable { onOpenEvent(ev) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 5.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = ev.title,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 11.5.sp
                                    )
                                    if (cardHeightDp >= 44.dp) {
                                        Text(
                                            text = ev.formattedStart(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.90f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayCalendarView(
    selectedDate: LocalDate,
    dayEvents: List<CalendarEvent>,
    selectedEvent: CalendarEvent?,
    onShiftDay: (Long) -> Unit,
    onSelectEvent: (CalendarEvent) -> Unit,
    onShareEvent: (CalendarEvent) -> Unit,
    onDeleteEvent: (CalendarEvent) -> Unit,
    onNewEventClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US) }
    val scrollState = rememberScrollState()
    val totalHours = GRID_END_HOUR - GRID_START_HOUR + 1

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // Light Silver Day Navigation Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(
                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PlayBookCompactBevelIcon(
                icon = Icons.Filled.ChevronLeft,
                contentDescription = "Previous Day",
                onClick = { onShiftDay(-1L) },
                size = 26.dp
            )
            Text(
                text = selectedDate.format(dateFmt),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkPrimary,
                textAlign = TextAlign.Center
            )
            PlayBookCompactBevelIcon(
                icon = Icons.Filled.ChevronRight,
                contentDescription = "Next Day",
                onClick = { onShiftDay(1L) },
                size = 26.dp
            )
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)

        // Split timeline + light inspector card
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Left: Detailed hourly timeline on PaperWhite
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .verticalScroll(scrollState)
            ) {
                val gridHeight = HOUR_HEIGHT_DP * totalHours
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridHeight)
                ) {
                    Column(
                        modifier = Modifier
                            .width(62.dp)
                            .fillMaxHeight()
                            .background(PlayBookColors.PaperOffWhite)
                    ) {
                        for (hour in GRID_START_HOUR..GRID_END_HOUR) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(HOUR_HEIGHT_DP)
                                    .border(0.5.dp, PlayBookColors.LightBorder)
                                    .padding(top = 5.dp, end = 8.dp),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d:00", hour),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PlayBookColors.InkSecondary
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(PlayBookColors.PaperWhite)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val hourPx = HOUR_HEIGHT_DP.toPx()
                            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            for (i in 0..totalHours) {
                                val y = i * hourPx
                                drawLine(
                                    color = PlayBookColors.LightBorder,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                if (i < totalHours) {
                                    drawLine(
                                        color = Color(0xFFE3E8EF),
                                        start = Offset(0f, y + hourPx / 2f),
                                        end = Offset(size.width, y + hourPx / 2f),
                                        strokeWidth = 0.8f,
                                        pathEffect = dash
                                    )
                                }
                            }
                        }

                        dayEvents.forEach { ev ->
                            val isSelected = ev.id == selectedEvent?.id
                            val startOffsetHours =
                                ((ev.startHour - GRID_START_HOUR) + ev.startMinute / 60f).coerceIn(
                                    0f,
                                    (totalHours - 0.6f)
                                )
                            val durationHours = (ev.durationMinutes / 60f).coerceAtLeast(0.65f)
                            val topDp = HOUR_HEIGHT_DP * startOffsetHours
                            val cardHeightDp = (HOUR_HEIGHT_DP * durationHours - 4.dp).coerceAtLeast(38.dp)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                                    .offset(y = topDp + 2.dp)
                                    .height(cardHeightDp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isSelected) {
                                            Brush.verticalGradient(ev.category.eventBlockGradient())
                                        } else {
                                            Brush.verticalGradient(
                                                listOf(
                                                    ev.category.accentColor.copy(alpha = 0.14f),
                                                    ev.category.accentColor.copy(alpha = 0.08f)
                                                )
                                            )
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) Color(0xFF0E4578) else ev.category.accentColor,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onSelectEvent(ev) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(ev.category.accentColor)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ev.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else PlayBookColors.InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = ev.formattedTimeRange(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White.copy(alpha = 0.92f) else ev.category.accentColor
                                        )
                                    }
                                    if (ev.location.isNotBlank() && cardHeightDp >= 48.dp) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = ev.location,
                                            fontSize = 11.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.88f) else PlayBookColors.InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Crisp Vertical Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(PlayBookColors.LightBorder)
            )

            // Right: Light Event Detail Inspector Card
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .background(PlayBookColors.PaperOffWhite)
                    .padding(14.dp)
            ) {
                Text(
                    text = "EVENT INSPECTOR",
                    style = PlayBookTypography.SectionCap,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (selectedEvent == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(7.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Event,
                                contentDescription = null,
                                tint = PlayBookColors.InkMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No Event Selected",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlayBookColors.InkPrimary
                            )
                            Text(
                                text = "Select an event from the timeline or create a new appointment.",
                                fontSize = 12.sp,
                                color = PlayBookColors.InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            PlayBookBevelButton(
                                text = "+ New Event",
                                onClick = onNewEventClick,
                                accent = false,
                                modifier = Modifier.width(126.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(7.dp))
                    ) {
                        // Category top color strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .background(selectedEvent.category.accentColor)
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(selectedEvent.category.accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${selectedEvent.category.label.uppercase(Locale.US)} • ${selectedEvent.category.accountLabel}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = selectedEvent.category.accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = selectedEvent.title,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.InkPrimary,
                                    lineHeight = 22.sp
                                )
                            }

                            PlayBookDivider(color = PlayBookColors.LightBorder)

                            InspectorDetailRow(
                                icon = Icons.Filled.Schedule,
                                label = "Schedule",
                                value = "${selectedEvent.formattedTimeRange()} (${selectedEvent.durationMinutes} min)\n${selectedEvent.date.format(dateFmt)}"
                            )

                            InspectorDetailRow(
                                icon = Icons.Filled.LocationOn,
                                label = "Location",
                                value = selectedEvent.location.ifBlank { "No location specified" }
                            )

                            if (selectedEvent.attendees.isNotEmpty()) {
                                InspectorDetailRow(
                                    icon = Icons.Filled.Group,
                                    label = "Attendees (${selectedEvent.attendees.size})",
                                    value = selectedEvent.attendees.joinToString(", ")
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Notes,
                                        contentDescription = null,
                                        tint = PlayBookColors.PlayBookRoyalBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "NOTES",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PlayBookColors.InkSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(PlayBookColors.PaperOffWhite)
                                        .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = selectedEvent.notes,
                                        fontSize = 12.sp,
                                        color = PlayBookColors.InkPrimary,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }

                        PlayBookDivider(color = PlayBookColors.LightBorder)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFFDECEC))
                                    .border(1.dp, PlayBookColors.PlayBookRed.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                                    .clickable { onDeleteEvent(selectedEvent) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Delete Event",
                                    tint = PlayBookColors.PlayBookRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Delete",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.PlayBookRed
                                )
                            }

                            // Share Event (Intent.ACTION_SEND text/plain)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarTop)
                                        )
                                    )
                                    .border(1.dp, PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                    .clickable { onShareEvent(selectedEvent) }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share Event",
                                    tint = PlayBookColors.PlayBookRoyalBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Share",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.PlayBookRoyalBlue
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            PlayBookBevelButton(
                                text = "+ New",
                                onClick = onNewEventClick,
                                accent = false,
                                modifier = Modifier.width(74.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PlayBookColors.PlayBookRoyalBlue,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label.uppercase(Locale.US),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkSecondary,
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 12.sp,
                color = PlayBookColors.InkPrimary,
                lineHeight = 16.sp
            )
        }
    }
}
