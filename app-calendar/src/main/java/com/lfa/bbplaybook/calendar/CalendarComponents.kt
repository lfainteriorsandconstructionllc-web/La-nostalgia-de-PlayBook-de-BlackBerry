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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookBevelKey
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookKeyStyle
import com.lfa.bbplaybook.designsystem.PlayBookLightTextField
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PlayBookCalendarSegmentedToggle(
    selectedMode: CalendarViewMode,
    onSelect: (CalendarViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFFC4CEDB))
            .border(1.dp, Color(0xFF9AA6B5), RoundedCornerShape(5.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CalendarViewMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            Box(
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (selected) {
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF4CA8EB),
                                    PlayBookColors.PlayBookRoyalBlue,
                                    Color(0xFF145E9C)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarTop)
                            )
                        }
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (selected) Color(0xFF0E4578) else PlayBookColors.LightBorder,
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable { onSelect(mode) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (selected) Color.White else PlayBookColors.InkPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun PlayBookCompactBevelIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = PlayBookColors.InkPrimary
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(5.dp))
            .background(
                Brush.verticalGradient(
                    listOf(PlayBookColors.PaperWhite, Color(0xFFE4EAF1), PlayBookColors.ChromeToolbarBottom)
                )
            )
            .border(1.dp, Color(0xFF9AA7B6), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(4f, 1.5f),
                end = Offset(this.size.width - 4f, 1.5f),
                strokeWidth = 1.2f
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun MiniMonthCalendar(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarEvent>>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US) }
    val firstOfMonth = displayedMonth.atDay(1)
    val startOffset = firstOfMonth.dayOfWeek.value % 7 // Sun = 0 .. Sat = 6
    val gridStartDate = firstOfMonth.minusDays(startOffset.toLong())
    val dayLetters = listOf("S", "M", "T", "W", "T", "F", "S")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Mini-month navigation header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PlayBookCompactBevelIcon(
                icon = Icons.Filled.ChevronLeft,
                contentDescription = "Previous Month",
                onClick = onPreviousMonth,
                size = 26.dp
            )
            Text(
                text = displayedMonth.format(monthFormatter),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            PlayBookCompactBevelIcon(
                icon = Icons.Filled.ChevronRight,
                contentDescription = "Next Month",
                onClick = onNextMonth,
                size = 26.dp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Crisp white mini-month card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(PlayBookColors.PaperWhite)
                .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Day-of-week header
            Row(modifier = Modifier.fillMaxWidth()) {
                dayLetters.forEachIndexed { idx, letter ->
                    Text(
                        text = letter,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 0 || idx == 6) PlayBookColors.PlayBookRoyalBlue
                        else PlayBookColors.InkSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            for (week in 0 until 6) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (dayCol in 0 until 7) {
                        val cellDate = gridStartDate.plusDays((week * 7 + dayCol).toLong())
                        val inCurrentMonth = cellDate.month == displayedMonth.month
                        val isSelected = cellDate == selectedDate
                        val isToday = cellDate == today
                        val dayEvents = eventsByDate[cellDate].orEmpty()

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .padding(1.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    when {
                                        isSelected -> Brush.verticalGradient(
                                            listOf(
                                                Color(0xFF43A0E6),
                                                PlayBookColors.PlayBookRoyalBlue,
                                                Color(0xFF145E9C)
                                            )
                                        )
                                        isToday -> Brush.verticalGradient(
                                            listOf(Color(0xFFE3F1FC), Color(0xFFD2E8FA))
                                        )
                                        else -> Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    }
                                )
                                .border(
                                    width = if (isToday && !isSelected) 1.dp else 0.dp,
                                    color = if (isToday && !isSelected) PlayBookColors.PlayBookRoyalBlue else Color.Transparent,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable { onSelectDate(cellDate) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cellDate.dayOfMonth.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = when {
                                        isSelected || isToday -> FontWeight.Bold
                                        inCurrentMonth -> FontWeight.SemiBold
                                        else -> FontWeight.Normal
                                    },
                                    color = when {
                                        isSelected -> Color.White
                                        isToday -> PlayBookColors.PlayBookRoyalBlue
                                        inCurrentMonth -> PlayBookColors.InkPrimary
                                        else -> PlayBookColors.InkMuted
                                    },
                                    lineHeight = 12.sp
                                )
                                if (dayEvents.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        dayEvents.take(3).forEach { ev ->
                                            Box(
                                                modifier = Modifier
                                                    .size(3.5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) Color.White else ev.category.accentColor
                                                    )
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
fun CalendarCategoriesSection(
    enabledCategories: Set<CalendarCategory>,
    allEvents: List<CalendarEvent>,
    onToggleCategory: (CalendarCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = "CALENDARS",
            style = PlayBookTypography.SectionCap,
            color = PlayBookColors.PlayBookRoyalBlue,
            fontSize = 10.sp
        )

        CalendarCategory.entries.forEach { category ->
            val enabled = category in enabledCategories
            val count = allEvents.count { it.category == category }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        if (enabled) PlayBookColors.PaperWhite else PlayBookColors.PaperOffWhite
                    )
                    .border(
                        width = 1.dp,
                        color = if (enabled) category.accentColor.copy(alpha = 0.65f) else PlayBookColors.LightBorder,
                        shape = RoundedCornerShape(5.dp)
                    )
                    .clickable { onToggleCategory(category) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (enabled) category.accentColor else PlayBookColors.PaperWhite)
                        .border(1.5.dp, category.accentColor, RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (enabled) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Enabled",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) PlayBookColors.InkPrimary else PlayBookColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = category.accountLabel,
                        fontSize = 9.sp,
                        color = PlayBookColors.InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (enabled) category.accentColor.copy(alpha = 0.14f) else PlayBookColors.SidebarSilver
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = count.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) category.accentColor else PlayBookColors.InkSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun QuickDayAgendaSection(
    selectedDate: LocalDate,
    today: LocalDate,
    dayEvents: List<CalendarEvent>,
    selectedEventId: String?,
    onSelectEvent: (CalendarEvent) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headerLabel = remember(selectedDate, today) {
        val dateText = selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        if (selectedDate == today) "TODAY • $dateText" else dateText.uppercase(Locale.US)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = headerLabel,
                style = PlayBookTypography.SectionCap,
                color = PlayBookColors.PlayBookRoyalBlue,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${dayEvents.size} item${if (dayEvents.size == 1) "" else "s"}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = PlayBookColors.InkSecondary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (dayEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(PlayBookColors.PaperWhite)
                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                    .clickable(onClick = onQuickAdd)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Event,
                        contentDescription = null,
                        tint = PlayBookColors.InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No scheduled events",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = PlayBookColors.InkPrimary
                    )
                    Text(
                        text = "Tap to schedule",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PlayBookColors.PlayBookRoyalBlue
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(dayEvents, key = { it.id }) { event ->
                    val isSelected = event.id == selectedEventId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (isSelected) Color(0xFFEAF4FD) else PlayBookColors.PaperWhite
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder,
                                shape = RoundedCornerShape(5.dp)
                            )
                            .clickable { onSelectEvent(event) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(event.category.accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayBookColors.InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = event.formattedTimeRange(),
                                    fontSize = 10.sp,
                                    color = PlayBookColors.PlayBookRoyalBlue,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (event.location.isNotBlank()) {
                                    Text(
                                        text = "• ${event.location}",
                                        fontSize = 10.sp,
                                        color = PlayBookColors.InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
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

@Composable
fun NewEventModalOverlay(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSaveEvent: (CalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf(initialDate) }
    var startHour by remember { mutableIntStateOf(10) }
    var durationMinutes by remember { mutableIntStateOf(60) }
    var category by remember { mutableStateOf(CalendarCategory.WORK) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US) }
    val availableHours = listOf(8, 9, 10, 11, 12, 13, 14, 15, 16, 17)
    val availableDurations = listOf(30, 60, 90, 120)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88101822))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PlayBookColors.PaperOffWhite)
                .border(1.5.dp, Color(0xFF93A1B2), RoundedCornerShape(8.dp))
                .clickable(enabled = false) {}
        ) {
            // Light Brushed Silver Modal Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                        )
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = PlayBookColors.PlayBookRoyalBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Calendar Event",
                    style = PlayBookTypography.PanelTitle,
                    color = PlayBookColors.InkPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                PlayBookCompactBevelIcon(
                    icon = Icons.Filled.Close,
                    contentDescription = "Close",
                    onClick = onDismiss,
                    size = 28.dp
                )
            }
            PlayBookDivider(color = PlayBookColors.LightBorder)

            // Modal Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "EVENT TITLE",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 10.sp
                    )
                    PlayBookLightTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (validationError != null) validationError = null
                        },
                        placeholder = "e.g., Tablet OS 2.1 Architecture Briefing",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validationError != null) {
                        Text(
                            text = validationError!!,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.PlayBookRed
                        )
                    }
                }

                // Date + Location row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DATE",
                            style = PlayBookTypography.SectionCap,
                            color = PlayBookColors.PlayBookRoyalBlue,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(PlayBookColors.PaperWhite)
                                .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PlayBookCompactBevelIcon(
                                icon = Icons.Filled.ChevronLeft,
                                contentDescription = "Previous Day",
                                onClick = { eventDate = eventDate.minusDays(1) },
                                size = 24.dp
                            )
                            Text(
                                text = eventDate.format(dateFormatter),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayBookColors.InkPrimary
                            )
                            PlayBookCompactBevelIcon(
                                icon = Icons.Filled.ChevronRight,
                                contentDescription = "Next Day",
                                onClick = { eventDate = eventDate.plusDays(1) },
                                size = 24.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "LOCATION",
                            style = PlayBookTypography.SectionCap,
                            color = PlayBookColors.PlayBookRoyalBlue,
                            fontSize = 10.sp
                        )
                        PlayBookLightTextField(
                            value = location,
                            onValueChange = { location = it },
                            placeholder = "Room / Bridge / Address",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Start Time Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = PlayBookColors.PlayBookRoyalBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "START TIME (24H)",
                            style = PlayBookTypography.SectionCap,
                            color = PlayBookColors.PlayBookRoyalBlue,
                            fontSize = 10.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        availableHours.forEach { hour ->
                            val active = hour == startHour
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (active) Brush.verticalGradient(
                                            listOf(Color(0xFF43A0E6), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C))
                                        ) else Brush.verticalGradient(
                                            listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarTop)
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        if (active) Color(0xFF0E4578) else PlayBookColors.LightBorder,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable { startHour = hour },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d:00", hour),
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (active) Color.White else PlayBookColors.InkPrimary
                                )
                            }
                        }
                    }
                }

                // Duration + Category row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.95f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DURATION",
                            style = PlayBookTypography.SectionCap,
                            color = PlayBookColors.PlayBookRoyalBlue,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            availableDurations.forEach { mins ->
                                val active = mins == durationMinutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (active) Brush.verticalGradient(
                                                listOf(Color(0xFF43A0E6), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9C))
                                            ) else Brush.verticalGradient(
                                                listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarTop)
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            if (active) Color(0xFF0E4578) else PlayBookColors.LightBorder,
                                            RoundedCornerShape(4.dp)
                                        )
                                        .clickable { durationMinutes = mins },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (active) Color.White else PlayBookColors.InkPrimary
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CALENDAR",
                            style = PlayBookTypography.SectionCap,
                            color = PlayBookColors.PlayBookRoyalBlue,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CalendarCategory.entries.forEach { cat ->
                                val active = cat == category
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (active) cat.accentColor.copy(alpha = 0.16f) else PlayBookColors.PaperWhite
                                        )
                                        .border(
                                            width = if (active) 1.5.dp else 1.dp,
                                            color = if (active) cat.accentColor else PlayBookColors.LightBorder,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable { category = cat }
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(cat.accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = cat.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) PlayBookColors.InkPrimary else PlayBookColors.InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Notes
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "NOTES",
                        style = PlayBookTypography.SectionCap,
                        color = PlayBookColors.PlayBookRoyalBlue,
                        fontSize = 10.sp
                    )
                    PlayBookLightTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = "Agenda items or dial-in bridge notes...",
                        singleLine = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    )
                }
            }

            PlayBookDivider(color = PlayBookColors.LightBorder)

            // Brushed Silver Modal Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayBookBevelKey(
                    label = "Cancel",
                    onClick = onDismiss,
                    style = PlayBookKeyStyle.FUNCTION_SLATE,
                    fontSize = 12.sp,
                    cornerRadius = 5.dp,
                    modifier = Modifier
                        .width(96.dp)
                        .height(36.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                PlayBookBevelButton(
                    text = "Save Event",
                    onClick = {
                        val trimmed = title.trim()
                        if (trimmed.isEmpty()) {
                            validationError = "Please enter an event title."
                        } else {
                            val newEvent = CalendarEvent(
                                id = "evt-${System.currentTimeMillis()}",
                                title = trimmed,
                                date = eventDate,
                                startHour = startHour,
                                startMinute = 0,
                                durationMinutes = durationMinutes,
                                location = location.trim().ifEmpty { "PlayBook Schedule" },
                                category = category,
                                notes = notes.trim().ifEmpty { "Scheduled via BlackBerry PlayBook Calendar." },
                                attendees = listOf("You")
                            )
                            onSaveEvent(newEvent)
                        }
                    },
                    accent = false,
                    modifier = Modifier.width(116.dp)
                )
            }
        }
    }
}
