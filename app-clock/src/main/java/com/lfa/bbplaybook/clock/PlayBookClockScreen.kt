package com.lfa.bbplaybook.clock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.AlarmClock
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookBevelKey
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookKeyStyle
import com.lfa.bbplaybook.designsystem.PlayBookTextField
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun PlayBookClockScreen(onMinimize: () -> Unit) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var selectedTab by remember { mutableStateOf(ClockTab.ALARMS) }
    var bedsideMode by remember { mutableStateOf(false) }
    var faceStyle by remember { mutableStateOf(PlayBookClockStore.loadFaceStyle(context)) }

    // Alarms state (persisted in SharedPreferences JSON pb_clock_prefs)
    var alarms by remember { mutableStateOf(PlayBookClockStore.loadAlarms(context)) }
    var nextAlarmId by remember {
        mutableIntStateOf((alarms.maxOfOrNull { it.id } ?: 10) + 1)
    }
    var showAddAlarm by remember { mutableStateOf(false) }

    // Stopwatch state (persists across tab switches)
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var swLaps by remember { mutableStateOf<List<StopwatchLap>>(emptyList()) }

    // Timer state (persists across tab switches)
    var timerTotalMs by remember { mutableLongStateOf(5 * 60 * 1000L) }
    var timerRemainingMs by remember { mutableLongStateOf(5 * 60 * 1000L) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerFinished by remember { mutableStateOf(false) }
    var timerChimeActive by remember { mutableStateOf(false) }

    // Auto-persist alarms & clock face style
    LaunchedEffect(alarms) {
        PlayBookClockStore.saveAlarms(context, alarms)
    }
    LaunchedEffect(faceStyle) {
        PlayBookClockStore.saveFaceStyle(context, faceStyle)
    }

    // Real Bedside Mode Screen Dimming (0.05f brightness, cleanly restored on exit/dispose)
    DisposableEffect(bedsideMode) {
        val activity = context.findActivity()
        val window = activity?.window
        val previousBrightness = runCatching { window?.attributes?.screenBrightness }.getOrNull()
        if (bedsideMode && window != null) {
            runCatching {
                val attrs = window.attributes
                attrs.screenBrightness = 0.05f
                window.attributes = attrs
            }
        }
        onDispose {
            if (bedsideMode && window != null) {
                runCatching {
                    val attrs = window.attributes
                    attrs.screenBrightness = previousBrightness ?: -1f
                    window.attributes = attrs
                }
            }
        }
    }

    // Real Audible Timer Chime via ToneGenerator(AudioManager.STREAM_ALARM, 90)
    LaunchedEffect(timerFinished, timerChimeActive) {
        if (timerFinished && timerChimeActive) {
            val toneGen = runCatching {
                ToneGenerator(AudioManager.STREAM_ALARM, 90)
            }.getOrNull()
            try {
                while (timerFinished && timerChimeActive) {
                    runCatching {
                        toneGen?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 420)
                    }
                    delay(950L)
                }
            } finally {
                runCatching { toneGen?.stopTone() }
                runCatching { toneGen?.release() }
            }
        }
    }

    fun launchSystemAlarm(hour24: Int, minute: Int, label: String) {
        val launched = runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour24.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "PlayBook Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!launched) {
            runCatching {
                Toast.makeText(context, "System Clock app unavailable on this device", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // High-precision wall-clock ticker for smooth sweeping second hand
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(50L)
        }
    }

    // Stopwatch ticker
    LaunchedEffect(swRunning) {
        if (swRunning) {
            var lastFrame = System.currentTimeMillis()
            while (swRunning) {
                delay(25L)
                val current = System.currentTimeMillis()
                swElapsedMs += (current - lastFrame).coerceAtLeast(0L)
                lastFrame = current
            }
        }
    }

    // Countdown timer ticker
    LaunchedEffect(timerRunning) {
        if (timerRunning) {
            var lastFrame = System.currentTimeMillis()
            while (timerRunning && timerRemainingMs > 0L) {
                delay(50L)
                val current = System.currentTimeMillis()
                val delta = (current - lastFrame).coerceAtLeast(0L)
                lastFrame = current
                val nextVal = (timerRemainingMs - delta).coerceAtLeast(0L)
                timerRemainingMs = nextVal
                if (nextVal == 0L) {
                    timerRunning = false
                    timerFinished = true
                    timerChimeActive = true
                }
            }
        }
    }

    val nextActiveAlarm = remember(alarms) {
        alarms
            .filter { it.enabled }
            .minByOrNull { it.hour24 * 60 + it.minute }
    }

    if (bedsideMode) {
        PlayBookBedsideModeOverlay(
            now = now,
            nextAlarm = nextActiveAlarm,
            onExit = { bedsideMode = false }
        )
        return
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF171B22), PlayBookColors.ObsidianBase)
                )
            )
    ) {
        // ============================================================
        // LEFT SHOWCASE PANE (~55% width): Analog + Digital Desk Clock
        // ============================================================
        Column(
            modifier = Modifier
                .weight(0.55f)
                .fillMaxHeight()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF1E242E), Color(0xFF101319), Color(0xFF0A0C0F))
                    )
                )
        ) {
            // Subtle metallic top header bar for Left Pane
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF252B35), Color(0xFF151920))
                        )
                    )
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Clock",
                        style = PlayBookTypography.PanelTitle
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF11151C))
                            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = ZoneId.systemDefault().id.substringAfterLast('/').replace('_', ' '),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = PlayBookColors.TextSilver
                        )
                    }
                }

                // Clock Face Toggle (Analog | Digital Flip) + Bedside Mode button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayBookClockFaceToggle(
                        selected = faceStyle,
                        onSelect = { faceStyle = it }
                    )
                    PlayBookBedsideToggleButton(
                        onClick = { bedsideMode = true }
                    )
                }
            }
            PlayBookDivider()

            // Main desk clock showcase content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Responsive Analog Dial OR Mechanical Split-Flap Flip Clock
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (faceStyle == ClockFaceStyle.ANALOG) {
                        val dialSize = minOf(maxWidth, maxHeight).coerceIn(130.dp, 310.dp)
                        PlayBookDeskAnalogClock(
                            now = now,
                            modifier = Modifier.size(dialSize)
                        )
                    } else {
                        PlayBookDigitalFlipClock(
                            now = now,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Recessed digital readout underneath
                PlayBookRecessedDigitalReadout(
                    now = now,
                    nextAlarm = nextActiveAlarm,
                    modifier = Modifier.fillMaxWidth(0.92f)
                )
            }
        }

        // Crisp 1dp beveled vertical separator
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(PlayBookColors.BevelHighlight.copy(alpha = 0.45f))
        )

        // ============================================================
        // RIGHT CONTROL PANE (~45% width): Tabs + Functional Controls
        // ============================================================
        Column(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight()
                .background(PlayBookColors.PanelDetail)
        ) {
            // Metallic Tab Strip
            PlayBookClockTabStrip(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )

            // Active Tab Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    ClockTab.ALARMS -> AlarmsTabContent(
                        alarms = alarms,
                        showAddForm = showAddAlarm,
                        onOpenAddForm = { showAddAlarm = true },
                        onCloseAddForm = { showAddAlarm = false },
                        onToggleAlarm = { id ->
                            alarms = alarms.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
                        },
                        onDeleteAlarm = { id ->
                            alarms = alarms.filterNot { it.id == id }
                        },
                        onCreateAlarm = { hour24, minute, label, days ->
                            val created = PlayBookAlarm(
                                id = nextAlarmId++,
                                hour24 = hour24,
                                minute = minute,
                                label = label.ifBlank { "Alarm" },
                                enabled = true,
                                repeatDays = days
                            )
                            alarms = (alarms + created).sortedBy { it.hour24 * 60 + it.minute }
                            showAddAlarm = false
                        },
                        onSetSystemAlarm = { hour24, minute, label ->
                            launchSystemAlarm(hour24, minute, label)
                        }
                    )

                    ClockTab.WORLD -> WorldClockTabContent(
                        localNow = now,
                        cities = ClockDefaults.worldCities
                    )

                    ClockTab.STOPWATCH -> StopwatchTabContent(
                        elapsedMs = swElapsedMs,
                        running = swRunning,
                        laps = swLaps,
                        onStartPause = { swRunning = !swRunning },
                        onLap = {
                            if (swRunning) {
                                val prevTotal = swLaps.firstOrNull()?.totalMs ?: 0L
                                val lap = StopwatchLap(
                                    number = swLaps.size + 1,
                                    splitMs = (swElapsedMs - prevTotal).coerceAtLeast(0L),
                                    totalMs = swElapsedMs
                                )
                                swLaps = listOf(lap) + swLaps
                            }
                        },
                        onReset = {
                            swRunning = false
                            swElapsedMs = 0L
                            swLaps = emptyList()
                        }
                    )

                    ClockTab.TIMER -> TimerTabContent(
                        totalMs = timerTotalMs,
                        remainingMs = timerRemainingMs,
                        running = timerRunning,
                        finished = timerFinished,
                        chimePlaying = timerChimeActive,
                        onSelectPreset = { minutes ->
                            timerRunning = false
                            timerFinished = false
                            timerChimeActive = false
                            val ms = minutes * 60L * 1000L
                            timerTotalMs = ms
                            timerRemainingMs = ms
                        },
                        onAdjustSeconds = { deltaSec ->
                            if (!timerRunning) {
                                timerFinished = false
                                timerChimeActive = false
                                val currentSec = (timerTotalMs / 1000L).toInt()
                                val nextSec = (currentSec + deltaSec).coerceIn(10, 99 * 60 + 59)
                                timerTotalMs = nextSec * 1000L
                                timerRemainingMs = timerTotalMs
                            }
                        },
                        onStartPause = {
                            if (timerFinished) {
                                timerFinished = false
                                timerChimeActive = false
                                timerRemainingMs = timerTotalMs
                                timerRunning = true
                            } else if (timerRemainingMs > 0L) {
                                timerRunning = !timerRunning
                            }
                        },
                        onReset = {
                            timerRunning = false
                            timerFinished = false
                            timerChimeActive = false
                            timerRemainingMs = timerTotalMs
                        },
                        onStopSound = {
                            timerChimeActive = false
                        },
                        onDismissFinished = {
                            timerChimeActive = false
                            timerFinished = false
                            timerRemainingMs = timerTotalMs
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayBookClockFaceToggle(
    selected: ClockFaceStyle,
    onSelect: (ClockFaceStyle) -> Unit
) {
    Row(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF0E1218))
            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(5.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClockFaceStyle.entries.forEach { style ->
            val isSelected = style == selected
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (isSelected) {
                            Brush.verticalGradient(listOf(Color(0xFF1D9BD6), Color(0xFF006EA6)))
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .clickable { onSelect(style) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = style.label,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) Color.White else PlayBookColors.TextSilver,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun PlayBookBedsideToggleButton(
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF394250), Color(0xFF232832), Color(0xFF181C24))
                )
            )
            .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Bedtime,
            contentDescription = "Bedside Mode",
            tint = PlayBookColors.PlayBookCyan,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Bedside Mode",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = PlayBookColors.TextBright
        )
    }
}

@Composable
private fun PlayBookClockTabStrip(
    selectedTab: ClockTab,
    onSelectTab: (ClockTab) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF262C36), Color(0xFF151920))
                    )
                )
        ) {
            ClockTab.entries.forEachIndexed { idx, tab ->
                val selected = tab == selectedTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (selected) {
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF131820), Color(0xFF1A2533))
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF282E39), Color(0xFF191D25))
                                )
                            }
                        )
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) PlayBookColors.TextBright else PlayBookColors.TextSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Bottom cyan active glow bar
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(PlayBookColors.PlayBookCyan)
                        )
                    }
                    // Subtle right tab separator
                    if (idx < ClockTab.entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .width(1.dp)
                                .height(24.dp)
                                .background(PlayBookColors.BevelBorder)
                        )
                    }
                }
            }
        }
        PlayBookDivider()
    }
}

// =========================================================================
// TAB 1: ALARMS
// =========================================================================

@Composable
private fun AlarmsTabContent(
    alarms: List<PlayBookAlarm>,
    showAddForm: Boolean,
    onOpenAddForm: () -> Unit,
    onCloseAddForm: () -> Unit,
    onToggleAlarm: (Int) -> Unit,
    onDeleteAlarm: (Int) -> Unit,
    onCreateAlarm: (hour24: Int, minute: Int, label: String, days: Set<Int>) -> Unit,
    onSetSystemAlarm: (hour24: Int, minute: Int, label: String) -> Unit
) {
    val activeCount = alarms.count { it.enabled }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header strip with active count, System Alarm intent trigger, and + Add Alarm button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SCHEDULED ALARMS",
                    style = PlayBookTypography.SectionCap
                )
                Text(
                    text = "$activeCount armed · ${alarms.size} total",
                    style = PlayBookTypography.Caption,
                    fontSize = 11.sp
                )
            }
            // Real Android System Alarm button (AlarmClock.ACTION_SET_ALARM)
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF343B47), Color(0xFF212630), Color(0xFF171B22))
                        )
                    )
                    .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(5.dp))
                    .clickable {
                        val target = alarms.firstOrNull { it.enabled } ?: alarms.firstOrNull()
                        if (target != null) {
                            onSetSystemAlarm(target.hour24, target.minute, target.label)
                        } else {
                            onSetSystemAlarm(7, 0, "PlayBook Alarm")
                        }
                    }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AlarmAdd,
                    contentDescription = "Set System Alarm",
                    tint = PlayBookColors.PlayBookCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "System",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.TextBright,
                    maxLines = 1
                )
            }
            PlayBookBevelButton(
                text = if (showAddForm) "Close" else "+ Add",
                onClick = { if (showAddForm) onCloseAddForm() else onOpenAddForm() },
                accent = !showAddForm,
                modifier = Modifier
                    .width(78.dp)
                    .height(34.dp)
            )
        }

        if (showAddForm) {
            AddAlarmCreatorCard(
                onSave = onCreateAlarm,
                onCancel = onCloseAddForm
            )
        }

        if (alarms.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = null,
                        tint = PlayBookColors.TextDim,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No alarms configured",
                        style = PlayBookTypography.Body,
                        color = PlayBookColors.TextSilver
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmRowCard(
                        alarm = alarm,
                        onToggle = { onToggleAlarm(alarm.id) },
                        onSendToSystem = { onSetSystemAlarm(alarm.hour24, alarm.minute, alarm.label) },
                        onDelete = { onDeleteAlarm(alarm.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AddAlarmCreatorCard(
    onSave: (hour24: Int, minute: Int, label: String, days: Set<Int>) -> Unit,
    onCancel: () -> Unit
) {
    var hour12 by remember { mutableIntStateOf(7) }
    var minute by remember { mutableIntStateOf(0) }
    var isPm by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F2530), Color(0xFF151922))
                )
            )
            .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "NEW ALARM",
            style = PlayBookTypography.SectionCap
        )

        // Hour / Minute stepper + AM/PM toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hour stepper
            TimeStepperBox(
                title = "HR",
                valueText = String.format(Locale.US, "%02d", hour12),
                onDecrement = { hour12 = if (hour12 <= 1) 12 else hour12 - 1 },
                onIncrement = { hour12 = if (hour12 >= 12) 1 else hour12 + 1 },
                modifier = Modifier.weight(1f)
            )
            Text(
                text = ":",
                fontFamily = FontFamily.Monospace,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.PlayBookCyan
            )
            // Minute stepper (steps by 5m for quick tablet input)
            TimeStepperBox(
                title = "MIN",
                valueText = String.format(Locale.US, "%02d", minute),
                onDecrement = { minute = (minute + 55) % 60 },
                onIncrement = { minute = (minute + 5) % 60 },
                modifier = Modifier.weight(1f)
            )

            // AM / PM metallic toggle
            Column(
                modifier = Modifier.width(54.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SmallBevelToggleChip(
                    label = "AM",
                    selected = !isPm,
                    onClick = { isPm = false },
                    modifier = Modifier.fillMaxWidth()
                )
                SmallBevelToggleChip(
                    label = "PM",
                    selected = isPm,
                    onClick = { isPm = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Label input
        PlayBookTextField(
            value = label,
            onValueChange = { label = it },
            placeholder = "Alarm label (e.g. Board Meeting)",
            modifier = Modifier.fillMaxWidth()
        )

        // Repeat day selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ClockDefaults.dayShortLabels.forEachIndexed { dayIndex, dayChar ->
                val active = dayIndex in selectedDays
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (active) {
                                Brush.verticalGradient(listOf(Color(0xFF1D9BD6), Color(0xFF006EA6)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF2B313D), Color(0xFF1B1F28)))
                            }
                        )
                        .border(
                            1.dp,
                            if (active) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable {
                            selectedDays = if (active) selectedDays - dayIndex else selectedDays + dayIndex
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayChar,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else PlayBookColors.TextSilver
                    )
                }
            }
        }

        // Save / Cancel actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayBookBevelButton(
                text = "Cancel",
                onClick = onCancel,
                accent = false,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            )
            PlayBookBevelButton(
                text = "Save Alarm",
                onClick = {
                    val h24 = when {
                        !isPm && hour12 == 12 -> 0
                        isPm && hour12 == 12 -> 12
                        isPm -> hour12 + 12
                        else -> hour12
                    }
                    onSave(h24, minute, label.trim(), selectedDays)
                },
                accent = true,
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            )
        }
    }
}

@Composable
private fun TimeStepperBox(
    title: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF0E1117))
            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(5.dp))
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PlayBookBevelKey(
            label = "−",
            onClick = onDecrement,
            style = PlayBookKeyStyle.DIGIT_GRAPHITE,
            fontSize = 15.sp,
            cornerRadius = 4.dp,
            modifier = Modifier.size(30.dp)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = PlayBookColors.TextDim
            )
            Text(
                text = valueText,
                fontFamily = FontFamily.Monospace,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.TextBright
            )
        }
        PlayBookBevelKey(
            label = "+",
            onClick = onIncrement,
            style = PlayBookKeyStyle.DIGIT_GRAPHITE,
            fontSize = 15.sp,
            cornerRadius = 4.dp,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun SmallBevelToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(Color(0xFF1AA7E8), Color(0xFF006EA6)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF2B313D), Color(0xFF1A1E26)))
                }
            )
            .border(
                1.dp,
                if (selected) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else PlayBookColors.TextSilver
        )
    }
}

@Composable
private fun AlarmRowCard(
    alarm: PlayBookAlarm,
    onToggle: () -> Unit,
    onSendToSystem: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (alarm.enabled) {
                        listOf(Color(0xFF212834), Color(0xFF171C24))
                    } else {
                        listOf(Color(0xFF191D24), Color(0xFF13161C))
                    }
                )
            )
            .border(
                1.dp,
                if (alarm.enabled) PlayBookColors.PlayBookCyan.copy(alpha = 0.50f) else PlayBookColors.BevelBorder,
                RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left active status rail
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (alarm.enabled) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder)
        )

        // Time + label + repeat days
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = alarm.formattedTime,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 23.sp,
                    color = if (alarm.enabled) PlayBookColors.TextBright else PlayBookColors.TextDim
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = alarm.amPm,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (alarm.enabled) PlayBookColors.PlayBookCyan else PlayBookColors.TextDim,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Text(
                text = alarm.label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (alarm.enabled) PlayBookColors.TextSilver else PlayBookColors.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = alarm.repeatSummary,
                fontSize = 10.sp,
                color = if (alarm.enabled) PlayBookColors.PlayBookCyan.copy(alpha = 0.85f) else PlayBookColors.TextDim
            )
        }

        // Custom Metallic ON/OFF switch
        PlayBookMetallicSwitch(
            checked = alarm.enabled,
            onToggle = onToggle
        )

        // Push to Android System Clock button
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF141820))
                .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(4.dp))
                .clickable(onClick = onSendToSystem),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AlarmAdd,
                contentDescription = "Set in System Clock",
                tint = PlayBookColors.PlayBookCyan,
                modifier = Modifier.size(15.dp)
            )
        }

        // Subtle delete icon
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF141820))
                .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(4.dp))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete Alarm",
                tint = PlayBookColors.TextDim,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun PlayBookMetallicSwitch(
    checked: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(58.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (checked) {
                        listOf(Color(0xFF005784), Color(0xFF0088C7))
                    } else {
                        listOf(Color(0xFF0D1015), Color(0xFF1A1E26))
                    }
                )
            )
            .border(
                1.dp,
                if (checked) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                RoundedCornerShape(5.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggle
            )
            .padding(2.dp)
    ) {
        Text(
            text = if (checked) "ON" else "OFF",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            color = if (checked) Color.White else PlayBookColors.TextDim,
            modifier = Modifier
                .align(if (checked) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 5.dp)
        )
        // Brushed metallic bevel thumb
        Box(
            modifier = Modifier
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .width(24.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF6B7586), Color(0xFF3E4552), Color(0xFF282D36))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
        )
    }
}

// =========================================================================
// TAB 2: WORLD CLOCK
// =========================================================================

@Composable
private fun WorldClockTabContent(
    localNow: ZonedDateTime,
    cities: List<WorldCity>
) {
    val localOffsetSeconds = localNow.offset.totalSeconds

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = PlayBookColors.PlayBookCyan,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "WORLD TIME ZONES",
                    style = PlayBookTypography.SectionCap
                )
            }
            Text(
                text = "${cities.size} cities · Live",
                style = PlayBookTypography.Caption,
                fontSize = 11.sp
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(cities, key = { it.id }) { city ->
                val cityTime = localNow.withZoneSameInstant(city.zoneId)
                val isDaytime = cityTime.hour in 6..17
                val utcOffsetHours = cityTime.offset.totalSeconds / 3600
                val utcOffsetLabel = when {
                    utcOffsetHours == 0 -> "UTC+0"
                    utcOffsetHours > 0 -> "UTC+$utcOffsetHours"
                    else -> "UTC$utcOffsetHours"
                }
                val diffHours = (cityTime.offset.totalSeconds - localOffsetSeconds) / 3600
                val relDiff = when {
                    diffHours == 0 -> "Local"
                    diffHours > 0 -> "+${diffHours}h"
                    else -> "${diffHours}h"
                }
                val dayRelation = when {
                    cityTime.toLocalDate().isAfter(localNow.toLocalDate()) -> "Tomorrow"
                    cityTime.toLocalDate().isBefore(localNow.toLocalDate()) -> "Yesterday"
                    else -> "Today"
                }
                val timeStr = cityTime.format(DateTimeFormatter.ofPattern("hh:mm", Locale.US))
                val amPm = if (cityTime.hour < 12) "AM" else "PM"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF202530), Color(0xFF151921))
                            )
                        )
                        .border(
                            1.dp,
                            if (city.isHq) PlayBookColors.PlayBookCyan.copy(alpha = 0.55f) else PlayBookColors.BevelBorder,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mini live analog dial
                    PlayBookMiniAnalogClock(
                        cityTime = cityTime,
                        isDaytime = isDaytime,
                        modifier = Modifier.size(40.dp)
                    )

                    // City details + UTC offset + Day/Night
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = city.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayBookColors.TextBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (city.isHq) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(PlayBookColors.PlayBookBlueDeep)
                                        .border(1.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(3.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "HQ",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isDaytime) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
                                contentDescription = if (isDaytime) "Day" else "Night",
                                tint = if (isDaytime) PlayBookColors.AmberOrangeTop else PlayBookColors.PlayBookCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$utcOffsetLabel · $dayRelation ($relDiff)",
                                fontSize = 11.sp,
                                color = PlayBookColors.TextSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Digital readout on right
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = timeStr,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = PlayBookColors.TextBright
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = amPm,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDaytime) PlayBookColors.AmberOrangeTop else PlayBookColors.PlayBookCyan,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Text(
                            text = if (isDaytime) "DAY" else "NIGHT",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = PlayBookColors.TextDim
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 3: STOPWATCH
// =========================================================================

@Composable
private fun StopwatchTabContent(
    elapsedMs: Long,
    running: Boolean,
    laps: List<StopwatchLap>,
    onStartPause: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit
) {
    val fastestLapId = remember(laps) {
        if (laps.size >= 2) laps.minByOrNull { it.splitMs }?.number else null
    }
    val slowestLapId = remember(laps) {
        if (laps.size >= 2) laps.maxByOrNull { it.splitMs }?.number else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Recessed LCD Readout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF090B0E), Color(0xFF11151C))
                    )
                )
                .border(
                    1.dp,
                    if (running) PlayBookColors.PlayBookCyan.copy(alpha = 0.65f) else PlayBookColors.BevelBorder,
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CHRONOGRAPH",
                    style = PlayBookTypography.SectionCap,
                    fontSize = 10.sp
                )
                Text(
                    text = when {
                        running -> "● RUNNING"
                        elapsedMs > 0L -> "❚❚ PAUSED"
                        else -> "READY"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = when {
                        running -> PlayBookColors.StatusGreen
                        elapsedMs > 0L -> PlayBookColors.AmberOrangeTop
                        else -> PlayBookColors.TextDim
                    }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ClockDefaults.formatStopwatch(elapsedMs),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 40.sp,
                letterSpacing = 1.sp,
                color = PlayBookColors.TextBright
            )
        }

        // Control buttons row (Start/Pause, Lap, Reset)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayBookBevelButton(
                text = if (running) "Pause" else if (elapsedMs > 0L) "Resume" else "Start",
                onClick = onStartPause,
                accent = !running,
                modifier = Modifier
                    .weight(1.2f)
                    .height(38.dp)
            )
            PlayBookBevelButton(
                text = "Lap",
                onClick = onLap,
                accent = false,
                modifier = Modifier
                    .weight(0.9f)
                    .height(38.dp)
            )
            PlayBookBevelKey(
                label = "Reset",
                onClick = onReset,
                style = if (elapsedMs > 0L && !running) PlayBookKeyStyle.CLEAR_COPPER else PlayBookKeyStyle.FUNCTION_SLATE,
                fontSize = 13.sp,
                cornerRadius = 5.dp,
                modifier = Modifier
                    .weight(0.9f)
                    .height(38.dp)
            )
        }

        // Lap History Table
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0E1117))
                .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(6.dp))
        ) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF222730), Color(0xFF171B22)))
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "LAP",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = PlayBookColors.TextDim,
                    modifier = Modifier.weight(0.7f)
                )
                Text(
                    text = "SPLIT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = PlayBookColors.TextDim,
                    modifier = Modifier.weight(1.15f)
                )
                Text(
                    text = "TOTAL",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = PlayBookColors.TextDim,
                    modifier = Modifier.weight(1.15f)
                )
            }
            PlayBookDivider()

            if (laps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Press Start and tap Lap to record splits",
                        style = PlayBookTypography.Caption,
                        color = PlayBookColors.TextDim
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(laps, key = { it.number }) { lap ->
                        val splitColor = when (lap.number) {
                            fastestLapId -> PlayBookColors.StatusGreen
                            slowestLapId -> PlayBookColors.AmberOrangeTop
                            else -> PlayBookColors.PlayBookCyan
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "#%02d", lap.number),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlayBookColors.TextSilver,
                                modifier = Modifier.weight(0.7f)
                            )
                            Text(
                                text = ClockDefaults.formatStopwatch(lap.splitMs),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = splitColor,
                                modifier = Modifier.weight(1.15f)
                            )
                            Text(
                                text = ClockDefaults.formatStopwatch(lap.totalMs),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = PlayBookColors.TextBright,
                                modifier = Modifier.weight(1.15f)
                            )
                        }
                        PlayBookDivider(color = PlayBookColors.BevelBorder.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 4: TIMER
// =========================================================================

@Composable
private fun TimerTabContent(
    totalMs: Long,
    remainingMs: Long,
    running: Boolean,
    finished: Boolean,
    chimePlaying: Boolean,
    onSelectPreset: (minutes: Int) -> Unit,
    onAdjustSeconds: (deltaSec: Int) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onStopSound: () -> Unit,
    onDismissFinished: () -> Unit
) {
    val progress = if (totalMs > 0L) (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val presets = listOf(1, 5, 10, 25)
    val totalMinutes = (totalMs / 60_000L).toInt()
    val totalSecondsPart = ((totalMs % 60_000L) / 1000L).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Recessed Countdown Display + Live Progress Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF090B0E), Color(0xFF12161E))
                    )
                )
                .border(
                    1.dp,
                    when {
                        finished -> PlayBookColors.AlertCrimson
                        running -> PlayBookColors.PlayBookCyan.copy(alpha = 0.7f)
                        else -> PlayBookColors.BevelBorder
                    },
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COUNTDOWN TIMER",
                    style = PlayBookTypography.SectionCap,
                    fontSize = 10.sp
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = if (finished) PlayBookColors.AlertCrimson else PlayBookColors.PlayBookCyan
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = ClockDefaults.formatTimer(remainingMs),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 42.sp,
                letterSpacing = 1.5.sp,
                color = if (finished) PlayBookColors.AlertCrimson else PlayBookColors.TextBright
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Metallic recessed progress track + cyan glowing fill
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val r = 4.dp.toPx()
                // Track
                drawRoundRect(
                    color = Color(0xFF1B202A),
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
                // Active fill
                val fillW = (size.width * progress).coerceAtLeast(0f)
                if (fillW > 1f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(PlayBookColors.PlayBookBlueDeep, PlayBookColors.PlayBookCyan)
                        ),
                        size = Size(fillW, size.height),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
            }
        }

        // Finished "Time's Up!" audible alert banner with Stop Sound + Dismiss
        if (finished) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(PlayBookColors.AlertCrimson.copy(alpha = 0.25f))
                    .border(1.dp, PlayBookColors.AlertCrimson, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = "Time's Up",
                    tint = Color(0xFFFFD4D4),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "TIME'S UP!",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFFFFE5E5),
                    modifier = Modifier.weight(1f)
                )
                if (chimePlaying) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFD96D00))
                            .clickable(onClick = onStopSound)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Stop Sound",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Stop Sound",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(PlayBookColors.AlertCrimson)
                        .clickable(onClick = onDismissFinished)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Dismiss",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        // Preset duration chips (1m, 5m, 10m, 25m)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "QUICK PRESETS",
                style = PlayBookTypography.SectionCap,
                fontSize = 10.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { mins ->
                    val isSelected = !running && totalMs == mins * 60_000L
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(Color(0xFF1D9BD6), Color(0xFF006EA6)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF343B47), Color(0xFF1E232C)))
                                }
                            )
                            .border(
                                1.dp,
                                if (isSelected) PlayBookColors.PlayBookCyan else PlayBookColors.BevelBorder,
                                RoundedCornerShape(5.dp)
                            )
                            .clickable { onSelectPreset(mins) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${mins}m",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else PlayBookColors.TextBright
                        )
                    }
                }
            }
        }

        // Custom Minute / Second Steppers
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "CUSTOM DURATION",
                style = PlayBookTypography.SectionCap,
                fontSize = 10.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimeStepperBox(
                    title = "MIN",
                    valueText = String.format(Locale.US, "%02d", totalMinutes),
                    onDecrement = { onAdjustSeconds(-60) },
                    onIncrement = { onAdjustSeconds(60) },
                    modifier = Modifier.weight(1f)
                )
                TimeStepperBox(
                    title = "SEC",
                    valueText = String.format(Locale.US, "%02d", totalSecondsPart),
                    onDecrement = { onAdjustSeconds(-10) },
                    onIncrement = { onAdjustSeconds(10) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Start / Pause & Reset controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayBookBevelButton(
                text = when {
                    running -> "Pause"
                    remainingMs < totalMs && remainingMs > 0L -> "Resume"
                    else -> "Start Timer"
                },
                onClick = onStartPause,
                accent = !running,
                modifier = Modifier
                    .weight(1.3f)
                    .height(40.dp)
            )
            PlayBookBevelKey(
                label = "Reset",
                onClick = onReset,
                style = PlayBookKeyStyle.CLEAR_COPPER,
                fontSize = 13.sp,
                cornerRadius = 5.dp,
                modifier = Modifier
                    .weight(0.7f)
                    .height(40.dp)
            )
        }
    }
}
