package com.lfa.bbplaybook.launcher

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ScreenLockLandscape
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookOrientationMode
import com.lfa.bbplaybook.designsystem.PlayBookWallpaperState
import com.lfa.bbplaybook.designsystem.PlayBookWallpaperStyle
import kotlin.math.roundToInt

internal data class PlayBookQuickControlsState(
    val airplaneMode: Boolean = false,
    val wifiEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = true,
    val rotationLocked: Boolean = false, // Unlocked by default so tablet rotates freely between Portrait & Landscape
    val soundEnabled: Boolean = true,
    val brightness: Float = 0.90f,
    val volume: Float = 0.72f,
    val fileSharingEnabled: Boolean = true,
    val wifiSharingEnabled: Boolean = true,
    val usbMacMode: Boolean = true,
    val bridgeEnabled: Boolean = true,
    val hdmiMode: String = "Automático (16:9)"
)

private enum class PlayBookSettingsSection(val label: String) {
    ABOUT("Acerca de"),
    AIRPLANE("Modo de avión"),
    WIFI("Wi-Fi"),
    UPDATES("Actualizaciones"),
    BLUETOOTH("Bluetooth"),
    BB_ID("BlackBerry ID"),
    ACCOUNTS("Cuentas"),
    BRIDGE("BlackBerry Bridge"),
    MOBILE_NET("Internet móvil"),
    DISPLAY("Pantalla"),
    HDMI("HDMI"),
    SOUNDS("Sonidos y notificaciones"),
    STORAGE("Almacenamiento y uso compartido"),
    DEFAULT_HOME("Launcher predeterminado")
}

@Composable
internal fun PlayBookQuickControlsOverlay(
    openFraction: Float,
    state: PlayBookQuickControlsState,
    orientationMode: PlayBookOrientationMode,
    hasAccelerometer: Boolean,
    installedAppsCount: Int,
    isDefaultLauncher: Boolean,
    currentHomeLabel: String,
    onOrientationModeChange: (PlayBookOrientationMode) -> Unit,
    onQuickRotateToggle: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    onStateChange: (PlayBookQuickControlsState) -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clamped = openFraction.coerceIn(0f, 1f)
    if (clamped <= 0.002f) return

    var panelHeightPx by remember { mutableFloatStateOf(900f) }
    val sidebarScrollState = rememberScrollState()
    val detailScrollState = rememberScrollState()
    val currentClamped by rememberUpdatedState(clamped)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    val settingsNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val p = currentClamped
                if (p < 0.998f) {
                    currentOnDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                if (p >= 0.998f && available.y < 0f && !detailScrollState.canScrollForward) {
                    currentOnDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f) {
                    currentOnDragDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentClamped in 0.002f..0.998f) {
                    currentOnDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(settingsNestedScroll)
            .iosUnconsumedVerticalDrag(
                canEngage = { _, _ -> true },
                onDragDelta = { _, dy -> currentOnDragDelta(dy) },
                onDragEnd = { _, vy -> currentOnDragEnd(vy) }
            )
    ) {
        // Translucent backdrop dimming smoothly with finger pull
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f * clamped))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Settings sheet sliding 1:1 from the top bezel with finger movement
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 86.dp)
                .onSizeChanged { sz ->
                    if (sz.height > 0) panelHeightPx = sz.height.toFloat()
                }
                .graphicsLayer {
                    translationY = -panelHeightPx * (1f - clamped)
                    alpha = (clamped * 2.2f).coerceIn(0f, 1f)
                }
        ) {
            PlayBookAuthenticSettingsWindow(
                state = state,
                orientationMode = orientationMode,
                hasAccelerometer = hasAccelerometer,
                installedAppsCount = installedAppsCount,
                isDefaultLauncher = isDefaultLauncher,
                currentHomeLabel = currentHomeLabel,
                sidebarScrollState = sidebarScrollState,
                detailScrollState = detailScrollState,
                onOrientationModeChange = onOrientationModeChange,
                onQuickRotateToggle = onQuickRotateToggle,
                onDefaultLauncherChanged = onDefaultLauncherChanged,
                onStateChange = onStateChange,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun PlayBookAuthenticSettingsWindow(
    state: PlayBookQuickControlsState,
    orientationMode: PlayBookOrientationMode,
    hasAccelerometer: Boolean,
    installedAppsCount: Int,
    isDefaultLauncher: Boolean,
    currentHomeLabel: String,
    sidebarScrollState: androidx.compose.foundation.ScrollState,
    detailScrollState: androidx.compose.foundation.ScrollState,
    onOrientationModeChange: (PlayBookOrientationMode) -> Unit,
    onQuickRotateToggle: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    onStateChange: (PlayBookQuickControlsState) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSection by remember { mutableStateOf(PlayBookSettingsSection.ABOUT) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .shadow(elevation = 20.dp, ambientColor = Color.Black, spotColor = Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        val isPortrait = maxHeight > maxWidth
        val sidebarWidth = if (isPortrait) 216.dp else 258.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // LEFT SIDEBAR: Authentic PlayBook warm metallic slate-grey vertical menu (#87868B -> #656469)
                Column(
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF88878C),
                                    Color(0xFF7B7A7F),
                                    Color(0xFF6B6A6F),
                                    Color(0xFF5D5C61)
                                )
                            )
                        )
                        .verticalScroll(sidebarScrollState)
                ) {
                    PlayBookSettingsSection.entries.forEach { section ->
                        PlayBookSettingsSidebarItem(
                            section = section,
                            selected = section == selectedSection,
                            onClick = { selectedSection = section }
                        )
                    }
                }

                // Vertical 1.dp dark-metallic seam between left sidebar and right light-silver content pane
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF47484C))
                )

                // RIGHT DETAIL PANE: Authentic PlayBook brushed light silver-white surface (#F6F8FA -> #DCE1E7)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFF6F8FA),
                                    Color(0xFFECEFF2),
                                    Color(0xFFE1E5EA),
                                    Color(0xFFD8DDE3)
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(detailScrollState)
                            .padding(horizontal = if (isPortrait) 20.dp else 32.dp, vertical = 20.dp)
                    ) {
                        when (selectedSection) {
                            PlayBookSettingsSection.ABOUT -> AboutSettingsDetail(
                                installedAppsCount = installedAppsCount,
                                isDefaultLauncher = isDefaultLauncher,
                                onOpenDefaultSection = { selectedSection = PlayBookSettingsSection.DEFAULT_HOME }
                            )
                            PlayBookSettingsSection.AIRPLANE -> AirplaneSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.WIFI -> WifiSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.UPDATES -> UpdatesSettingsDetail()
                            PlayBookSettingsSection.BLUETOOTH -> BluetoothSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.BB_ID -> BlackBerryIdSettingsDetail()
                            PlayBookSettingsSection.ACCOUNTS -> AccountsSettingsDetail()
                            PlayBookSettingsSection.BRIDGE -> BridgeSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.MOBILE_NET -> MobileNetSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.DISPLAY -> DisplaySettingsDetail(
                                state = state,
                                orientationMode = orientationMode,
                                hasAccelerometer = hasAccelerometer,
                                onOrientationModeChange = onOrientationModeChange,
                                onQuickRotateToggle = onQuickRotateToggle,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.HDMI -> HdmiSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.SOUNDS -> SoundsSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.STORAGE -> StorageSharingSettingsDetail(
                                state = state,
                                onStateChange = onStateChange
                            )
                            PlayBookSettingsSection.DEFAULT_HOME -> DefaultHomeSettingsDetail(
                                isDefaultLauncher = isDefaultLauncher,
                                currentHomeLabel = currentHomeLabel,
                                onDefaultLauncherChanged = onDefaultLauncherChanged
                            )
                        }
                    }

                    // Quick 1-Tap Rotate button + discreet Close X button at top-right of Settings window
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayBookBevelButton(
                            text = "↻ Girar",
                            onClick = onQuickRotateToggle,
                            accent = true,
                            modifier = Modifier.width(84.dp).height(28.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0x22000000))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar configuración",
                                tint = Color(0xFF4B5058),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Bottom subtle bezel edge of Settings window: swipe UP to close Settings smoothly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF45484E), Color(0xFF1D2026))
                        )
                    )
                    .pointerInput(Unit) {
                        var upDrag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { upDrag = 0f },
                            onVerticalDrag = { _, dy ->
                                if (dy < 0f) {
                                    upDrag += (-dy)
                                    if (upDrag > 22.dp.toPx()) onDismiss()
                                }
                            }
                        )
                    }
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
private fun PlayBookSettingsSidebarItem(
    section: PlayBookSettingsSection,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(
                    if (selected) {
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0AB2FA), Color(0xFF0095DF), Color(0xFF0080C6))
                        )
                    } else {
                        Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlayBookSettingsIconBadge(section = section)
            Text(
                text = section.label,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(if (selected) Color(0xFF00649E) else Color.White.copy(alpha = 0.12f))
        )
    }
}

@Composable
private fun PlayBookSettingsIconBadge(section: PlayBookSettingsSection) {
    when (section) {
        PlayBookSettingsSection.ABOUT -> {
            // Iconic dark/silver 7-pip emblem matching "Acerca de" in the real photo
            Canvas(modifier = Modifier.size(22.dp)) {
                val pw = 4.6.dp.toPx()
                val ph = 3.1.dp.toPx()
                val pts = listOf(
                    Offset(2.dp.toPx(), 4.dp.toPx()), Offset(1.5.dp.toPx(), 10.dp.toPx()),
                    Offset(8.dp.toPx(), 3.dp.toPx()), Offset(7.5.dp.toPx(), 9.dp.toPx()), Offset(7.dp.toPx(), 15.dp.toPx()),
                    Offset(14.5.dp.toPx(), 6.5.dp.toPx()), Offset(14.dp.toPx(), 12.5.dp.toPx())
                )
                pts.forEach { p ->
                    drawOval(color = Color(0xFF1A1E24), topLeft = p, size = Size(pw, ph))
                }
            }
        }
        PlayBookSettingsSection.AIRPLANE -> ColoredMiniSquareIcon(Color(0xFF3988D8), Icons.Filled.AirplanemodeActive)
        PlayBookSettingsSection.WIFI -> Icon(Icons.Filled.Wifi, contentDescription = null, tint = Color(0xFF9BE62E), modifier = Modifier.size(22.dp))
        PlayBookSettingsSection.UPDATES -> ColoredMiniSquareIcon(Color(0xFF1C8CD8), Icons.Filled.CloudDownload)
        PlayBookSettingsSection.BLUETOOTH -> ColoredMiniSquareIcon(Color(0xFF1E8AE8), Icons.Filled.Bluetooth, isCircle = true)
        PlayBookSettingsSection.BB_ID -> ColoredMiniSquareIcon(Color(0xFF2B3440), Icons.Filled.Person)
        PlayBookSettingsSection.ACCOUNTS -> ColoredMiniSquareIcon(Color(0xFFDCC99E), Icons.Filled.Mail, iconTint = Color(0xFF3A352A))
        PlayBookSettingsSection.BRIDGE -> ColoredMiniSquareIcon(Color(0xFF1590D6), Icons.Filled.Devices)
        PlayBookSettingsSection.MOBILE_NET -> Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Color(0xFF56E0C8), modifier = Modifier.size(22.dp))
        PlayBookSettingsSection.DISPLAY -> ColoredMiniSquareIcon(Color(0xFF16A0D8), Icons.Filled.Wallpaper)
        PlayBookSettingsSection.HDMI -> ColoredMiniSquareIcon(Color(0xFF2A9DF4), Icons.Filled.SettingsInputHdmi)
        PlayBookSettingsSection.SOUNDS -> Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color(0xFFF0553E), modifier = Modifier.size(22.dp))
        PlayBookSettingsSection.STORAGE -> ColoredMiniSquareIcon(Color(0xFF4E6278), Icons.Filled.FolderShared)
        PlayBookSettingsSection.DEFAULT_HOME -> ColoredMiniSquareIcon(Color(0xFF009CE6), Icons.Filled.Home)
    }
}

@Composable
private fun ColoredMiniSquareIcon(
    bg: Color,
    icon: ImageVector,
    isCircle: Boolean = false,
    iconTint: Color = Color.White
) {
    val shape = if (isCircle) CircleShape else RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(bg.copy(alpha = 0.95f), bg))
            )
            .border(0.6.dp, Color.White.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(14.dp))
    }
}

// ============================================================================
// RIGHT PANE: "Acerca de" (1:1 Match with Real Photo media_1797528009321_55df9b16.jpg)
// ============================================================================

@Composable
private fun AboutSettingsDetail(
    installedAppsCount: Int,
    isDefaultLauncher: Boolean,
    onOpenDefaultSection: () -> Unit
) {
    val categories = listOf("General", "Hardware", "Red", "Sistema")
    var categoryIdx by remember { mutableIntStateOf(0) }
    val selectedCategory = categories[categoryIdx]

    // Embossed 7-pip + "Acerca de" Header matching the real PlayBook Settings photo
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(bottom = 14.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 38.dp, height = 28.dp)) {
            val pw = 8.dp.toPx()
            val ph = 5.2.dp.toPx()
            val pts = listOf(
                Offset(2.dp.toPx(), 4.dp.toPx()), Offset(1.dp.toPx(), 13.dp.toPx()),
                Offset(13.dp.toPx(), 2.dp.toPx()), Offset(12.dp.toPx(), 11.dp.toPx()), Offset(11.dp.toPx(), 20.dp.toPx()),
                Offset(24.dp.toPx(), 7.dp.toPx()), Offset(23.dp.toPx(), 16.dp.toPx())
            )
            pts.forEach { p ->
                drawOval(color = Color.White.copy(alpha = 0.85f), topLeft = Offset(p.x, p.y + 1.2.dp.toPx()), size = Size(pw, ph))
                drawOval(color = Color(0xFF9EA5AF), topLeft = p, size = Size(pw, ph))
            }
        }
        Text(
            text = "Acerca de",
            fontSize = 28.sp,
            fontWeight = FontWeight.Light,
            color = Color(0xFF4E535B)
        )
    }

    // "Ver información sobre la tablet" + Beveled Silver Dropdown ("General ▾")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Ver información sobre la tablet",
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF474C54),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))

        // Iconic PlayBook metallic light-silver beveled dropdown button ("General | ▾")
        val dropShape = RoundedCornerShape(4.dp)
        Row(
            modifier = Modifier
                .width(164.dp)
                .height(34.dp)
                .clip(dropShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFF4F6F8), Color(0xFFDADFE6), Color(0xFFC9CFD8)))
                )
                .border(1.dp, Color(0xFFA2AAB5), dropShape)
                .clickable { categoryIdx = (categoryIdx + 1) % categories.size },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedCategory,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF343940),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color(0xFFAEB6C0))
            )
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(Color(0xFFD8DDE4), Color(0xFFB5BDC8)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Cambiar categoría",
                    tint = Color(0xFF464C54),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    LightEtchedDivider()

    // Key-value info rows matching the real photo's exact typography, spacing, and etched dividers
    val rows = when (selectedCategory) {
        "General" -> listOf(
            "BlackBerry ID" to "loro380@gmail.com",
            "Modelo" to "BlackBerry PlayBook",
            "Versión del SO" to "2.1.0.1917",
            "Número de serie" to "1344-4559-3754",
            "Aplicaciones" to "${installedAppsCount + 9}",
            "Música" to "504",
            "Vídeos" to "7",
            "Launcher predeterminado" to if (isDefaultLauncher) "Activo (BB PlayBook)" else "Tocar para activar ★"
        )
        "Hardware" -> listOf(
            "Arquitectura" to "ARM64 Tablet OS",
            "Pantalla" to "Widescreen HD · Giro 360°",
            "Audio" to "Estéreo integrado",
            "Salida de vídeo" to "Micro-HDMI 1080p",
            "Sensores" to "Acelerómetro y Giroscopio"
        )
        "Red" -> listOf(
            "Wi-Fi" to "Conectado (192.168.1.x)",
            "Bluetooth" to "Listo para Bridge",
            "Uso compartido SMB" to "Activado (Puerto 445)",
            "Modo USB" to "Conectarse a Mac (ECM)"
        )
        else -> listOf(
            "Interfaz" to "BlackBerry PlayBook OS 2.1",
            "Barra de Android" to "Oculta (Modo Inmersivo)",
            "Navegación" to "Deslizamiento completo",
            "Rotación" to "Horizontal y Vertical libre"
        )
    }

    rows.forEach { (label, value) ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (label == "Launcher predeterminado") Modifier.clickable(onClick = onOpenDefaultSection) else Modifier
                )
                .padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF5D636C)
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (label == "Launcher predeterminado" && !isDefaultLauncher) Color(0xFF007CC6) else Color(0xFF2D3238),
                textAlign = TextAlign.End
            )
        }
        LightEtchedDivider()
    }
}

// ============================================================================
// OTHER PLAYBOOK SETTINGS SECTIONS (Light Brushed Silver Theme)
// ============================================================================

@Composable
private fun SettingsLightHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(bottom = 14.dp)) {
        Text(
            text = title,
            fontSize = 26.sp,
            fontWeight = FontWeight.Light,
            color = Color(0xFF4A4F57)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            fontSize = 13.sp,
            color = Color(0xFF666D77)
        )
    }
    LightEtchedDivider()
}

@Composable
private fun LightEtchedDivider() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFC9CFD8)))
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.78f)))
}

@Composable
private fun PlayBookLightToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color(0xFF2F343B))
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, fontSize = 12.sp, color = Color(0xFF6A717B))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        PlayBookMetallicSwitch(checked = checked, onClick = { onCheckedChange(!checked) })
    }
    LightEtchedDivider()
}

@Composable
private fun PlayBookMetallicSwitch(
    checked: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .width(74.dp)
            .height(28.dp)
            .clip(shape)
            .background(
                if (checked) Brush.verticalGradient(listOf(Color(0xFF009CE6), Color(0xFF0072B5)))
                else Brush.verticalGradient(listOf(Color(0xFF9EA5B0), Color(0xFF7D848F)))
            )
            .border(1.dp, Color(0xFF5D6570), shape)
            .clickable(onClick = onClick)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checked) {
            Text(
                text = "SÍ",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFD5DCE4))))
            )
        } else {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFD5DCE4))))
            )
            Text(
                text = "NO",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AirplaneSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    SettingsLightHeader("Modo de avión", "Desactiva temporalmente Wi-Fi y Bluetooth.")
    PlayBookLightToggleRow(
        title = "Modo de avión",
        subtitle = if (state.airplaneMode) "Conexiones inalámbricas desactivadas" else "Radios activas",
        checked = state.airplaneMode,
        onCheckedChange = { enabled ->
            onStateChange(
                state.copy(
                    airplaneMode = enabled,
                    wifiEnabled = if (enabled) false else state.wifiEnabled,
                    bluetoothEnabled = if (enabled) false else state.bluetoothEnabled
                )
            )
        }
    )
}

@Composable
private fun WifiSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    val context = LocalContext.current
    SettingsLightHeader("Wi-Fi", "Gestiona redes inalámbricas y ajustes del sistema.")
    PlayBookLightToggleRow(
        title = "Wi-Fi",
        subtitle = if (state.wifiEnabled) "Conectado · Red local 5 GHz" else "Desactivado",
        checked = state.wifiEnabled,
        onCheckedChange = { onStateChange(state.copy(wifiEnabled = it, airplaneMode = if (it) false else state.airplaneMode)) }
    )
    Spacer(modifier = Modifier.height(14.dp))
    PlayBookBevelButton(
        text = "Abrir ajustes Wi-Fi de Android",
        onClick = {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
        accent = true,
        modifier = Modifier.width(240.dp).height(36.dp)
    )
}

@Composable
private fun UpdatesSettingsDetail() {
    var checkedNow by remember { mutableStateOf(false) }
    SettingsLightHeader("Actualizaciones de software", "BlackBerry Tablet OS 2.1.0.1917")
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text = if (checkedNow) "Tu tablet ya tiene la última versión disponible (2.1.0.1917)."
        else "Versión instalada: 2.1.0.1917 · Suite PlayBook Android nativa.",
        fontSize = 14.sp,
        color = Color(0xFF3D434B)
    )
    Spacer(modifier = Modifier.height(16.dp))
    PlayBookBevelButton(
        text = if (checkedNow) "✓ Actualizado" else "Buscar actualizaciones",
        onClick = { checkedNow = true },
        accent = true,
        modifier = Modifier.width(210.dp).height(36.dp)
    )
}

@Composable
private fun BluetoothSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    val context = LocalContext.current
    SettingsLightHeader("Bluetooth", "Conecta auriculares, teclados y BlackBerry Bridge.")
    PlayBookLightToggleRow(
        title = "Bluetooth",
        subtitle = if (state.bluetoothEnabled) "Visible como BlackBerry PlayBook" else "Desactivado",
        checked = state.bluetoothEnabled,
        onCheckedChange = { onStateChange(state.copy(bluetoothEnabled = it)) }
    )
    Spacer(modifier = Modifier.height(14.dp))
    PlayBookBevelButton(
        text = "Abrir ajustes Bluetooth",
        onClick = {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
        accent = true,
        modifier = Modifier.width(220.dp).height(36.dp)
    )
}

@Composable
private fun BlackBerryIdSettingsDetail() {
    SettingsLightHeader("BlackBerry ID", "Identidad unificada de servicios y aplicaciones.")
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Usuario", fontSize = 14.sp, color = Color(0xFF5D636C))
        Text("loro380@gmail.com", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF2B3036))
    }
    LightEtchedDivider()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Estado", fontSize = 14.sp, color = Color(0xFF5D636C))
        Text("Conectado", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A8245))
    }
    LightEtchedDivider()
}

@Composable
private fun AccountsSettingsDetail() {
    SettingsLightHeader("Cuentas", "Correo, calendario y contactos sincronizados.")
    listOf(
        "BlackBerry Hub / Mensajes" to "Sincronización activa",
        "Google / Correo IMAP" to "Conectado",
        "Calendario y Contactos" to "Actualizado hoy"
    ).forEach { (k, v) ->
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(k, fontSize = 14.sp, color = Color(0xFF333840), fontWeight = FontWeight.Medium)
            Text(v, fontSize = 13.sp, color = Color(0xFF5E6670))
        }
        LightEtchedDivider()
    }
}

@Composable
private fun BridgeSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    SettingsLightHeader("BlackBerry Bridge", "Vincula tu teléfono BlackBerry Z30 o Android.")
    PlayBookLightToggleRow(
        title = "BlackBerry Bridge",
        subtitle = if (state.bridgeEnabled) "Listo para conectar con tu teléfono" else "Desactivado",
        checked = state.bridgeEnabled,
        onCheckedChange = { onStateChange(state.copy(bridgeEnabled = it)) }
    )
}

@Composable
private fun MobileNetSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    SettingsLightHeader("Internet móvil", "Conexión compartida mediante punto de acceso.")
    PlayBookLightToggleRow(
        title = "Conectar mediante Wi-Fi / Hotspot",
        subtitle = "Usa los datos del teléfono vinculado cuando no haya Wi-Fi",
        checked = state.wifiEnabled,
        onCheckedChange = { onStateChange(state.copy(wifiEnabled = it)) }
    )
}

@Composable
private fun DisplaySettingsDetail(
    state: PlayBookQuickControlsState,
    orientationMode: PlayBookOrientationMode,
    hasAccelerometer: Boolean,
    onOrientationModeChange: (PlayBookOrientationMode) -> Unit,
    onQuickRotateToggle: () -> Unit,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    SettingsLightHeader(
        title = "Pantalla",
        subtitle = if (hasAccelerometer) {
            "Rotación automática 360° o giro manual en 1 toque, brillo y fondo."
        } else {
            "Giro instantáneo Horizontal / Vertical en 1 toque (esta tablet no expone sensor acelerómetro al sistema)."
        }
    )

    Text(
        text = "Orientación de pantalla (${orientationMode.label})",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF333840),
        modifier = Modifier.padding(bottom = 8.dp)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PlayBookBevelButton(
            text = "Horizontal",
            onClick = { onOrientationModeChange(PlayBookOrientationMode.LANDSCAPE) },
            accent = orientationMode == PlayBookOrientationMode.LANDSCAPE,
            modifier = Modifier.weight(1f).height(36.dp)
        )
        PlayBookBevelButton(
            text = "Vertical",
            onClick = { onOrientationModeChange(PlayBookOrientationMode.PORTRAIT) },
            accent = orientationMode == PlayBookOrientationMode.PORTRAIT,
            modifier = Modifier.weight(1f).height(36.dp)
        )
        PlayBookBevelButton(
            text = "↻ Girar 90°",
            onClick = onQuickRotateToggle,
            accent = false,
            modifier = Modifier.weight(1f).height(36.dp)
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PlayBookBevelButton(
            text = "Horizontal Inv.",
            onClick = { onOrientationModeChange(PlayBookOrientationMode.REVERSE_LANDSCAPE) },
            accent = orientationMode == PlayBookOrientationMode.REVERSE_LANDSCAPE,
            modifier = Modifier.weight(1f).height(34.dp)
        )
        PlayBookBevelButton(
            text = "Vertical Inv.",
            onClick = { onOrientationModeChange(PlayBookOrientationMode.REVERSE_PORTRAIT) },
            accent = orientationMode == PlayBookOrientationMode.REVERSE_PORTRAIT,
            modifier = Modifier.weight(1f).height(34.dp)
        )
        if (hasAccelerometer) {
            PlayBookBevelButton(
                text = "Auto 360°",
                onClick = { onOrientationModeChange(PlayBookOrientationMode.AUTO_SENSOR) },
                accent = orientationMode == PlayBookOrientationMode.AUTO_SENSOR,
                modifier = Modifier.weight(1f).height(34.dp)
            )
        }
    }
    LightEtchedDivider()

    Spacer(modifier = Modifier.height(10.dp))
    PlayBookLightSliderRow(
        icon = Icons.Filled.Brightness6,
        label = "Brillo de pantalla",
        value = state.brightness,
        valueLabel = "${(state.brightness * 100).roundToInt()}%",
        onValueChange = { onStateChange(state.copy(brightness = it.coerceIn(0.25f, 1f))) }
    )

    Spacer(modifier = Modifier.height(14.dp))
    Text(
        text = "Fondo de pantalla",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF333840),
        modifier = Modifier.padding(bottom = 8.dp)
    )
    PlayBookWallpaperSelectorLightRow(
        activeStyle = PlayBookWallpaperState.activeStyle,
        onSelectStyle = { PlayBookWallpaperState.activeStyle = it }
    )
}

@Composable
private fun HdmiSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    val options = listOf("Automático (16:9)", "Espejo de pantalla", "Presentación HD")
    SettingsLightHeader("HDMI", "Configura la salida de vídeo externa de la tablet.")
    options.forEach { opt ->
        val selected = state.hdmiMode == opt
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onStateChange(state.copy(hdmiMode = opt)) }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(opt, fontSize = 14.sp, color = Color(0xFF2F343B), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            if (selected) {
                Text("✓", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0088D1))
            }
        }
        LightEtchedDivider()
    }
}

@Composable
private fun SoundsSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    SettingsLightHeader("Sonidos y notificaciones", "Volumen general y alertas del sistema.")
    PlayBookLightToggleRow(
        title = "Sonido activado",
        subtitle = if (state.soundEnabled) "Altavoces estéreo activos" else "Silenciado",
        checked = state.soundEnabled,
        onCheckedChange = { onStateChange(state.copy(soundEnabled = it)) }
    )
    Spacer(modifier = Modifier.height(10.dp))
    PlayBookLightSliderRow(
        icon = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
        label = "Volumen principal",
        value = if (state.soundEnabled) state.volume else 0f,
        valueLabel = if (state.soundEnabled) "${(state.volume * 100).roundToInt()}%" else "Silencio",
        onValueChange = { onStateChange(state.copy(volume = it.coerceIn(0f, 1f), soundEnabled = it > 0.02f)) }
    )
}

@Composable
private fun StorageSharingSettingsDetail(
    state: PlayBookQuickControlsState,
    onStateChange: (PlayBookQuickControlsState) -> Unit
) {
    SettingsLightHeader("Almacenamiento y uso compartido", "Opciones de USB y acceso por red SMB.")
    PlayBookLightToggleRow(
        title = "Uso compartido de archivos",
        subtitle = "Permite copiar audio, fotos y vídeos",
        checked = state.fileSharingEnabled,
        onCheckedChange = { onStateChange(state.copy(fileSharingEnabled = it)) }
    )
    PlayBookLightToggleRow(
        title = "Uso compartido por Wi-Fi",
        subtitle = "Acceso en red local mediante SMB",
        checked = state.wifiSharingEnabled,
        onCheckedChange = { onStateChange(state.copy(wifiSharingEnabled = it)) }
    )
    PlayBookLightToggleRow(
        title = "Conexión USB: Conectarse a Mac",
        subtitle = if (state.usbMacMode) "Modo Mac (CDC-ECM)" else "Modo Windows",
        checked = state.usbMacMode,
        onCheckedChange = { onStateChange(state.copy(usbMacMode = it)) }
    )
}

@Composable
private fun DefaultHomeSettingsDetail(
    isDefaultLauncher: Boolean,
    currentHomeLabel: String,
    onDefaultLauncherChanged: () -> Unit
) {
    val context = LocalContext.current
    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onDefaultLauncherChanged()
    }

    fun requestSetDefault() {
        val roleIntent = PlayBookDefaultLauncherHelper.createRoleHomeRequestIntent(context)
        if (roleIntent != null) {
            runCatching { roleLauncher.launch(roleIntent) }
                .onFailure { PlayBookDefaultLauncherHelper.openHomeSettings(context) }
        } else {
            PlayBookDefaultLauncherHelper.openHomeSettings(context)
        }
    }

    SettingsLightHeader(
        title = "Launcher predeterminado",
        subtitle = "Configura BlackBerry PlayBook como pantalla de inicio principal."
    )
    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Estado", fontSize = 14.sp, color = Color(0xFF5D636C))
        Text(
            text = if (isDefaultLauncher) "ACTIVO · BB PlayBook Suite" else "Actual: $currentHomeLabel",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDefaultLauncher) Color(0xFF1A8245) else Color(0xFFC46210)
        )
    }
    LightEtchedDivider()
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PlayBookBevelButton(
            text = "★ Poner como predeterminado",
            onClick = ::requestSetDefault,
            accent = true,
            modifier = Modifier.width(220.dp).height(38.dp)
        )
        PlayBookBevelButton(
            text = "Ajustes Inicio",
            onClick = { PlayBookDefaultLauncherHelper.openHomeSettings(context) },
            accent = false,
            modifier = Modifier.width(130.dp).height(38.dp)
        )
    }
}

@Composable
private fun PlayBookLightSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = Color(0xFF0084CC), modifier = Modifier.size(18.dp))
                Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF2F343B))
            }
            Text(valueLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF4F5660))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset -> onValueChange((offset.x / trackWidthPx).coerceIn(0f, 1f)) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onValueChange((change.position.x / trackWidthPx).coerceIn(0f, 1f))
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = 7.dp.toPx()
                val trackY = (size.height - trackH) / 2f
                val corner = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                val clamped = value.coerceIn(0f, 1f)
                val fillW = (size.width * clamped).coerceAtLeast(0f)

                drawRoundRect(
                    color = Color(0xFFBFC6CF),
                    topLeft = Offset(0f, trackY),
                    size = Size(size.width, trackH),
                    cornerRadius = corner
                )
                if (fillW > 2f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF0078BE), Color(0xFF06B0F6))),
                        topLeft = Offset(0f, trackY),
                        size = Size(fillW, trackH),
                        cornerRadius = corner
                    )
                }
                val thumbW = 16.dp.toPx()
                val thumbH = 20.dp.toPx()
                val thumbX = (size.width * clamped - thumbW / 2f).coerceIn(0f, size.width - thumbW)
                val thumbY = (size.height - thumbH) / 2f
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFCED5DE))),
                    topLeft = Offset(thumbX, thumbY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF7D8692),
                    topLeft = Offset(thumbX, thumbY),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun PlayBookWallpaperSelectorLightRow(
    activeStyle: PlayBookWallpaperStyle,
    onSelectStyle: (PlayBookWallpaperStyle) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PlayBookWallpaperStyle.entries.forEach { style ->
            val selected = style == activeStyle
            val swatchColors = when (style) {
                PlayBookWallpaperStyle.CARBON_FIBER -> listOf(Color(0xFF0A0B0E), Color(0xFF343840), Color(0xFF14171C))
                PlayBookWallpaperStyle.BBOS_MEDALLION -> listOf(Color(0xFF0C0E12), Color(0xFF6B7380), Color(0xFFD62020))
                PlayBookWallpaperStyle.CLASSIC_BLUE -> listOf(Color(0xFF072347), Color(0xFF1572B6), Color(0xFF38C8FF))
                PlayBookWallpaperStyle.AURORA_TEAL -> listOf(Color(0xFF04222B), Color(0xFF0E8899), Color(0xFF2EF2DC))
                PlayBookWallpaperStyle.DEEP_COBALT -> listOf(Color(0xFF050D1E), Color(0xFF143C7A), Color(0xFF3688FF))
            }
            val itemShape = RoundedCornerShape(5.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(if (selected) Color(0xFFE3F3FC) else Color.White.copy(alpha = 0.72f))
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) Color(0xFF0090D8) else Color(0xFFB5BDC8),
                        shape = itemShape
                    )
                    .clickable { onSelectStyle(style) }
                    .padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.linearGradient(colors = swatchColors))
                )
                Text(
                    text = style.label,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = Color(0xFF2D333B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
