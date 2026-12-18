package com.lfa.bbplaybook.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lfa.bbplaybook.designsystem.PlayBookAppId
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookDeviceApp
import com.lfa.bbplaybook.designsystem.PlayBookNativeIcon
import com.lfa.bbplaybook.designsystem.PlayBookNativeIconId
import com.lfa.bbplaybook.designsystem.PlayBookTrayCategory
import com.lfa.bbplaybook.designsystem.resolveNativePlayBookSkin
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val LAUNCHER_PREFS = "playbook_launcher_custom_prefs_v2"
private const val KEY_FAVORITES = "favorite_keys"
private const val KEY_DOCK_EXTRA = "dock_pinned_keys"
private const val KEY_OFFICES_EXTRA = "offices_folder_keys"
private const val KEY_BB_ICON_SKIN = "bb_icon_skin_enabled"

private sealed class PlayBookLauncherEntry {
    abstract val entryKey: String
    abstract val displayTitle: String

    data object OfficesFolder : PlayBookLauncherEntry() {
        override val entryKey: String = "folder_offices"
        override val displayTitle: String = "OFFICES"
    }

    data class NativeIcon(val iconId: PlayBookNativeIconId) : PlayBookLauncherEntry() {
        override val entryKey: String = "native_${iconId.name}"
        override val displayTitle: String = iconId.defaultTitle
    }

    data class Device(val app: PlayBookDeviceApp) : PlayBookLauncherEntry() {
        override val entryKey: String = "dev_${app.packageName}/${app.activityName}"
        override val displayTitle: String = app.label
    }
}

private val DefaultDockPage1: List<PlayBookLauncherEntry> = listOf(
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.VIDEO_CAMERA),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.BROWSER),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.BLACKBERRY_WORLD),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.MESSAGES),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.CALENDAR),
    PlayBookLauncherEntry.OfficesFolder
)

private val DefaultDockPage2: List<PlayBookLauncherEntry> = listOf(
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.PICTURES),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.MUSIC),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.VIDEOS),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.CALCULATOR),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.NOTES),
    PlayBookLauncherEntry.NativeIcon(PlayBookNativeIconId.CLOCK)
)

private val OfficesNativeIcons = listOf(
    PlayBookNativeIconId.NOTES,
    PlayBookNativeIconId.CALCULATOR,
    PlayBookNativeIconId.MESSAGES,
    PlayBookNativeIconId.CALENDAR,
    PlayBookNativeIconId.CONTACTS,
    PlayBookNativeIconId.DOCS_TO_GO,
    PlayBookNativeIconId.PRINT_TO_GO,
    PlayBookNativeIconId.FILES
)

private val DefaultFavoriteKeys: Set<String> = setOf(
    "native_BROWSER",
    "native_MESSAGES",
    "native_CALENDAR",
    "native_CALCULATOR",
    "native_NOTES",
    "native_CLOCK",
    "native_PICTURES",
    "native_VIDEO_CAMERA",
    "native_BLACKBERRY_WORLD"
)

private val IconLabelStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = 11.5.sp,
    fontWeight = FontWeight.SemiBold,
    color = Color.White,
    shadow = Shadow(
        color = Color.Black.copy(alpha = 0.92f),
        offset = Offset(0f, 1.4f),
        blurRadius = 3.5f
    )
)

internal val LocalTrayCollapsedFlag = compositionLocalOf { true }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlayBookAppTray(
    selectedCategory: PlayBookTrayCategory,
    searchQuery: String,
    openAppIds: Set<PlayBookAppId>,
    openDeviceKeys: Set<String> = emptySet(),
    deviceApps: List<PlayBookDeviceApp>,
    isDefaultLauncher: Boolean,
    expandProgressProvider: () -> Float,
    openFolderName: String?,
    onToggleExpand: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onCloseFolder: () -> Unit,
    onCategorySelected: (PlayBookTrayCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onOpenSettings: () -> Unit = {},
    onRefreshDeviceApps: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(LAUNCHER_PREFS, Context.MODE_PRIVATE) }

    var favoriteKeys by remember {
        mutableStateOf(
            prefs.getStringSet(KEY_FAVORITES, null)?.toSet() ?: DefaultFavoriteKeys
        )
    }
    var dockExtraKeys by remember {
        mutableStateOf(prefs.getStringSet(KEY_DOCK_EXTRA, emptySet())?.toSet().orEmpty())
    }
    var officesExtraKeys by remember {
        mutableStateOf(prefs.getStringSet(KEY_OFFICES_EXTRA, emptySet())?.toSet().orEmpty())
    }
    var bbSkinEnabled by remember {
        mutableStateOf(prefs.getBoolean(KEY_BB_ICON_SKIN, true))
    }
    var contextMenuEntry by remember { mutableStateOf<PlayBookLauncherEntry?>(null) }

    fun toggleSetPref(prefKey: String, current: Set<String>, itemKey: String): Set<String> {
        val next = if (itemKey in current) current - itemKey else current + itemKey
        prefs.edit().putStringSet(prefKey, next).apply()
        return next
    }

    fun toggleBbSkin() {
        val next = !bbSkinEnabled
        bbSkinEnabled = next
        prefs.edit().putBoolean(KEY_BB_ICON_SKIN, next).apply()
    }

    fun executeNativeIcon(iconId: PlayBookNativeIconId) {
        when (iconId) {
            PlayBookNativeIconId.SETTINGS, PlayBookNativeIconId.BB_BRIDGE -> onOpenSettings()
            PlayBookNativeIconId.VIDEO_CAMERA -> {
                val camApp = deviceApps.firstOrNull {
                    it.packageName.lowercase().contains("camera") ||
                        it.label.equals("Cámara", ignoreCase = true) ||
                        it.label.equals("Camera", ignoreCase = true)
                }
                if (camApp != null) onLaunchDeviceApp(camApp) else onLaunchApp(PlayBookAppId.MEDIA)
            }
            PlayBookNativeIconId.BLACKBERRY_WORLD -> {
                val storeApp = deviceApps.firstOrNull { it.packageName == "com.android.vending" }
                if (storeApp != null) onLaunchDeviceApp(storeApp) else onLaunchApp(PlayBookAppId.BROWSER)
            }
            else -> {
                val target = iconId.targetBuiltInApp
                if (target != null) onLaunchApp(target) else onOpenSettings()
            }
        }
    }

    fun isNativeIconRunning(iconId: PlayBookNativeIconId): Boolean {
        val target = iconId.targetBuiltInApp ?: return false
        return when (iconId) {
            PlayBookNativeIconId.MUSIC,
            PlayBookNativeIconId.VIDEOS,
            PlayBookNativeIconId.VIDEO_CAMERA -> false
            PlayBookNativeIconId.DOCS_TO_GO,
            PlayBookNativeIconId.PRINT_TO_GO -> false
            PlayBookNativeIconId.VOICE_NOTES,
            PlayBookNativeIconId.WEATHER,
            PlayBookNativeIconId.BLACKBERRY_WORLD -> false
            else -> target in openAppIds
        }
    }

    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .drawWithCache {
                    // Authentic PlayBook OS 2.1 translucent smoked glass (~56%-78% alpha):
                    // lets the gleaming chrome medallion & carbon-fiber weave shine right through behind the icons!
                    val sheetBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0x94161A22),
                            Color(0xBA0E1117),
                            Color(0xCC090B0F)
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = sheetBrush)
                    }
                }
        ) {
            // Crisp PlayBook silver glass top edge bevel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.32f))
            )

            // Subtle pill grabber cue centered at the top edge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.36f))
                )
            }

            // Swipeable Paginated PlayBook Glass Dock Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
            ) {
                PlayBookPaginatedDockRow(
                    deviceApps = deviceApps,
                    dockExtraKeys = dockExtraKeys,
                    bbSkinEnabled = bbSkinEnabled,
                    openDeviceKeys = openDeviceKeys,
                    isNativeRunning = ::isNativeIconRunning,
                    expandProgressProvider = expandProgressProvider,
                    onLaunchNative = ::executeNativeIcon,
                    onLaunchDevice = onLaunchDeviceApp,
                    onLongPressEntry = { contextMenuEntry = it },
                    onOpenOfficesFolder = {
                        if (expandProgressProvider() > 0.5f && openFolderName == "OFFICES") {
                            onCloseFolder()
                        } else {
                            onOpenFolder("OFFICES")
                        }
                    },
                    onToggleExpand = onToggleExpand,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = openFolderName,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 10 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 12 })
                    },
                    label = "folderOrAllAppsTransition"
                ) { activeFolder ->
                    if (activeFolder != null) {
                        PlayBookOpenFolderView(
                            folderName = activeFolder,
                            openDeviceKeys = openDeviceKeys,
                            deviceApps = deviceApps,
                            officesExtraKeys = officesExtraKeys,
                            favoriteKeys = favoriteKeys,
                            bbSkinEnabled = bbSkinEnabled,
                            isNativeRunning = ::isNativeIconRunning,
                            onCloseFolder = onCloseFolder,
                            onLaunchNative = ::executeNativeIcon,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onLongPressEntry = { contextMenuEntry = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PlayBookFullAppsDrawerView(
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            openDeviceKeys = openDeviceKeys,
                            deviceApps = deviceApps,
                            favoriteKeys = favoriteKeys,
                            officesExtraKeys = officesExtraKeys,
                            bbSkinEnabled = bbSkinEnabled,
                            isDefaultLauncher = isDefaultLauncher,
                            isNativeRunning = ::isNativeIconRunning,
                            onToggleBbSkin = ::toggleBbSkin,
                            onOpenOfficesFolder = { onOpenFolder("OFFICES") },
                            onCategorySelected = onCategorySelected,
                            onSearchQueryChange = onSearchQueryChange,
                            onLaunchNative = ::executeNativeIcon,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onLongPressEntry = { contextMenuEntry = it },
                            onRefreshDeviceApps = onRefreshDeviceApps,
                            onDefaultLauncherChanged = onDefaultLauncherChanged,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    val activeEntry = contextMenuEntry
    if (activeEntry != null && activeEntry !is PlayBookLauncherEntry.OfficesFolder) {
        PlayBookAppContextDialog(
            entry = activeEntry,
            isFavorite = activeEntry.entryKey in favoriteKeys,
            isPinnedDock = activeEntry.entryKey in dockExtraKeys,
            isInOffices = activeEntry.entryKey in officesExtraKeys,
            bbSkinEnabled = bbSkinEnabled,
            onDismiss = { contextMenuEntry = null },
            onOpen = {
                contextMenuEntry = null
                when (activeEntry) {
                    is PlayBookLauncherEntry.NativeIcon -> executeNativeIcon(activeEntry.iconId)
                    is PlayBookLauncherEntry.Device -> onLaunchDeviceApp(activeEntry.app)
                    PlayBookLauncherEntry.OfficesFolder -> Unit
                }
            },
            onToggleFavorite = {
                favoriteKeys = toggleSetPref(KEY_FAVORITES, favoriteKeys, activeEntry.entryKey)
                contextMenuEntry = null
            },
            onToggleDock = {
                dockExtraKeys = toggleSetPref(KEY_DOCK_EXTRA, dockExtraKeys, activeEntry.entryKey)
                contextMenuEntry = null
            },
            onToggleOffices = {
                officesExtraKeys = toggleSetPref(KEY_OFFICES_EXTRA, officesExtraKeys, activeEntry.entryKey)
                contextMenuEntry = null
            },
            onOpenSystemAppInfo = if (activeEntry is PlayBookLauncherEntry.Device) {
                {
                    contextMenuEntry = null
                    runCatching {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", activeEntry.app.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                }
            } else {
                null
            }
        )
    }
}

@Composable
private fun PlayBookPaginatedDockRow(
    deviceApps: List<PlayBookDeviceApp>,
    dockExtraKeys: Set<String>,
    bbSkinEnabled: Boolean,
    openDeviceKeys: Set<String>,
    isNativeRunning: (PlayBookNativeIconId) -> Boolean,
    expandProgressProvider: () -> Float,
    onLaunchNative: (PlayBookNativeIconId) -> Unit,
    onLaunchDevice: (PlayBookDeviceApp) -> Unit,
    onLongPressEntry: (PlayBookLauncherEntry) -> Unit,
    onOpenOfficesFolder: () -> Unit,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = remember(deviceApps, dockExtraKeys) {
        val deviceByKey = deviceApps.associateBy { "dev_${it.packageName}/${it.activityName}" }
        val nativeByKey = PlayBookNativeIconId.entries.associateBy { "native_${it.name}" }
        val extraEntries = dockExtraKeys.mapNotNull { k ->
            nativeByKey[k]?.let { PlayBookLauncherEntry.NativeIcon(it) }
                ?: deviceByKey[k]?.let { PlayBookLauncherEntry.Device(it) }
        }
        val baseKeys = (DefaultDockPage1 + DefaultDockPage2).map { it.entryKey }.toSet()
        val uniqueExtras = extraEntries.filterNot { it.entryKey in baseKeys }
        val all = DefaultDockPage1 + DefaultDockPage2 + uniqueExtras
        all.chunked(6)
    }

    val dockPagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size.coerceAtLeast(1) })

    Row(
        modifier = modifier.padding(start = 16.dp, end = 10.dp, top = 1.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = dockPagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIdx ->
                val entries = pages.getOrElse(pageIdx) { DefaultDockPage1 }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    entries.forEach { entry ->
                        when (entry) {
                            is PlayBookLauncherEntry.NativeIcon -> PlayBookNativeAppTile(
                                iconId = entry.iconId,
                                iconSize = 54.dp,
                                isRunning = isNativeRunning(entry.iconId),
                                isFavorite = false,
                                onClick = { onLaunchNative(entry.iconId) },
                                onLongClick = { onLongPressEntry(entry) }
                            )
                            is PlayBookLauncherEntry.Device -> PlayBookDeviceAppTile(
                                app = entry.app,
                                iconSize = 54.dp,
                                bbSkinEnabled = bbSkinEnabled,
                                isRunning = entry.entryKey in openDeviceKeys,
                                isFavorite = false,
                                onClick = { onLaunchDevice(entry.app) },
                                onLongClick = { onLongPressEntry(entry) }
                            )
                            PlayBookLauncherEntry.OfficesFolder -> PlayBookOfficesFolderTile(
                                iconSize = 54.dp,
                                onClick = onOpenOfficesFolder
                            )
                        }
                    }
                }
            }

            if (pages.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 1.dp)
                ) {
                    repeat(pages.size) { idx ->
                        val active = idx == dockPagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (active) 5.5.dp else 4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) PlayBookColors.PlayBookCyan
                                    else Color.White.copy(alpha = 0.30f)
                                )
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .width(38.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleExpand),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Alternar bandeja de aplicaciones",
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        rotationZ = 180f * expandProgressProvider().coerceIn(0f, 1f)
                    }
            )
        }
    }
}

/**
 * 1:1 Real-Photo PlayBook Open Folder View (01_launcher_carpeta_offices.jpg):
 * - Crisp silver 1.dp top & bottom hairlines
 * - Angled 45° dark-metallic left trapezoid [X] close tab
 * - Centered bold uppercase "OFFICES"
 * - Translucent smoked-glass grid revealing the gleaming chrome medallion underneath
 */
@Composable
private fun PlayBookOpenFolderView(
    folderName: String,
    openDeviceKeys: Set<String>,
    deviceApps: List<PlayBookDeviceApp>,
    officesExtraKeys: Set<String>,
    favoriteKeys: Set<String>,
    bbSkinEnabled: Boolean,
    isNativeRunning: (PlayBookNativeIconId) -> Boolean,
    onCloseFolder: () -> Unit,
    onLaunchNative: (PlayBookNativeIconId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onLongPressEntry: (PlayBookLauncherEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val folderNativeEntries = remember(officesExtraKeys) {
        val base = OfficesNativeIcons.toMutableList()
        PlayBookNativeIconId.entries.forEach { id ->
            if ("native_${id.name}" in officesExtraKeys && id !in base) {
                base.add(id)
            }
        }
        base.map { PlayBookLauncherEntry.NativeIcon(it) }
    }

    val folderDeviceApps = remember(deviceApps, officesExtraKeys) {
        deviceApps.filter { app ->
            val key = "dev_${app.packageName}/${app.activityName}"
            if (key in officesExtraKeys) return@filter true
            if (resolveNativePlayBookSkin(app.packageName, app.label) != null) return@filter false
            val hay = "${app.label} ${app.packageName}".lowercase()
            OfficeAppKeywords.any { hay.contains(it) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x28080A0E))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.28f))
        )

        // Authentic PlayBook Folder Header Strip with 45° chamfered left [X] tab (01_launcher_carpeta_offices.jpg)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x66161A22), Color(0x800B0D12))
                    )
                )
                .pointerInput(Unit) {
                    var dragDown = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragDown = 0f },
                        onVerticalDrag = { _, dy -> dragDown += dy },
                        onDragEnd = {
                            if (dragDown > 22f) onCloseFolder()
                        }
                    )
                }
        ) {
            // Left 45° angled dark close tab matching 01_launcher_carpeta_offices.jpg
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(66.dp)
                    .fillMaxHeight()
                    .clickable(onClick = onCloseFolder),
                contentAlignment = Alignment.CenterStart
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trap = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width - size.height * 0.75f, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path = trap,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xCC232832), Color(0xE0101318))
                        )
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f),
                        start = Offset(size.width, 0f),
                        end = Offset(size.width - size.height * 0.75f, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar carpeta $folderName",
                    tint = Color.White,
                    modifier = Modifier
                        .padding(start = 13.dp)
                        .size(19.dp)
                )
            }

            Text(
                text = folderName.uppercase(),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 0.9.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.24f))
        )

        PlayBookVerticalAppsGrid(
            builtInEntries = folderNativeEntries,
            deviceApps = folderDeviceApps,
            deviceSectionLabel = null,
            favoriteKeys = favoriteKeys,
            bbSkinEnabled = bbSkinEnabled,
            openDeviceKeys = openDeviceKeys,
            isNativeRunning = isNativeRunning,
            onOpenOfficesFolder = {},
            onLaunchNative = onLaunchNative,
            onLaunchDeviceApp = onLaunchDeviceApp,
            onLongPressEntry = onLongPressEntry,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

private val OfficeAppKeywords = listOf(
    "doc", "office", "sheet", "slide", "note", "calc", "mail", "gmail",
    "drive", "pdf", "print", "translate", "calendar", "contact", "keep", "word", "excel"
)

@Composable
private fun PlayBookFullAppsDrawerView(
    selectedCategory: PlayBookTrayCategory,
    searchQuery: String,
    openDeviceKeys: Set<String>,
    deviceApps: List<PlayBookDeviceApp>,
    favoriteKeys: Set<String>,
    officesExtraKeys: Set<String>,
    bbSkinEnabled: Boolean,
    isDefaultLauncher: Boolean,
    isNativeRunning: (PlayBookNativeIconId) -> Boolean,
    onToggleBbSkin: () -> Unit,
    onOpenOfficesFolder: () -> Unit,
    onCategorySelected: (PlayBookTrayCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLaunchNative: (PlayBookNativeIconId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onLongPressEntry: (PlayBookLauncherEntry) -> Unit,
    onRefreshDeviceApps: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val tabPagerState = rememberPagerState(
        initialPage = selectedCategory.ordinal.coerceIn(0, 3),
        pageCount = { 5 }
    )
    val trimmedQuery = searchQuery.trim()

    LaunchedEffect(tabPagerState.currentPage) {
        val page = tabPagerState.currentPage
        if (page in PlayBookTrayCategory.entries.indices) {
            val cat = PlayBookTrayCategory.entries[page]
            if (cat != selectedCategory) {
                onCategorySelected(cat)
            }
        }
    }

    LaunchedEffect(selectedCategory) {
        if (tabPagerState.currentPage != 4 && tabPagerState.currentPage != selectedCategory.ordinal) {
            tabPagerState.animateScrollToPage(selectedCategory.ordinal)
        }
    }

    val officesDeviceApps = remember(deviceApps, officesExtraKeys) {
        deviceApps.filter { app ->
            val key = "dev_${app.packageName}/${app.activityName}"
            if (key in officesExtraKeys) return@filter true
            if (resolveNativePlayBookSkin(app.packageName, app.label) != null) return@filter false
            val hay = "${app.label} ${app.packageName}".lowercase()
            OfficeAppKeywords.any { hay.contains(it) }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        PlayBookTrayTabBar(
            activeTabIndex = tabPagerState.currentPage,
            searchQuery = searchQuery,
            bbSkinEnabled = bbSkinEnabled,
            isDefaultLauncher = isDefaultLauncher,
            onTabSelected = { targetIndex ->
                if (targetIndex in PlayBookTrayCategory.entries.indices) {
                    onCategorySelected(PlayBookTrayCategory.entries[targetIndex])
                }
                scope.launch { tabPagerState.animateScrollToPage(targetIndex) }
            },
            onToggleBbSkin = onToggleBbSkin,
            onSearchQueryChange = onSearchQueryChange,
            onRefreshDeviceApps = onRefreshDeviceApps,
            onDefaultLauncherChanged = onDefaultLauncherChanged
        )

        if (trimmedQuery.isNotEmpty()) {
            val matchingNatives = remember(trimmedQuery) {
                PlayBookNativeIconId.entries
                    .filter {
                        it.defaultTitle.contains(trimmedQuery, ignoreCase = true) ||
                            it.name.contains(trimmedQuery, ignoreCase = true)
                    }
                    .map { PlayBookLauncherEntry.NativeIcon(it) }
            }
            val matchingDevice = remember(deviceApps, trimmedQuery) {
                deviceApps.filter {
                    it.label.contains(trimmedQuery, ignoreCase = true) ||
                        it.packageName.contains(trimmedQuery, ignoreCase = true)
                }
            }
            if (matchingNatives.isEmpty() && matchingDevice.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin aplicaciones para \"$trimmedQuery\"",
                        fontSize = 13.sp,
                        color = PlayBookColors.TextSilver
                    )
                }
            } else {
                PlayBookVerticalAppsGrid(
                    builtInEntries = matchingNatives,
                    deviceApps = matchingDevice,
                    deviceSectionLabel = if (matchingDevice.isNotEmpty()) "APPS DE LA TABLET · ${matchingDevice.size}" else null,
                    favoriteKeys = favoriteKeys,
                    bbSkinEnabled = bbSkinEnabled,
                    openDeviceKeys = openDeviceKeys,
                    isNativeRunning = isNativeRunning,
                    onOpenOfficesFolder = onOpenOfficesFolder,
                    onLaunchNative = onLaunchNative,
                    onLaunchDeviceApp = onLaunchDeviceApp,
                    onLongPressEntry = onLongPressEntry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            HorizontalPager(
                state = tabPagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> {
                        // ALL: Folder OFFICES + All 19 Native BlackBerry PlayBook OS 2.1 Icons + Installed Tablet Apps
                        val allNatives = remember {
                            buildList {
                                add(PlayBookLauncherEntry.OfficesFolder)
                                PlayBookNativeIconId.entries.forEach { add(PlayBookLauncherEntry.NativeIcon(it)) }
                            }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = allNatives,
                            deviceApps = deviceApps,
                            deviceSectionLabel = if (deviceApps.isNotEmpty()) "APLICACIONES DE LA TABLET · ${deviceApps.size}  (MANTÉN PULSADO UN ICONO PARA OPCIONES)" else null,
                            favoriteKeys = favoriteKeys,
                            bbSkinEnabled = bbSkinEnabled,
                            openDeviceKeys = openDeviceKeys,
                            isNativeRunning = isNativeRunning,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchNative = onLaunchNative,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onLongPressEntry = onLongPressEntry,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    1 -> {
                        // FAVORITES: User-curated favorite Native PlayBook apps + favorite Android tablet apps!
                        val favNatives = remember(favoriteKeys) {
                            PlayBookNativeIconId.entries
                                .filter { "native_${it.name}" in favoriteKeys }
                                .map { PlayBookLauncherEntry.NativeIcon(it) }
                        }
                        val favDevices = remember(deviceApps, favoriteKeys) {
                            deviceApps.filter { "dev_${it.packageName}/${it.activityName}" in favoriteKeys }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = favNatives,
                            deviceApps = favDevices,
                            deviceSectionLabel = if (favDevices.isNotEmpty()) "FAVORITOS DE LA TABLET · ${favDevices.size}" else null,
                            favoriteKeys = favoriteKeys,
                            bbSkinEnabled = bbSkinEnabled,
                            openDeviceKeys = openDeviceKeys,
                            isNativeRunning = isNativeRunning,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchNative = onLaunchNative,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onLongPressEntry = onLongPressEntry,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    2 -> {
                        // MEDIA: Pictures, Music, Videos, Video Camera, Voice Notes, Browser + Installed Media Apps
                        val mediaNatives = remember {
                            PlayBookNativeIconId.entries
                                .filter { PlayBookTrayCategory.MEDIA in it.categories }
                                .map { PlayBookLauncherEntry.NativeIcon(it) }
                        }
                        val mediaDeviceApps = remember(deviceApps) {
                            deviceApps.filter { it.isMedia }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = mediaNatives,
                            deviceApps = mediaDeviceApps,
                            deviceSectionLabel = if (mediaDeviceApps.isNotEmpty()) "MULTIMEDIA INSTALADA · ${mediaDeviceApps.size}" else null,
                            favoriteKeys = favoriteKeys,
                            bbSkinEnabled = bbSkinEnabled,
                            openDeviceKeys = openDeviceKeys,
                            isNativeRunning = isNativeRunning,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchNative = onLaunchNative,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onLongPressEntry = onLongPressEntry,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    3 -> {
                        val gameApps = remember(deviceApps) {
                            deviceApps.filter { it.isGame }
                        }
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val cols = if (maxWidth >= 640.dp) 6 else 4
                            val iconSz = if (cols == 6 && maxWidth < 760.dp) 54.dp else 60.dp
                            PlayBookGamesTabContent(
                                gameApps = gameApps,
                                favoriteKeys = favoriteKeys,
                                bbSkinEnabled = bbSkinEnabled,
                                openDeviceKeys = openDeviceKeys,
                                columns = cols,
                                iconSize = iconSz,
                                onLaunchNative = onLaunchNative,
                                onLaunchDeviceApp = onLaunchDeviceApp,
                                onLongPressEntry = onLongPressEntry,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    else -> {
                        val officeNatives = remember {
                            OfficesNativeIcons.map { PlayBookLauncherEntry.NativeIcon(it) }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = officeNatives,
                            deviceApps = officesDeviceApps,
                            deviceSectionLabel = if (officesDeviceApps.isNotEmpty()) "OFICINA Y PRODUCTIVIDAD · ${officesDeviceApps.size}" else null,
                            favoriteKeys = favoriteKeys,
                            bbSkinEnabled = bbSkinEnabled,
                            openDeviceKeys = openDeviceKeys,
                            isNativeRunning = isNativeRunning,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchNative = onLaunchNative,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onLongPressEntry = onLongPressEntry,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayBookVerticalAppsGrid(
    builtInEntries: List<PlayBookLauncherEntry>,
    deviceApps: List<PlayBookDeviceApp>,
    deviceSectionLabel: String?,
    favoriteKeys: Set<String>,
    bbSkinEnabled: Boolean,
    openDeviceKeys: Set<String>,
    isNativeRunning: (PlayBookNativeIconId) -> Boolean,
    onOpenOfficesFolder: () -> Unit,
    onLaunchNative: (PlayBookNativeIconId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onLongPressEntry: (PlayBookLauncherEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val columns = if (maxWidth >= 640.dp) 6 else 4
        val iconSize = if (columns == 6 && maxWidth < 760.dp) 54.dp else 62.dp
        val gridState = rememberLazyGridState()
        val isTrayCollapsed = LocalTrayCollapsedFlag.current

        LaunchedEffect(isTrayCollapsed) {
            if (isTrayCollapsed && (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0)) {
                gridState.scrollToItem(0)
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = builtInEntries,
                key = { it.entryKey },
                contentType = { entry ->
                    when (entry) {
                        PlayBookLauncherEntry.OfficesFolder -> "folder_tile"
                        is PlayBookLauncherEntry.NativeIcon -> "native_tile"
                        is PlayBookLauncherEntry.Device -> "device_tile"
                    }
                }
            ) { entry ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (entry) {
                        is PlayBookLauncherEntry.NativeIcon -> PlayBookNativeAppTile(
                            iconId = entry.iconId,
                            iconSize = iconSize,
                            isRunning = isNativeRunning(entry.iconId),
                            isFavorite = entry.entryKey in favoriteKeys,
                            onClick = { onLaunchNative(entry.iconId) },
                            onLongClick = { onLongPressEntry(entry) }
                        )
                        is PlayBookLauncherEntry.Device -> PlayBookDeviceAppTile(
                            app = entry.app,
                            iconSize = iconSize,
                            bbSkinEnabled = bbSkinEnabled,
                            isRunning = entry.entryKey in openDeviceKeys,
                            isFavorite = entry.entryKey in favoriteKeys,
                            onClick = { onLaunchDeviceApp(entry.app) },
                            onLongClick = { onLongPressEntry(entry) }
                        )
                        PlayBookLauncherEntry.OfficesFolder -> PlayBookOfficesFolderTile(
                            iconSize = iconSize,
                            onClick = onOpenOfficesFolder
                        )
                    }
                }
            }

            if (deviceApps.isNotEmpty() && deviceSectionLabel != null) {
                item(
                    key = "section_device_apps",
                    span = { GridItemSpan(maxLineSpan) }
                ) {
                    PlayBookTraySectionDivider(
                        label = deviceSectionLabel,
                        topPadding = 6.dp
                    )
                }
            }

            items(
                items = deviceApps,
                key = { app -> "device_${app.packageName}/${app.activityName}" },
                contentType = { "device_tile" }
            ) { app ->
                val devEntry = remember(app) { PlayBookLauncherEntry.Device(app) }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    PlayBookDeviceAppTile(
                        app = app,
                        iconSize = iconSize,
                        bbSkinEnabled = bbSkinEnabled,
                        isRunning = devEntry.entryKey in openDeviceKeys,
                        isFavorite = devEntry.entryKey in favoriteKeys,
                        onClick = { onLaunchDeviceApp(app) },
                        onLongClick = { onLongPressEntry(devEntry) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayBookOfficesFolderTile(
    iconSize: Dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        label = "folderTileScale"
    )
    val folderShape = RoundedCornerShape(12.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 3.dp, horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .shadow(elevation = 6.dp, shape = folderShape)
                .clip(folderShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x9E303744), Color(0xC213171F))
                    )
                )
                .border(1.3.dp, Color.White.copy(alpha = 0.48f), folderShape)
                .padding(5.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    PlayBookNativeIcon(PlayBookNativeIconId.NOTES, size = (iconSize - 14.dp) / 2f)
                    PlayBookNativeIcon(PlayBookNativeIconId.CALCULATOR, size = (iconSize - 14.dp) / 2f)
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    PlayBookNativeIcon(PlayBookNativeIconId.CALENDAR, size = (iconSize - 14.dp) / 2f)
                    PlayBookNativeIcon(PlayBookNativeIconId.DOCS_TO_GO, size = (iconSize - 14.dp) / 2f)
                }
            }
        }
        Text(
            text = "OFFICES",
            style = IconLabelStyle,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayBookTraySectionDivider(
    label: String,
    topPadding: Dp = 4.dp
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(1.dp)
                .background(PlayBookColors.PlayBookCyan.copy(alpha = 0.65f))
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFB5E6FF),
            letterSpacing = 1.0.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0x668CD9FF), Color(0x1E8CD9FF), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun PlayBookTrayTabBar(
    activeTabIndex: Int,
    searchQuery: String,
    bbSkinEnabled: Boolean,
    isDefaultLauncher: Boolean,
    onTabSelected: (Int) -> Unit,
    onToggleBbSkin: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefreshDeviceApps: () -> Unit,
    onDefaultLauncherChanged: () -> Unit
) {
    val context = LocalContext.current
    val roleHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onDefaultLauncherChanged()
    }

    fun requestDefaultHome() {
        if (isDefaultLauncher) {
            PlayBookDefaultLauncherHelper.openHomeSettings(context)
        } else {
            val roleIntent = PlayBookDefaultLauncherHelper.createRoleHomeRequestIntent(context)
            if (roleIntent != null) {
                runCatching { roleHomeLauncher.launch(roleIntent) }
                    .onFailure { PlayBookDefaultLauncherHelper.openHomeSettings(context) }
            } else {
                PlayBookDefaultLauncherHelper.openHomeSettings(context)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.26f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x881F252F), Color(0xA4101319))
                    )
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayBookTrayCategory.entries.forEachIndexed { index, category ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(Color.White.copy(alpha = 0.20f))
                        )
                    }
                    PlayBookMetallicTab(
                        label = category.label,
                        selected = index == activeTabIndex,
                        onClick = { onTabSelected(index) }
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(20.dp)
                        .background(Color.White.copy(alpha = 0.20f))
                )
                PlayBookMetallicTab(
                    label = "OFFICES",
                    selected = activeTabIndex == 4,
                    onClick = { onTabSelected(4) }
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayBookBbIconsToggleChip(
                    enabled = bbSkinEnabled,
                    onClick = onToggleBbSkin
                )
                PlayBookDefaultHomeChip(
                    isDefault = isDefaultLauncher,
                    onClick = ::requestDefaultHome
                )
                PlayBookTrayRefreshButton(onClick = onRefreshDeviceApps)
                PlayBookCompactSearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .width(152.dp)
                        .height(27.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.22f))
        )
    }
}

@Composable
private fun PlayBookBbIconsToggleChip(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .height(27.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.verticalGradient(listOf(Color(0xFF0A6699), Color(0xFF063C5E)))
                else Brush.verticalGradient(listOf(Color(0x99232933), Color(0x9913171E)))
            )
            .border(
                1.dp,
                if (enabled) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.24f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (enabled) "✦ Iconos BB" else "Iconos Orig.",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) Color(0xFFD6F5FF) else PlayBookColors.TextSilver,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayBookMetallicTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(Color(0x8C1E4266), Color(0x9E0E243B)))
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color(0xFFD0D8E3)
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(46.dp)
                    .height(2.5.dp)
                    .background(PlayBookColors.PlayBookCyan)
            )
        }
    }
}

@Composable
private fun PlayBookDefaultHomeChip(
    isDefault: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .height(27.dp)
            .clip(shape)
            .background(
                if (isDefault) Brush.verticalGradient(listOf(Color(0xFF174534), Color(0xFF0E2C21)))
                else Brush.verticalGradient(listOf(Color(0xFF285580), Color(0xFF122C46)))
            )
            .border(
                1.dp,
                if (isDefault) PlayBookColors.StatusGreen.copy(alpha = 0.8f) else PlayBookColors.PlayBookCyan.copy(alpha = 0.8f),
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isDefault) "✓ Predet." else "★ Predet.",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDefault) Color(0xFF9DF2C2) else Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayBookTrayRefreshButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .size(27.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xCC212730), Color(0xCC11151B))))
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Actualizar apps",
            tint = PlayBookColors.TextSilver,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun PlayBookCompactSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(5.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0x99080B10))
            .border(
                width = 1.dp,
                color = if (value.isNotEmpty()) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.26f),
                shape = shape
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Buscar apps",
            tint = if (value.isNotEmpty()) PlayBookColors.PlayBookCyan else PlayBookColors.TextSilver,
            modifier = Modifier.size(14.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(text = "Buscar...", fontSize = 11.sp, color = Color(0xFFA0AAB8), maxLines = 1)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 11.5.sp, color = Color.White),
                cursorBrush = SolidColor(PlayBookColors.PlayBookCyan),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Limpiar",
                tint = PlayBookColors.TextSilver,
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onValueChange("") }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayBookNativeAppTile(
    iconId: PlayBookNativeIconId,
    iconSize: Dp,
    isRunning: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .widthIn(min = 106.dp, max = 132.dp)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 3.dp, horizontal = 4.dp)
    ) {
        Box {
            PlayBookNativeIcon(iconId = iconId, size = iconSize)
            if (isRunning) {
                // Authentic PlayBook subtle top-right running sparkle / cyan status pip
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .background(PlayBookColors.PlayBookCyan, CircleShape)
                        .border(1.dp, Color.White, CircleShape)
                )
            } else if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .background(Color(0xFFFFCA28), CircleShape)
                )
            }
        }
        Text(
            text = iconId.defaultTitle,
            style = IconLabelStyle,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayBookDeviceAppTile(
    app: PlayBookDeviceApp,
    iconSize: Dp,
    bbSkinEnabled: Boolean,
    isRunning: Boolean = false,
    isFavorite: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val skinId = remember(app.packageName, app.label, bbSkinEnabled) {
        if (bbSkinEnabled) resolveNativePlayBookSkin(app.packageName, app.label) else null
    }

    // Frameless floating icon tile (matching real PlayBook 01_launcher_carpeta_offices.jpg — zero ugly dark box!)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .widthIn(min = 106.dp, max = 132.dp)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 3.dp, horizontal = 4.dp)
    ) {
        Box {
            if (skinId != null) {
                PlayBookNativeIcon(iconId = skinId, size = iconSize)
            } else {
                Box(
                    modifier = Modifier.size(iconSize),
                    contentAlignment = Alignment.Center
                ) {
                    val iconBitmap = app.icon
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = app.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(listOf(Color(0xFF283446), Color(0xFF131922)))
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = app.label.firstOrNull()?.uppercase() ?: "A",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = PlayBookColors.PlayBookCyan
                            )
                        }
                    }
                }
            }
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .background(PlayBookColors.PlayBookCyan, CircleShape)
                        .border(1.dp, Color.White, CircleShape)
                )
            } else if (isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .background(Color(0xFFFFCA28), CircleShape)
                )
            }
        }
        Text(
            text = app.label,
            style = IconLabelStyle,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayBookAppContextDialog(
    entry: PlayBookLauncherEntry,
    isFavorite: Boolean,
    isPinnedDock: Boolean,
    isInOffices: Boolean,
    bbSkinEnabled: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleDock: () -> Unit,
    onToggleOffices: () -> Unit,
    onOpenSystemAppInfo: (() -> Unit)?
) {
    Dialog(onDismissRequest = onDismiss) {
        val cardShape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .width(340.dp)
                .shadow(24.dp, cardShape)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xF2242A35), Color(0xF712161D))
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.35f), cardShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (entry) {
                    is PlayBookLauncherEntry.NativeIcon -> PlayBookNativeIcon(entry.iconId, size = 48.dp)
                    is PlayBookLauncherEntry.Device -> {
                        val skin = if (bbSkinEnabled) resolveNativePlayBookSkin(entry.app.packageName, entry.app.label) else null
                        if (skin != null) {
                            PlayBookNativeIcon(skin, size = 48.dp)
                        } else if (entry.app.icon != null) {
                            Image(
                                bitmap = entry.app.icon!!,
                                contentDescription = entry.app.label,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                    PlayBookLauncherEntry.OfficesFolder -> Unit
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.displayTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (entry is PlayBookLauncherEntry.Device) entry.app.packageName else "Aplicación nativa PlayBook OS 2.1",
                        fontSize = 11.sp,
                        color = PlayBookColors.TextSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.16f)))

            PlayBookContextActionRow(
                icon = Icons.Filled.Star,
                iconTint = Color(0xFFFFCA28),
                label = if (isFavorite) "Quitar de Favoritos" else "Añadir a Favoritos",
                onClick = onToggleFavorite
            )
            PlayBookContextActionRow(
                icon = Icons.Filled.PushPin,
                iconTint = PlayBookColors.PlayBookCyan,
                label = if (isPinnedDock) "Quitar del Dock inferior" else "Fijar en el Dock inferior",
                onClick = onToggleDock
            )
            PlayBookContextActionRow(
                icon = Icons.Filled.Folder,
                iconTint = Color(0xFF56D870),
                label = if (isInOffices) "Quitar de carpeta OFFICES" else "Añadir a carpeta OFFICES",
                onClick = onToggleOffices
            )
            if (onOpenSystemAppInfo != null) {
                PlayBookContextActionRow(
                    icon = Icons.Filled.Info,
                    iconTint = Color(0xFF9AC8FF),
                    label = "Información del sistema / Desinstalar",
                    onClick = onOpenSystemAppInfo
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayBookBevelButton(
                    text = "Cancelar",
                    onClick = onDismiss,
                    accent = false,
                    modifier = Modifier.weight(1f).height(34.dp)
                )
                PlayBookBevelButton(
                    text = "Abrir",
                    onClick = onOpen,
                    accent = true,
                    modifier = Modifier.weight(1f).height(34.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayBookContextActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0x4410141C))
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
    }
}

@Composable
private fun PlayBookGamesTabContent(
    gameApps: List<PlayBookDeviceApp>,
    favoriteKeys: Set<String>,
    bbSkinEnabled: Boolean,
    openDeviceKeys: Set<String>,
    columns: Int,
    iconSize: Dp,
    onLaunchNative: (PlayBookNativeIconId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onLongPressEntry: (PlayBookLauncherEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
    ) {
        if (gameApps.isNotEmpty()) {
            item(key = "installed_games_header", span = { GridItemSpan(maxLineSpan) }) {
                PlayBookTraySectionDivider(label = "JUEGOS INSTALADOS · ${gameApps.size}", topPadding = 0.dp)
            }
            items(items = gameApps, key = { "game_${it.packageName}/${it.activityName}" }) { game ->
                val devEntry = remember(game) { PlayBookLauncherEntry.Device(game) }
                PlayBookDeviceAppTile(
                    app = game,
                    iconSize = iconSize,
                    bbSkinEnabled = bbSkinEnabled,
                    isRunning = devEntry.entryKey in openDeviceKeys,
                    isFavorite = devEntry.entryKey in favoriteKeys,
                    onClick = { onLaunchDeviceApp(game) },
                    onLongClick = { onLongPressEntry(devEntry) }
                )
            }
        }
        item(key = "app_world_showcase", span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val cardShape = RoundedCornerShape(9.dp)
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(cardShape)
                        .background(Brush.verticalGradient(listOf(Color(0xCC1D2430), Color(0xE00E1218))))
                        .border(1.dp, PlayBookColors.BevelHighlight.copy(alpha = 0.45f), cardShape)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PlayBookNativeIcon(iconId = PlayBookNativeIconId.BLACKBERRY_WORLD, size = 46.dp)
                        Column {
                            Text("BLACKBERRY WORLD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookCyan)
                            Text("Juegos y Aplicaciones en Tablet", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlayBookBevelButton("BlackBerry World", { onLaunchNative(PlayBookNativeIconId.BLACKBERRY_WORLD) }, Modifier.weight(1f).height(34.dp), accent = true)
                        PlayBookBevelButton("Multimedia", { onLaunchNative(PlayBookNativeIconId.VIDEOS) }, Modifier.weight(1f).height(34.dp), accent = false)
                    }
                }
                PlayBookMiniNumberPuzzleCard(modifier = Modifier.weight(0.9f))
            }
        }
    }
}

@Composable
private fun PlayBookMiniNumberPuzzleCard(modifier: Modifier = Modifier) {
    val solved = remember { listOf(1, 2, 3, 4, 5, 6, 7, 8, 0) }
    val presets = remember {
        listOf(
            listOf(1, 2, 3, 4, 5, 6, 7, 0, 8),
            listOf(1, 2, 3, 4, 0, 5, 7, 8, 6),
            listOf(1, 2, 0, 4, 5, 3, 7, 8, 6)
        )
    }
    var presetIndex by remember { mutableIntStateOf(1) }
    var tiles by remember { mutableStateOf(presets[1]) }
    var moves by remember { mutableIntStateOf(0) }
    val isSolved = tiles == solved
    val cardShape = RoundedCornerShape(9.dp)

    Row(
        modifier = modifier
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(Color(0xCC1A202B), Color(0xE011151D))))
            .border(1.dp, if (isSolved) PlayBookColors.PlayBookCyan else PlayBookColors.BevelHighlight.copy(alpha = 0.4f), cardShape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .size(104.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0D12))
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (r in 0..2) {
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val num = tiles[idx]
                        if (num == 0) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF0E1218)))
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isSolved) Color(0xFF0088CC) else Color(0xFF343B47))
                                    .clickable {
                                        val emptyIdx = tiles.indexOf(0)
                                        if (abs(emptyIdx / 3 - r) + abs(emptyIdx % 3 - c) == 1) {
                                            val updated = tiles.toMutableList()
                                            updated[emptyIdx] = num
                                            updated[idx] = 0
                                            tiles = updated
                                            moves += 1
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$num", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("MINI PUZZLE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.AmberOrangeTop)
            Text(if (isSolved) "Resuelto ($moves)" else "Movimientos: $moves", fontSize = 12.sp, color = Color.White)
            PlayBookBevelButton(
                text = "Mezclar",
                onClick = {
                    presetIndex = (presetIndex + 1) % presets.size
                    tiles = presets[presetIndex]
                    moves = 0
                },
                accent = false,
                modifier = Modifier.width(84.dp).height(28.dp)
            )
        }
    }
}
