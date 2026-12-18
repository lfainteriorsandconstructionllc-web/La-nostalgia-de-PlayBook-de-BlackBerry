package com.lfa.bbplaybook.launcher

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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookAppIcon
import com.lfa.bbplaybook.designsystem.PlayBookAppId
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookDeviceApp
import com.lfa.bbplaybook.designsystem.PlayBookTrayCategory
import kotlinx.coroutines.launch
import kotlin.math.abs

private sealed class PlayBookLauncherEntry {
    data object OfficesFolder : PlayBookLauncherEntry()
    data class BuiltIn(val appId: PlayBookAppId) : PlayBookLauncherEntry()
    data class Device(val app: PlayBookDeviceApp) : PlayBookLauncherEntry()
}

private val DockPageOneEntries: List<PlayBookLauncherEntry> = listOf(
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.MEDIA),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.CLOCK),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.BROWSER),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.MESSAGES),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.CALENDAR),
    PlayBookLauncherEntry.OfficesFolder
)

private val DockPageTwoBuiltIns: List<PlayBookLauncherEntry> = listOf(
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.NOTES),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.CALCULATOR),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.CONTACTS),
    PlayBookLauncherEntry.BuiltIn(PlayBookAppId.FILES)
)

private val OfficesBuiltInApps = listOf(
    PlayBookAppId.NOTES,
    PlayBookAppId.CALCULATOR,
    PlayBookAppId.MESSAGES,
    PlayBookAppId.CALENDAR,
    PlayBookAppId.CONTACTS,
    PlayBookAppId.FILES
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
    onRefreshDeviceApps: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .drawWithCache {
                    // Static cached brush: ZERO RenderNode invalidation during 0..1 translationY finger drag!
                    val sheetBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xE80A0D12),
                            Color(0xFB07090D),
                            Color(0xFF050608)
                        )
                    )
                    onDrawBehind {
                        drawRect(brush = sheetBrush)
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.24f))
            )

            // Subtle iOS-style pill grabber cue centered at the top edge of the sheet
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.34f))
                )
            }

            // Constant Dock Header Row (zero layout jump during 0..1 sheet glide!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
            ) {
                PlayBookFixedDockRow(
                    openAppIds = openAppIds,
                    expandProgressProvider = expandProgressProvider,
                    onLaunchApp = onLaunchApp,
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

            // KEPT PRE-MOUNTED AT ALL TIMES (no saveLayer alpha FBO -> pure hardware translationY glide!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                AnimatedContent(
                    targetState = openFolderName,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 10 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 12 })
                    },
                    label = "folderOrAllAppsTransition"
                ) { activeFolder ->
                    if (activeFolder != null) {
                        PlayBookOpenFolderView(
                            folderName = activeFolder,
                            openAppIds = openAppIds,
                            openDeviceKeys = openDeviceKeys,
                            deviceApps = deviceApps,
                            onCloseFolder = onCloseFolder,
                            onLaunchApp = onLaunchApp,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PlayBookFullAppsDrawerView(
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            openAppIds = openAppIds,
                            openDeviceKeys = openDeviceKeys,
                            deviceApps = deviceApps,
                            isDefaultLauncher = isDefaultLauncher,
                            onOpenOfficesFolder = { onOpenFolder("OFFICES") },
                            onCategorySelected = onCategorySelected,
                            onSearchQueryChange = onSearchQueryChange,
                            onLaunchApp = onLaunchApp,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            onRefreshDeviceApps = onRefreshDeviceApps,
                            onDefaultLauncherChanged = onDefaultLauncherChanged,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayBookFixedDockRow(
    openAppIds: Set<PlayBookAppId>,
    expandProgressProvider: () -> Float,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onOpenOfficesFolder: () -> Unit,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(start = 18.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockPageOneEntries.forEach { entry ->
                when (entry) {
                    is PlayBookLauncherEntry.BuiltIn -> PlayBookTrayAppTile(
                        appId = entry.appId,
                        iconSize = 52.dp,
                        isRunning = entry.appId in openAppIds,
                        onClick = { onLaunchApp(entry.appId) }
                    )
                    is PlayBookLauncherEntry.Device -> Unit
                    PlayBookLauncherEntry.OfficesFolder -> PlayBookOfficesFolderTile(
                        iconSize = 52.dp,
                        onClick = onOpenOfficesFolder
                    )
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
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        rotationZ = 180f * expandProgressProvider().coerceIn(0f, 1f)
                    }
            )
        }
    }
}

@Composable
private fun PlayBookOpenFolderView(
    folderName: String,
    openAppIds: Set<PlayBookAppId>,
    openDeviceKeys: Set<String>,
    deviceApps: List<PlayBookDeviceApp>,
    onCloseFolder: () -> Unit,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val officeKeywords = remember {
        listOf("doc", "office", "sheet", "slide", "note", "calc", "mail", "gmail", "drive", "pdf", "print", "translate", "calendar", "contact", "keep", "word", "excel")
    }
    val allEntries = remember(deviceApps) {
        val matched = deviceApps.filter { app ->
            val hay = "${app.label} ${app.packageName}".lowercase()
            officeKeywords.any { hay.contains(it) }
        }
        val extra = if (matched.isNotEmpty()) matched else deviceApps.take(18)
        OfficesBuiltInApps.map { PlayBookLauncherEntry.BuiltIn(it) } +
            extra.map { PlayBookLauncherEntry.Device(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x52090B0E))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.22f))
        )

        // Folder Header Strip ("X" left | Centered "OFFICES") — swipe down on header to close folder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x7814171D), Color(0x990C0E12))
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
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(32.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onCloseFolder),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar carpeta $folderName",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = folderName.uppercase(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 0.8.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.20f))
        )

        // Vertically scrolling PlayBook Folder Grid (bottom -> top)
        PlayBookVerticalAppsGrid(
            builtInEntries = OfficesBuiltInApps.map { PlayBookLauncherEntry.BuiltIn(it) },
            deviceApps = allEntries.filterIsInstance<PlayBookLauncherEntry.Device>().map { it.app },
            deviceSectionLabel = null,
            openAppIds = openAppIds,
            openDeviceKeys = openDeviceKeys,
            onOpenOfficesFolder = {},
            onLaunchApp = onLaunchApp,
            onLaunchDeviceApp = onLaunchDeviceApp,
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
    openAppIds: Set<PlayBookAppId>,
    openDeviceKeys: Set<String>,
    deviceApps: List<PlayBookDeviceApp>,
    isDefaultLauncher: Boolean,
    onOpenOfficesFolder: () -> Unit,
    onCategorySelected: (PlayBookTrayCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onRefreshDeviceApps: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 5 horizontal category tab modules:
    // 0: All | 1: Favorites | 2: Media | 3: Games | 4: OFFICES
    // Swiping left <-> right ONLY switches between these category tabs.
    // Inside All (and every tab), applications scroll VERTICALLY bottom -> top!
    val scope = rememberCoroutineScope()
    val tabPagerState = rememberPagerState(
        initialPage = selectedCategory.ordinal.coerceIn(0, 3),
        pageCount = { 5 }
    )
    val trimmedQuery = searchQuery.trim()

    // Sync pager swipes back to selectedCategory when landing on tabs 0..3
    LaunchedEffect(tabPagerState.currentPage) {
        val page = tabPagerState.currentPage
        if (page in PlayBookTrayCategory.entries.indices) {
            val cat = PlayBookTrayCategory.entries[page]
            if (cat != selectedCategory) {
                onCategorySelected(cat)
            }
        }
    }

    // Sync external selectedCategory changes to pager (when not on the OFFICES tab)
    LaunchedEffect(selectedCategory) {
        if (tabPagerState.currentPage != 4 && tabPagerState.currentPage != selectedCategory.ordinal) {
            tabPagerState.animateScrollToPage(selectedCategory.ordinal)
        }
    }

    val officesDeviceApps = remember(deviceApps) {
        val matched = deviceApps.filter { app ->
            val hay = "${app.label} ${app.packageName}".lowercase()
            OfficeAppKeywords.any { hay.contains(it) }
        }
        if (matched.isNotEmpty()) matched else deviceApps.take(18)
    }

    Column(modifier = modifier.fillMaxSize()) {
        PlayBookTrayTabBar(
            activeTabIndex = tabPagerState.currentPage,
            searchQuery = searchQuery,
            isDefaultLauncher = isDefaultLauncher,
            onTabSelected = { targetIndex ->
                if (targetIndex in PlayBookTrayCategory.entries.indices) {
                    onCategorySelected(PlayBookTrayCategory.entries[targetIndex])
                }
                scope.launch { tabPagerState.animateScrollToPage(targetIndex) }
            },
            onSearchQueryChange = onSearchQueryChange,
            onRefreshDeviceApps = onRefreshDeviceApps,
            onDefaultLauncherChanged = onDefaultLauncherChanged
        )

        if (trimmedQuery.isNotEmpty()) {
            val matchingBuiltIns = remember(trimmedQuery) {
                PlayBookAppId.entries
                    .filter {
                        it.title.contains(trimmedQuery, ignoreCase = true) ||
                            it.subtitle.contains(trimmedQuery, ignoreCase = true) ||
                            it.name.contains(trimmedQuery, ignoreCase = true)
                    }
                    .map { PlayBookLauncherEntry.BuiltIn(it) }
            }
            val matchingDevice = remember(deviceApps, trimmedQuery) {
                deviceApps.filter {
                    it.label.contains(trimmedQuery, ignoreCase = true) ||
                        it.packageName.contains(trimmedQuery, ignoreCase = true)
                }
            }
            if (matchingBuiltIns.isEmpty() && matchingDevice.isEmpty()) {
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
                    builtInEntries = matchingBuiltIns,
                    deviceApps = matchingDevice,
                    deviceSectionLabel = if (matchingDevice.isNotEmpty()) "APPS DE LA TABLET · ${matchingDevice.size}" else null,
                    openAppIds = openAppIds,
                    openDeviceKeys = openDeviceKeys,
                    onOpenOfficesFolder = onOpenOfficesFolder,
                    onLaunchApp = onLaunchApp,
                    onLaunchDeviceApp = onLaunchDeviceApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            // HorizontalPager ONLY switches between category tab modules (All | Favorites | Media | Games | OFFICES)
            HorizontalPager(
                state = tabPagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> {
                        // ALL: vertical bottom -> top scroll across ALL PlayBook & installed tablet apps
                        val allBuiltIns = remember {
                            buildList {
                                add(PlayBookLauncherEntry.OfficesFolder)
                                PlayBookAppId.entries.forEach { add(PlayBookLauncherEntry.BuiltIn(it)) }
                            }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = allBuiltIns,
                            deviceApps = deviceApps,
                            deviceSectionLabel = if (deviceApps.isNotEmpty()) "TODAS LAS APLICACIONES · ${deviceApps.size}" else null,
                            openAppIds = openAppIds,
                            openDeviceKeys = openDeviceKeys,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchApp = onLaunchApp,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    1 -> {
                        // FAVORITES: vertical scroll of favorite PlayBook apps
                        val favBuiltIns = remember {
                            PlayBookAppId.entries
                                .filter { PlayBookTrayCategory.FAVORITES in it.categories }
                                .map { PlayBookLauncherEntry.BuiltIn(it) }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = favBuiltIns,
                            deviceApps = emptyList(),
                            deviceSectionLabel = null,
                            openAppIds = openAppIds,
                            openDeviceKeys = openDeviceKeys,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchApp = onLaunchApp,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    2 -> {
                        // MEDIA: vertical scroll of PlayBook & installed media apps
                        val mediaBuiltIns = remember {
                            PlayBookAppId.entries
                                .filter { PlayBookTrayCategory.MEDIA in it.categories }
                                .map { PlayBookLauncherEntry.BuiltIn(it) }
                        }
                        val mediaDeviceApps = remember(deviceApps) {
                            deviceApps.filter { it.isMedia }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = mediaBuiltIns,
                            deviceApps = mediaDeviceApps,
                            deviceSectionLabel = if (mediaDeviceApps.isNotEmpty()) "MULTIMEDIA INSTALADA · ${mediaDeviceApps.size}" else null,
                            openAppIds = openAppIds,
                            openDeviceKeys = openDeviceKeys,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchApp = onLaunchApp,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    3 -> {
                        // GAMES: vertical scroll of installed games + PlayBook mini-puzzle
                        val gameApps = remember(deviceApps) {
                            deviceApps.filter { it.isGame }
                        }
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val cols = if (maxWidth >= 640.dp) 6 else 4
                            val iconSz = if (cols == 6 && maxWidth < 760.dp) 52.dp else 56.dp
                            PlayBookGamesTabContent(
                                gameApps = gameApps,
                                openDeviceKeys = openDeviceKeys,
                                columns = cols,
                                iconSize = iconSz,
                                onLaunchApp = onLaunchApp,
                                onLaunchDeviceApp = onLaunchDeviceApp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    else -> {
                        // OFFICES tab module: vertical scroll of productivity & office apps
                        val officeBuiltIns = remember {
                            OfficesBuiltInApps.map { PlayBookLauncherEntry.BuiltIn(it) }
                        }
                        PlayBookVerticalAppsGrid(
                            builtInEntries = officeBuiltIns,
                            deviceApps = officesDeviceApps,
                            deviceSectionLabel = if (officesDeviceApps.isNotEmpty()) "OFICINA Y PRODUCTIVIDAD · ${officesDeviceApps.size}" else null,
                            openAppIds = openAppIds,
                            openDeviceKeys = openDeviceKeys,
                            onOpenOfficesFolder = onOpenOfficesFolder,
                            onLaunchApp = onLaunchApp,
                            onLaunchDeviceApp = onLaunchDeviceApp,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Vertically scrollable PlayBook app grid (bottom -> top swipe) adapting automatically
 * to Landscape (6 columns) and Portrait (4–6 columns depending on width).
 */
@Composable
private fun PlayBookVerticalAppsGrid(
    builtInEntries: List<PlayBookLauncherEntry>,
    deviceApps: List<PlayBookDeviceApp>,
    deviceSectionLabel: String?,
    openAppIds: Set<PlayBookAppId>,
    openDeviceKeys: Set<String>,
    onOpenOfficesFolder: () -> Unit,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val columns = if (maxWidth >= 640.dp) 6 else 4
        val iconSize = if (columns == 6 && maxWidth < 760.dp) 52.dp else 58.dp
        val gridState = rememberLazyGridState()
        val isTrayCollapsed = LocalTrayCollapsedFlag.current

        LaunchedEffect(isTrayCollapsed) {
            if (isTrayCollapsed && gridState.firstVisibleItemIndex > 0 || (isTrayCollapsed && gridState.firstVisibleItemScrollOffset > 0)) {
                gridState.scrollToItem(0)
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = builtInEntries,
                key = { entry ->
                    when (entry) {
                        PlayBookLauncherEntry.OfficesFolder -> "folder_offices"
                        is PlayBookLauncherEntry.BuiltIn -> "builtin_${entry.appId.name}"
                        is PlayBookLauncherEntry.Device -> "dev_inline_${entry.app.packageName}/${entry.app.activityName}"
                    }
                },
                contentType = { entry ->
                    when (entry) {
                        PlayBookLauncherEntry.OfficesFolder -> "folder_tile"
                        is PlayBookLauncherEntry.BuiltIn -> "builtin_tile"
                        is PlayBookLauncherEntry.Device -> "device_tile"
                    }
                }
            ) { entry ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (entry) {
                        is PlayBookLauncherEntry.BuiltIn -> PlayBookTrayAppTile(
                            appId = entry.appId,
                            iconSize = iconSize,
                            isRunning = entry.appId in openAppIds,
                            onClick = { onLaunchApp(entry.appId) }
                        )
                        is PlayBookLauncherEntry.Device -> PlayBookDeviceAppTile(
                            app = entry.app,
                            iconSize = iconSize,
                            isRunning = "dev_${entry.app.packageName}/${entry.app.activityName}" in openDeviceKeys,
                            onClick = { onLaunchDeviceApp(entry.app) }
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
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    PlayBookDeviceAppTile(
                        app = app,
                        iconSize = iconSize,
                        isRunning = "dev_${app.packageName}/${app.activityName}" in openDeviceKeys,
                        onClick = { onLaunchDeviceApp(app) }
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
    val folderShape = RoundedCornerShape(11.dp)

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
                        colors = listOf(Color(0x992A303B), Color(0xCC11141A))
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.42f), folderShape)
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
                    PlayBookAppIcon(PlayBookAppId.NOTES, size = (iconSize - 14.dp) / 2f)
                    PlayBookAppIcon(PlayBookAppId.CALCULATOR, size = (iconSize - 14.dp) / 2f)
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    PlayBookAppIcon(PlayBookAppId.CALENDAR, size = (iconSize - 14.dp) / 2f)
                    PlayBookAppIcon(PlayBookAppId.MESSAGES, size = (iconSize - 14.dp) / 2f)
                }
            }
        }
        Text(
            text = "OFFICES",
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.85f),
                    offset = Offset(0f, 1.2f),
                    blurRadius = 3f
                )
            ),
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
                .background(PlayBookColors.PlayBookCyan.copy(alpha = 0.55f))
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = PlayBookColors.PlayBookCyan.copy(alpha = 0.92f),
            letterSpacing = 1.1.sp,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0x558CD9FF), Color(0x188CD9FF), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun PlayBookTrayTabBar(
    activeTabIndex: Int,
    searchQuery: String,
    isDefaultLauncher: Boolean,
    onTabSelected: (Int) -> Unit,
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
                .background(Color.White.copy(alpha = 0.22f))
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xB8171B22), Color(0xC80D1015))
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
                                .background(Color.White.copy(alpha = 0.16f))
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
                        .background(Color.White.copy(alpha = 0.16f))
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
                PlayBookDefaultHomeChip(
                    isDefault = isDefaultLauncher,
                    onClick = ::requestDefaultHome
                )
                PlayBookTrayRefreshButton(onClick = onRefreshDeviceApps)
                PlayBookCompactSearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .width(156.dp)
                        .height(27.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.18f))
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
                    Brush.verticalGradient(listOf(Color(0x88243E59), Color(0x99112233)))
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else PlayBookColors.TextSilver
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(44.dp)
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
            .background(Color(0xAA080B10))
            .border(
                width = 1.dp,
                color = if (value.isNotEmpty()) PlayBookColors.PlayBookCyan else Color.White.copy(alpha = 0.24f),
                shape = shape
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Buscar apps",
            tint = if (value.isNotEmpty()) PlayBookColors.PlayBookCyan else PlayBookColors.TextDim,
            modifier = Modifier.size(14.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(text = "Buscar...", fontSize = 11.sp, color = PlayBookColors.TextDim, maxLines = 1)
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

@Composable
private fun PlayBookTrayAppTile(
    appId: PlayBookAppId,
    iconSize: Dp,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 3.dp, horizontal = 4.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            PlayBookAppIcon(appId = appId, size = iconSize)
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(7.dp)
                        .background(PlayBookColors.PlayBookCyan, CircleShape)
                )
            }
        }
        Text(
            text = appId.title,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayBookDeviceAppTile(
    app: PlayBookDeviceApp,
    iconSize: Dp,
    isRunning: Boolean = false,
    onClick: () -> Unit
) {
    // Ultra-fast single-pass GPU tile (zero .shadow() outline layers, zero triple .clip(), zero CPU text blur!)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 3.dp, horizontal = 4.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .drawBehind {
                        val cr = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        drawRoundRect(
                            color = Color(0x99161C25),
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = Color(0x3DFFFFFF),
                            cornerRadius = cr,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    },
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
                            .padding(5.dp)
                    )
                } else {
                    Text(
                        text = app.label.firstOrNull()?.uppercase() ?: "A",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlayBookColors.PlayBookCyan
                    )
                }
            }
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .padding(2.dp)
                        .size(7.dp)
                        .background(PlayBookColors.PlayBookCyan, CircleShape)
                )
            }
        }
        Text(
            text = app.label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFF3F6FA),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayBookGamesTabContent(
    gameApps: List<PlayBookDeviceApp>,
    openDeviceKeys: Set<String>,
    columns: Int,
    iconSize: Dp,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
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
                PlayBookDeviceAppTile(
                    app = game,
                    iconSize = iconSize,
                    isRunning = "dev_${game.packageName}/${game.activityName}" in openDeviceKeys,
                    onClick = { onLaunchDeviceApp(game) }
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
                        .background(Brush.verticalGradient(listOf(Color(0xFF1D2430), Color(0xFF0E1218))))
                        .border(1.dp, PlayBookColors.BevelHighlight.copy(alpha = 0.45f), cardShape)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF00A8E8), Color(0xFF005A8D)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Column {
                            Text("BLACKBERRY WORLD", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookCyan)
                            Text("Juegos en Tablet", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PlayBookBevelButton("Navegador Web", { onLaunchApp(PlayBookAppId.BROWSER) }, Modifier.weight(1f).height(34.dp), accent = true)
                        PlayBookBevelButton("Multimedia", { onLaunchApp(PlayBookAppId.MEDIA) }, Modifier.weight(1f).height(34.dp), accent = false)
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
            .background(Brush.verticalGradient(listOf(Color(0xFF1A202B), Color(0xFF11151D))))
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
