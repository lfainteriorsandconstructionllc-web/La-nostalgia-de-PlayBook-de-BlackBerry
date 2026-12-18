package com.lfa.bbplaybook.launcher

import android.content.Context
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lfa.bbplaybook.designsystem.PlayBookAppId
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookDeviceApp
import com.lfa.bbplaybook.designsystem.PlayBookInstalledAppsStore
import com.lfa.bbplaybook.designsystem.PlayBookOpenCard
import com.lfa.bbplaybook.designsystem.PlayBookOrientationMode
import com.lfa.bbplaybook.designsystem.PlayBookStatusBar
import com.lfa.bbplaybook.designsystem.PlayBookStockWallpaper
import com.lfa.bbplaybook.designsystem.PlayBookTrayCategory
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val OPEN_CARDS_PREFS = "playbook_open_cards_prefs"
private const val KEY_EXTERNAL_CARDS = "external_open_cards_v1"

@Composable
fun PlayBookShellHost(
    initialApp: PlayBookAppId? = null,
    initialFolder: String? = null,
    intentNonce: Int = 0,
    resumeNonce: Int = 0,
    hasAccelerometer: Boolean = false,
    orientationMode: PlayBookOrientationMode = PlayBookOrientationMode.LANDSCAPE,
    onOrientationModeChange: (PlayBookOrientationMode) -> Unit = {},
    appContent: @Composable (appId: PlayBookAppId, onMinimize: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val deviceApps by PlayBookInstalledAppsStore.apps.collectAsState()

    var isDefaultLauncher by remember {
        mutableStateOf(PlayBookDefaultLauncherHelper.isDefaultHomeLauncher(context))
    }
    var currentHomeLabel by remember {
        mutableStateOf(PlayBookDefaultLauncherHelper.currentHomeLauncherLabel(context))
    }

    var activeBuiltInName by rememberSaveable { mutableStateOf(initialApp?.name) }
    val activeBuiltInApp: PlayBookAppId? = activeBuiltInName?.let {
        runCatching { PlayBookAppId.valueOf(it) }.getOrNull()
    }

    var openCards by remember { mutableStateOf(buildInitialOpenCards(initialApp)) }
    var restoredExternalCardsOnce by remember { mutableStateOf(false) }

    var selectedCategory by remember { mutableStateOf(PlayBookTrayCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var openFolderName by rememberSaveable {
        mutableStateOf(if (initialFolder == "OFFICES") "OFFICES" else null)
    }
    var quickControlsState by remember { mutableStateOf(PlayBookQuickControlsState()) }

    // Zero-allocation continuous 1:1 iPhone-style sheet & window states (0f..1f):
    // Direct float writes during drag (zero coroutines / zero JobCancellationException),
    // critically-damped spring settle ONLY on finger release!
    var trayProgress by remember {
        mutableFloatStateOf(if (initialFolder == "OFFICES" || initialFolder == "ALL") 1f else 0f)
    }
    var settingsProgress by remember {
        mutableFloatStateOf(if (initialFolder == "SETTINGS") 1f else 0f)
    }

    var morphingCard by remember {
        mutableStateOf(activeBuiltInApp?.let { createPlayBookOpenCard(it) })
    }
    var pendingExternalReturn by remember { mutableStateOf<PlayBookDeviceApp?>(null) }
    var zoomProgress by remember { mutableFloatStateOf(if (activeBuiltInApp != null) 1f else 0f) }
    var appFollowX by remember { mutableFloatStateOf(0f) }
    var appFollowY by remember { mutableFloatStateOf(0f) }

    var traySettleJob by remember { mutableStateOf<Job?>(null) }
    var settingsSettleJob by remember { mutableStateOf<Job?>(null) }
    var appSettleJob by remember { mutableStateOf<Job?>(null) }

    var isActivelyDraggingTray by remember { mutableStateOf(false) }
    var trayDragOrigin by remember { mutableFloatStateOf(trayProgress) }
    var lastTrayDeltaY by remember { mutableFloatStateOf(0f) }

    var isActivelyDraggingSettings by remember { mutableStateOf(false) }
    var settingsDragOrigin by remember { mutableFloatStateOf(settingsProgress) }
    var lastSettingsDeltaY by remember { mutableFloatStateOf(0f) }

    val carouselListState = rememberLazyListState()
    val homePagerState = rememberPagerState(
        initialPage = if (initialFolder == "DISCOVER" || initialFolder == "GOOGLE") 0 else 1,
        pageCount = { 2 }
    )
    var discoverReaderUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var discoverReaderTitle by rememberSaveable { mutableStateOf("Google Discover") }
    val coroutineScope = rememberCoroutineScope()

    suspend fun animateTrayTo(
        target: Float,
        initialVelocity: Float = 0f,
        spec: AnimationSpec<Float> = PlayBookIosPhysics.SheetSpring
    ) {
        val start = trayProgress
        if (abs(start - target) < 0.0005f && abs(initialVelocity) < 0.01f) {
            trayProgress = target
            return
        }
        animate(
            initialValue = start,
            targetValue = target,
            initialVelocity = initialVelocity,
            animationSpec = spec
        ) { value, _ ->
            trayProgress = value.coerceIn(0f, 1f)
        }
        trayProgress = target
    }

    suspend fun animateSettingsTo(
        target: Float,
        initialVelocity: Float = 0f,
        spec: AnimationSpec<Float> = PlayBookIosPhysics.SheetSpring
    ) {
        val start = settingsProgress
        if (abs(start - target) < 0.0005f && abs(initialVelocity) < 0.01f) {
            settingsProgress = target
            return
        }
        animate(
            initialValue = start,
            targetValue = target,
            initialVelocity = initialVelocity,
            animationSpec = spec
        ) { value, _ ->
            settingsProgress = value.coerceIn(0f, 1f)
        }
        settingsProgress = target
    }

    suspend fun animateZoomTo(
        target: Float,
        initialVelocity: Float = 0f,
        spec: AnimationSpec<Float> = PlayBookIosPhysics.WindowMorphSpring
    ) {
        val start = zoomProgress
        if (abs(start - target) < 0.0005f && abs(initialVelocity) < 0.01f) {
            zoomProgress = target
            return
        }
        animate(
            initialValue = start,
            targetValue = target,
            initialVelocity = initialVelocity,
            animationSpec = spec
        ) { value, _ ->
            zoomProgress = value.coerceIn(0f, 1f)
        }
        zoomProgress = target
    }

    val isAtLeftmostCard by remember(openCards.size) {
        derivedStateOf {
            if (openCards.isEmpty()) return@derivedStateOf true
            val layoutInfo = carouselListState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                carouselListState.firstVisibleItemIndex == 0
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                val centeredIdx = visibleItems.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index ?: 0
                centeredIdx == 0
            }
        }
    }

    val leadCardKey = openCards.firstOrNull()?.cardKey
    LaunchedEffect(leadCardKey) {
        if (leadCardKey != null) {
            carouselListState.scrollToItem(0)
        }
    }

    fun persistExternalCardKeys(cards: List<PlayBookOpenCard>) {
        val externalKeys = cards.mapNotNull { c ->
            c.deviceApp?.let { "${it.packageName}/${it.activityName}" }
        }.take(16)
        context.getSharedPreferences(OPEN_CARDS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXTERNAL_CARDS, externalKeys.joinToString("\n"))
            .apply()
    }

    fun refreshDefaultLauncherStatus() {
        isDefaultLauncher = PlayBookDefaultLauncherHelper.isDefaultHomeLauncher(context)
        currentHomeLabel = PlayBookDefaultLauncherHelper.currentHomeLauncherLabel(context)
    }

    fun toggleQuickRotate90() {
        val isPortraitNow = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val target = if (isPortraitNow) {
            PlayBookOrientationMode.LANDSCAPE
        } else {
            PlayBookOrientationMode.PORTRAIT
        }
        onOrientationModeChange(target)
    }

    LaunchedEffect(Unit) {
        PlayBookInstalledAppsStore.loadIfNeeded(context)
    }

    LaunchedEffect(deviceApps) {
        if (!restoredExternalCardsOnce && deviceApps.isNotEmpty()) {
            restoredExternalCardsOnce = true
            val saved = context.getSharedPreferences(OPEN_CARDS_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_EXTERNAL_CARDS, null)
                .orEmpty()
                .split("\n")
                .filter { it.isNotBlank() }
            if (saved.isNotEmpty()) {
                val appByKey = deviceApps.associateBy { "${it.packageName}/${it.activityName}" }
                val restoredCards = saved.mapNotNull { key ->
                    appByKey[key]?.let { createPlayBookDeviceOpenCard(it) }
                }
                if (restoredCards.isNotEmpty()) {
                    val existingKeys = openCards.map { it.cardKey }.toSet()
                    val uniqueRestored = restoredCards.filterNot { it.cardKey in existingKeys }
                    if (uniqueRestored.isNotEmpty()) {
                        openCards = uniqueRestored + openCards
                    }
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshDefaultLauncherStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun promoteOrAddBuiltInCard(appId: PlayBookAppId): PlayBookOpenCard {
        val targetKey = "bb_${appId.name}"
        val existing = openCards.find { it.cardKey == targetKey } ?: createPlayBookOpenCard(appId)
        val updated = listOf(existing) + openCards.filterNot { it.cardKey == targetKey }
        openCards = updated
        persistExternalCardKeys(updated)
        return existing
    }

    fun promoteOrAddDeviceCard(app: PlayBookDeviceApp): PlayBookOpenCard {
        val targetKey = "dev_${app.packageName}/${app.activityName}"
        val existing = openCards.find { it.cardKey == targetKey } ?: createPlayBookDeviceOpenCard(app)
        val updated = listOf(existing) + openCards.filterNot { it.cardKey == targetKey }
        openCards = updated
        persistExternalCardKeys(updated)
        return existing
    }

    // Silky iPhone spring zoom-in from Card / Tray -> Fullscreen (parallel tray glide, zero jump)
    fun launchBuiltInApp(appId: PlayBookAppId) {
        discoverReaderUrl = null
        pendingExternalReturn = null
        val card = promoteOrAddBuiltInCard(appId)
        activeBuiltInName = appId.name
        morphingCard = card

        traySettleJob?.cancel()
        settingsSettleJob?.cancel()
        appSettleJob?.cancel()
        isActivelyDraggingTray = false
        isActivelyDraggingSettings = false

        appSettleJob = coroutineScope.launch {
            if (settingsProgress > 0.001f) {
                settingsSettleJob = launch { animateSettingsTo(0f) }
            }
            if (trayProgress > 0.001f) {
                traySettleJob = launch {
                    animateTrayTo(0f)
                    openFolderName = null
                }
            } else {
                openFolderName = null
            }
            if (homePagerState.currentPage != 1) {
                homePagerState.scrollToPage(1)
            }
            carouselListState.scrollToItem(0)
            appFollowX = 0f
            appFollowY = 0f
            zoomProgress = 0f
            animateZoomTo(1f, spec = PlayBookIosPhysics.WindowMorphSpring)
        }
    }

    fun launchExternalDeviceApp(app: PlayBookDeviceApp) {
        discoverReaderUrl = null
        activeBuiltInName = null
        val card = promoteOrAddDeviceCard(app)
        morphingCard = card
        pendingExternalReturn = app

        traySettleJob?.cancel()
        settingsSettleJob?.cancel()
        appSettleJob?.cancel()
        isActivelyDraggingTray = false
        isActivelyDraggingSettings = false

        appSettleJob = coroutineScope.launch {
            if (settingsProgress > 0.001f) {
                settingsSettleJob = launch { animateSettingsTo(0f) }
            }
            if (trayProgress > 0.001f) {
                traySettleJob = launch {
                    animateTrayTo(0f)
                    openFolderName = null
                }
            } else {
                openFolderName = null
            }
            if (homePagerState.currentPage != 1) {
                homePagerState.scrollToPage(1)
            }
            carouselListState.scrollToItem(0)
            appFollowX = 0f
            appFollowY = 0f
            zoomProgress = 0f
            animateZoomTo(1f, spec = PlayBookIosPhysics.WindowMorphSpring)
            val launched = PlayBookDefaultLauncherHelper.launchPackage(
                context = context,
                packageName = app.packageName,
                activityName = app.activityName,
                smoothFade = true
            )
            if (!launched) {
                pendingExternalReturn = null
                animateZoomTo(0f, spec = PlayBookIosPhysics.WindowMorphSpring)
                morphingCard = null
            }
        }
    }

    // Silky iPhone spring shrink from exact current finger-drag state -> centered Windowed Card
    fun minimizeActiveApp(initialVelocityProgress: Float = 0f) {
        val currentCard = morphingCard ?: activeBuiltInApp?.let { promoteOrAddBuiltInCard(it) }
        pendingExternalReturn = null

        if (currentCard == null) {
            activeBuiltInName = null
            morphingCard = null
            return
        }

        if (currentCard.appId != null) {
            promoteOrAddBuiltInCard(currentCard.appId!!)
        } else if (currentCard.deviceApp != null) {
            promoteOrAddDeviceCard(currentCard.deviceApp!!)
        }

        appSettleJob?.cancel()
        appSettleJob = coroutineScope.launch {
            if (settingsProgress > 0.001f) {
                settingsSettleJob?.cancel()
                settingsSettleJob = launch { animateSettingsTo(0f) }
            }
            if (trayProgress > 0.001f) {
                traySettleJob?.cancel()
                traySettleJob = launch {
                    animateTrayTo(0f)
                    openFolderName = null
                }
            }
            carouselListState.scrollToItem(0)
            val startX = appFollowX
            val startY = appFollowY
            coroutineScope {
                if (abs(startX) > 0.5f) {
                    launch {
                        animate(startX, 0f, animationSpec = PlayBookIosPhysics.WindowMorphSpring) { v, _ ->
                            appFollowX = v
                        }
                        appFollowX = 0f
                    }
                } else {
                    appFollowX = 0f
                }
                if (abs(startY) > 0.5f) {
                    launch {
                        animate(startY, 0f, animationSpec = PlayBookIosPhysics.WindowMorphSpring) { v, _ ->
                            appFollowY = v
                        }
                        appFollowY = 0f
                    }
                } else {
                    appFollowY = 0f
                }
                launch {
                    animateZoomTo(
                        target = 0f,
                        initialVelocity = initialVelocityProgress,
                        spec = PlayBookIosPhysics.WindowMorphSpring
                    )
                }
            }
            activeBuiltInName = null
            morphingCard = null
        }
    }

    fun openCard(card: PlayBookOpenCard) {
        when {
            card.appId != null -> launchBuiltInApp(card.appId!!)
            card.deviceApp != null -> launchExternalDeviceApp(card.deviceApp!!)
        }
    }

    fun closeCard(cardKey: String) {
        val updated = openCards.filterNot { it.cardKey == cardKey }
        openCards = updated
        persistExternalCardKeys(updated)
        if (morphingCard?.cardKey == cardKey) {
            appSettleJob?.cancel()
            activeBuiltInName = null
            morphingCard = null
            zoomProgress = 0f
            appFollowX = 0f
            appFollowY = 0f
        }
    }

    LaunchedEffect(resumeNonce) {
        val returningApp = pendingExternalReturn
        if (resumeNonce > 0 && returningApp != null) {
            pendingExternalReturn = null
            activeBuiltInName = null
            val card = promoteOrAddDeviceCard(returningApp)
            morphingCard = card
            appSettleJob?.cancel()
            appFollowX = 0f
            appFollowY = 0f
            carouselListState.scrollToItem(0)
            zoomProgress = 1f
            animateZoomTo(0f, spec = PlayBookIosPhysics.WindowMorphSpring)
            morphingCard = null
        }
    }

    BackHandler(enabled = true) {
        when {
            settingsProgress > 0.05f -> {
                settingsSettleJob?.cancel()
                settingsSettleJob = coroutineScope.launch { animateSettingsTo(0f) }
            }
            activeBuiltInApp != null || (morphingCard != null && zoomProgress > 0.1f) -> minimizeActiveApp()
            discoverReaderUrl != null -> discoverReaderUrl = null
            homePagerState.currentPage == 0 -> {
                coroutineScope.launch { homePagerState.animateScrollToPage(1) }
            }
            openFolderName != null -> openFolderName = null
            trayProgress > 0.05f -> {
                traySettleJob?.cancel()
                traySettleJob = coroutineScope.launch { animateTrayTo(0f) }
            }
            else -> Unit
        }
    }

    LaunchedEffect(initialApp, initialFolder, intentNonce) {
        if (intentNonce == 0 && initialApp == null && initialFolder == null) return@LaunchedEffect
        traySettleJob?.cancel()
        settingsSettleJob?.cancel()
        appSettleJob?.cancel()
        pendingExternalReturn = null
        appFollowX = 0f
        appFollowY = 0f
        when {
            initialApp != null -> {
                settingsProgress = 0f
                trayProgress = 0f
                openFolderName = null
                val card = promoteOrAddBuiltInCard(initialApp)
                activeBuiltInName = initialApp.name
                morphingCard = card
                zoomProgress = 1f
            }
            initialFolder == "SETTINGS" -> {
                activeBuiltInName = null
                morphingCard = null
                zoomProgress = 0f
                trayProgress = 0f
                openFolderName = null
                animateSettingsTo(1f)
            }
            initialFolder == "OFFICES" -> {
                settingsProgress = 0f
                activeBuiltInName = null
                morphingCard = null
                zoomProgress = 0f
                openFolderName = "OFFICES"
                animateTrayTo(1f)
            }
            initialFolder == "ALL" -> {
                settingsProgress = 0f
                activeBuiltInName = null
                morphingCard = null
                zoomProgress = 0f
                openFolderName = null
                animateTrayTo(1f)
            }
            initialFolder == "HOME" -> {
                settingsProgress = 0f
                activeBuiltInName = null
                morphingCard = null
                discoverReaderUrl = null
                zoomProgress = 0f
                trayProgress = 0f
                openFolderName = null
                homePagerState.scrollToPage(1)
                carouselListState.scrollToItem(0)
            }
            initialFolder == "DISCOVER" || initialFolder == "GOOGLE" -> {
                settingsProgress = 0f
                activeBuiltInName = null
                morphingCard = null
                discoverReaderUrl = null
                zoomProgress = 0f
                trayProgress = 0f
                openFolderName = null
                homePagerState.scrollToPage(0)
            }
        }
    }

    val statusBarHeight = 38.dp
    val dockHeight = 104.dp
    val statusBarHeightPx = with(density) { statusBarHeight.toPx() }
    val dockHeightPx = with(density) { dockHeight.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.ObsidianBase)
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val isPortrait = screenH > screenW

        val carouselStageH = (screenH - statusBarHeight - dockHeight).coerceAtLeast(160.dp)
        val cardW = if (isPortrait) {
            (screenW * 0.82f).coerceIn(240.dp, 540.dp)
        } else {
            val ch = (carouselStageH - 48.dp).coerceIn(130.dp, 340.dp)
            (ch * 1.62f).coerceIn(210.dp, (screenW * 0.62f).coerceAtLeast(360.dp))
        }
        val cardH = if (isPortrait) {
            (cardW / 1.56f).coerceIn(170.dp, 350.dp)
        } else {
            (carouselStageH - 48.dp).coerceIn(130.dp, 340.dp)
        }
        val startScaleX = (cardW.value / screenW.value.coerceAtLeast(1f)).coerceIn(0.42f, 0.84f)
        val startScaleY = (cardH.value / screenH.value.coerceAtLeast(1f)).coerceIn(0.36f, 0.72f)
        val cardCenterOffsetYPx = with(density) { ((statusBarHeight - dockHeight - 14.dp) / 2f).toPx() }
        val screenHPx = with(density) { screenH.toPx().coerceAtLeast(1f) }
        val desktopHeightPx = (screenHPx - statusBarHeightPx).coerceAtLeast(1f)
        val maxTrayTravelPx = (desktopHeightPx - dockHeightPx).coerceAtLeast(1f)
        val maxSettingsTravelPx = (desktopHeightPx - with(density) { 86.dp.toPx() }).coerceAtLeast(220f)

        fun dragTrayBy(dy: Float) {
            if (!isActivelyDraggingTray) {
                traySettleJob?.cancel()
                traySettleJob = null
                isActivelyDraggingTray = true
                trayDragOrigin = trayProgress
                lastTrayDeltaY = 0f
            }
            if (abs(dy) > 0.25f) {
                lastTrayDeltaY = dy
            }
            trayProgress = (trayProgress - (dy / maxTrayTravelPx)).coerceIn(0f, 1f)
        }

        fun settleTray(velocityY: Float) {
            traySettleJob?.cancel()
            val origin = if (isActivelyDraggingTray) trayDragOrigin else trayProgress
            val lastDy = lastTrayDeltaY
            isActivelyDraggingTray = false
            lastTrayDeltaY = 0f

            val cur = trayProgress
            // Effortless directional hysteresis (~10% / ~90 dp) + gentle flick sensitivity (105 px/s):
            val target = when {
                velocityY < -105f -> 1f
                velocityY > 105f -> 0f
                origin < 0.5f -> if (cur >= 0.10f && lastDy <= 0.8f) 1f else 0f
                else -> if (cur <= 0.90f && lastDy >= -0.8f) 0f else 1f
            }
            val normVel = (-velocityY / maxTrayTravelPx).coerceIn(-6.5f, 6.5f)
            traySettleJob = coroutineScope.launch {
                animateTrayTo(target = target, initialVelocity = normVel)
                if (target == 0f) {
                    openFolderName = null
                }
            }
        }

        fun dragSettingsBy(dy: Float) {
            if (!isActivelyDraggingSettings) {
                settingsSettleJob?.cancel()
                settingsSettleJob = null
                isActivelyDraggingSettings = true
                settingsDragOrigin = settingsProgress
                lastSettingsDeltaY = 0f
            }
            if (abs(dy) > 0.25f) {
                lastSettingsDeltaY = dy
            }
            settingsProgress = (settingsProgress + (dy / maxSettingsTravelPx)).coerceIn(0f, 1f)
        }

        fun settleSettings(velocityY: Float) {
            settingsSettleJob?.cancel()
            val origin = if (isActivelyDraggingSettings) settingsDragOrigin else settingsProgress
            val lastDy = lastSettingsDeltaY
            isActivelyDraggingSettings = false
            lastSettingsDeltaY = 0f

            val cur = settingsProgress
            val target = when {
                velocityY > 115f -> 1f
                velocityY < -115f -> 0f
                origin < 0.5f -> if (cur >= 0.12f && lastDy >= -0.8f) 1f else 0f
                else -> if (cur <= 0.88f && lastDy <= 0.8f) 0f else 1f
            }
            val normVel = (velocityY / maxSettingsTravelPx).coerceIn(-6.5f, 6.5f)
            settingsSettleJob = coroutineScope.launch {
                animateSettingsTo(target = target, initialVelocity = normVel)
            }
        }

        fun toggleSettingsAnimated() {
            settingsSettleJob?.cancel()
            isActivelyDraggingSettings = false
            settingsSettleJob = coroutineScope.launch {
                val target = if (settingsProgress > 0.45f) 0f else 1f
                animateSettingsTo(target)
            }
        }

        fun dragOpenAppBy(dx: Float, dy: Float) {
            appSettleJob?.cancel()
            appSettleJob = null
            val nextY = (appFollowY + dy * 0.44f)
                .coerceIn(-screenHPx * 0.34f, screenHPx * 0.46f)
            val nextX = (appFollowX + dx * 0.36f)
                .coerceIn(-screenHPx * 0.30f, screenHPx * 0.30f)
            val pullMagnitude = abs(nextY) / 0.44f
            val nextZoom = (1f - (pullMagnitude / (screenHPx * 0.72f))).coerceIn(0.24f, 1f)
            appFollowX = nextX
            appFollowY = nextY
            zoomProgress = nextZoom
        }

        fun settleOpenAppDrag(velocityY: Float) {
            appSettleJob?.cancel()
            val pullPixels = abs(appFollowY) / 0.44f
            val downThreshold = with(density) { 54.dp.toPx() }
            val shouldMinimize = when {
                appFollowY >= 0f && (pullPixels >= downThreshold || velocityY > 320f) -> true
                appFollowY < 0f && (pullPixels >= downThreshold * 0.85f || velocityY < -320f) -> true
                zoomProgress < 0.88f -> true
                else -> false
            }
            if (shouldMinimize) {
                val normVel = (-abs(velocityY) / (screenHPx * 0.72f)).coerceIn(-5.5f, 0f)
                minimizeActiveApp(initialVelocityProgress = normVel)
            } else {
                val startX = appFollowX
                val startY = appFollowY
                appSettleJob = coroutineScope.launch {
                    launch {
                        animate(startX, 0f, animationSpec = PlayBookIosPhysics.SnapBackSpring) { v, _ ->
                            appFollowX = v
                        }
                        appFollowX = 0f
                    }
                    launch {
                        animate(startY, 0f, animationSpec = PlayBookIosPhysics.SnapBackSpring) { v, _ ->
                            appFollowY = v
                        }
                        appFollowY = 0f
                    }
                    launch {
                        animateZoomTo(1f, spec = PlayBookIosPhysics.SnapBackSpring)
                    }
                }
            }
        }

        // LAYER 1: Persistent PlayBook Home Desktop + Left (-1) Google Discover Feed
        // derivedStateOf prevents per-pixel recomposition of PlayBookShellHost during drags!
        val canSwipeHomePager by remember {
            derivedStateOf {
                val onDiscover = homePagerState.currentPage == 0 || homePagerState.targetPage == 0
                trayProgress < 0.04f &&
                    openFolderName == null &&
                    settingsProgress < 0.04f &&
                    zoomProgress < 0.02f &&
                    discoverReaderUrl == null &&
                    (onDiscover || isAtLeftmostCard)
            }
        }

        val discoverSnapConnection = remember(homePagerState) {
            object : NestedScrollConnection {
                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    val pos = homePagerState.currentPage + homePagerState.currentPageOffsetFraction
                    if (pos > 0.002f && pos < 0.998f) {
                        val target = when {
                            available.x > 320f -> 0
                            available.x < -320f -> 1
                            pos < 0.80f -> 0
                            else -> 1
                        }
                        homePagerState.animateScrollToPage(target)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        LaunchedEffect(
            homePagerState.isScrollInProgress,
            carouselListState.isScrollInProgress,
            homePagerState.currentPageOffsetFraction
        ) {
            if (!homePagerState.isScrollInProgress &&
                !carouselListState.isScrollInProgress &&
                abs(homePagerState.currentPageOffsetFraction) > 0.005f
            ) {
                val pos = homePagerState.currentPage + homePagerState.currentPageOffsetFraction
                val target = if (pos < 0.78f) 0 else 1
                homePagerState.animateScrollToPage(target)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val ep = zoomProgress.coerceIn(0f, 1f)
                    val recScale = 1f - (0.055f * ep)
                    scaleX = recScale
                    scaleY = recScale
                    alpha = 1f - (0.28f * ep)
                }
        ) {
            PlayBookStockWallpaper(modifier = Modifier.fillMaxSize())

            HorizontalPager(
                state = homePagerState,
                userScrollEnabled = canSwipeHomePager,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarHeight)
            ) { page ->
                if (page == 0) {
                    PlayBookGoogleDiscoverPanel(
                        deviceApps = deviceApps,
                        readerUrl = discoverReaderUrl,
                        readerTitle = discoverReaderTitle,
                        onOpenReader = { url, title ->
                            discoverReaderUrl = url
                            discoverReaderTitle = title
                        },
                        onCloseReader = { discoverReaderUrl = null },
                        onLaunchDeviceApp = ::launchExternalDeviceApp,
                        onReturnToCards = {
                            discoverReaderUrl = null
                            coroutineScope.launch {
                                homePagerState.animateScrollToPage(1)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PlayBookHomeDesktop(
                        openCards = openCards,
                        carouselListState = carouselListState,
                        zoomingCardKey = morphingCard?.cardKey,
                        zoomProgressProvider = { zoomProgress.coerceIn(0f, 1f) },
                        selectedCategory = selectedCategory,
                        searchQuery = searchQuery,
                        deviceApps = deviceApps,
                        isDefaultLauncher = isDefaultLauncher,
                        trayProgressProvider = { trayProgress },
                        maxTrayTravelPx = maxTrayTravelPx,
                        dockHeight = dockHeight,
                        openFolderName = openFolderName,
                        onToggleTrayExpand = {
                            traySettleJob?.cancel()
                            isActivelyDraggingTray = false
                            traySettleJob = coroutineScope.launch {
                                if (trayProgress > 0.5f) {
                                    animateTrayTo(0f)
                                    openFolderName = null
                                } else {
                                    animateTrayTo(1f)
                                }
                            }
                        },
                        onTrayDragDelta = ::dragTrayBy,
                        onTrayDragEnd = ::settleTray,
                        onOpenFolder = { folderName ->
                            openFolderName = folderName
                            traySettleJob?.cancel()
                            isActivelyDraggingTray = false
                            traySettleJob = coroutineScope.launch {
                                animateTrayTo(1f)
                            }
                        },
                        onCloseFolder = { openFolderName = null },
                        onOpenCard = ::openCard,
                        onCloseCard = ::closeCard,
                        onCloseAllCards = {
                            openCards = emptyList()
                            persistExternalCardKeys(emptyList())
                        },
                        onRestoreWorkspace = {
                            openCards = defaultPlayBookOpenCards()
                            persistExternalCardKeys(openCards)
                        },
                        onOpenGoogleDiscover = {
                            coroutineScope.launch {
                                homePagerState.animateScrollToPage(0)
                            }
                        },
                        onCategorySelected = {
                            openFolderName = null
                            selectedCategory = it
                        },
                        onSearchQueryChange = { searchQuery = it },
                        onLaunchApp = ::launchBuiltInApp,
                        onLaunchDeviceApp = ::launchExternalDeviceApp,
                        onOpenSettings = ::toggleSettingsAnimated,
                        onRefreshDeviceApps = {
                            coroutineScope.launch {
                                PlayBookInstalledAppsStore.loadIfNeeded(context, forceRefresh = true)
                            }
                        },
                        onDefaultLauncherChanged = ::refreshDefaultLauncherStatus,
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(discoverSnapConnection)
                    )
                }
            }
        }

        // LAYER 2: Soft translucent dim scrim behind the zooming app window (pure drawBehind — zero recomposition)
        val showZoomScrim by remember { derivedStateOf { zoomProgress > 0.004f } }
        if (showZoomScrim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(Color.Black.copy(alpha = 0.50f * zoomProgress.coerceIn(0f, 1f)))
                    }
            )
        }

        // LAYER 3: Smoothly Morphing App Window (stationary touch coordinate frame + 1:1 GPU window transform)
        val activeMorph = morphingCard
        val showMorphWindow by remember(activeMorph, activeBuiltInApp) {
            derivedStateOf { activeMorph != null && (zoomProgress > 0.004f || activeBuiltInApp != null) }
        }
        val isDraggingMorphWindow by remember {
            derivedStateOf { abs(appFollowY) > 1.5f || zoomProgress < 0.995f }
        }
        if (activeMorph != null && showMorphWindow) {
            PlayBookStationaryAppGestureFrame(
                enabled = activeMorph.appId != null,
                isDraggingWindow = isDraggingMorphWindow,
                onDragWindowDelta = ::dragOpenAppBy,
                onDragWindowEnd = ::settleOpenAppDrag,
                onSettingsDragDelta = ::dragSettingsBy,
                onSettingsDragEnd = ::settleSettings
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val ep = zoomProgress.coerceIn(0f, 1f)
                            scaleX = startScaleX + (1f - startScaleX) * ep
                            scaleY = startScaleY + (1f - startScaleY) * ep
                            translationX = appFollowX
                            translationY = cardCenterOffsetYPx * (1f - ep) + appFollowY
                            alpha = (ep / 0.11f).coerceIn(0f, 1f)
                            val cornerDp = (20f * (1f - ep)).coerceIn(0f, 22f).dp
                            shape = RoundedCornerShape(cornerDp)
                            clip = true
                            shadowElevation = (24f * (1f - ep)).dp.toPx()
                        }
                        .background(PlayBookColors.SlateSurface)
                ) {
                    val builtIn = activeMorph.appId
                    if (builtIn != null) {
                        appContent(builtIn) { minimizeActiveApp() }
                    } else {
                        PlayBookMiniCardPreviewContent(card = activeMorph)
                    }
                }
            }
        }

        // LAYER 4: Top PlayBook Status Bar gliding smoothly up/down + live 1:1 finger pull-down for Settings
        val showStatusBar by remember {
            derivedStateOf { maxOf(settingsProgress, (1f - zoomProgress).coerceIn(0f, 1f)) > 0.01f }
        }
        val isTrayOpenForStatusBar by remember {
            derivedStateOf { trayProgress > 0.05f }
        }
        if (showStatusBar) {
            val statusTitle = when {
                activeBuiltInApp != null -> activeBuiltInApp.title
                homePagerState.currentPage == 0 -> "Google Discover"
                else -> ""
            }
            PlayBookStatusBar(
                activeTitle = statusTitle,
                rotationLocked = orientationMode != PlayBookOrientationMode.AUTO_SENSOR,
                notificationCount = 537,
                onNotificationsClick = { launchBuiltInApp(PlayBookAppId.MESSAGES) },
                onHomeClick = when {
                    activeBuiltInApp != null -> { { minimizeActiveApp() } }
                    homePagerState.currentPage == 0 -> {
                        {
                            discoverReaderUrl = null
                            coroutineScope.launch { homePagerState.animateScrollToPage(1) }
                        }
                    }
                    isTrayOpenForStatusBar -> {
                        {
                            traySettleJob?.cancel()
                            isActivelyDraggingTray = false
                            traySettleJob = coroutineScope.launch {
                                animateTrayTo(0f)
                                openFolderName = null
                            }
                        }
                    }
                    else -> null
                },
                onRotationToggle = ::toggleQuickRotate90,
                onClockClick = { launchBuiltInApp(PlayBookAppId.CLOCK) },
                onSettingsClick = ::toggleSettingsAnimated,
                onSettingsDragDelta = ::dragSettingsBy,
                onSettingsDragEnd = ::settleSettings,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        val vis = maxOf(settingsProgress, (1f - zoomProgress).coerceIn(0f, 1f))
                        translationY = -statusBarHeightPx * (1f - vis)
                        alpha = vis
                    }
            )
        }

        // LAYER 5: Continuous 1:1 Top-Pull Settings Sheet
        PlayBookQuickControlsOverlay(
            openFraction = settingsProgress,
            state = quickControlsState,
            orientationMode = orientationMode,
            hasAccelerometer = hasAccelerometer,
            installedAppsCount = deviceApps.size,
            isDefaultLauncher = isDefaultLauncher,
            currentHomeLabel = currentHomeLabel,
            onOrientationModeChange = onOrientationModeChange,
            onQuickRotateToggle = ::toggleQuickRotate90,
            onDefaultLauncherChanged = ::refreshDefaultLauncherStatus,
            onStateChange = { quickControlsState = it },
            onDragDelta = ::dragSettingsBy,
            onDragEnd = ::settleSettings,
            onDismiss = {
                settingsSettleJob?.cancel()
                isActivelyDraggingSettings = false
                settingsSettleJob = coroutineScope.launch { animateSettingsTo(0f) }
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarHeight)
        )

        val dimAlpha = ((1f - quickControlsState.brightness) * 0.45f).coerceIn(0f, 0.36f)
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }
    }
}

private fun buildInitialOpenCards(initialApp: PlayBookAppId?): List<PlayBookOpenCard> {
    val defaults = defaultPlayBookOpenCards()
    if (initialApp == null) return defaults
    val target = defaults.find { it.appId == initialApp } ?: createPlayBookOpenCard(initialApp)
    return listOf(target) + defaults.filterNot { it.appId == initialApp }
}

@Composable
private fun PlayBookHomeDesktop(
    openCards: List<PlayBookOpenCard>,
    carouselListState: LazyListState,
    zoomingCardKey: String?,
    zoomProgressProvider: () -> Float,
    selectedCategory: PlayBookTrayCategory,
    searchQuery: String,
    deviceApps: List<PlayBookDeviceApp>,
    isDefaultLauncher: Boolean,
    trayProgressProvider: () -> Float,
    maxTrayTravelPx: Float,
    dockHeight: androidx.compose.ui.unit.Dp,
    openFolderName: String?,
    onToggleTrayExpand: () -> Unit,
    onTrayDragDelta: (Float) -> Unit,
    onTrayDragEnd: (Float) -> Unit,
    onOpenFolder: (String) -> Unit,
    onCloseFolder: () -> Unit,
    onOpenCard: (PlayBookOpenCard) -> Unit,
    onCloseCard: (String) -> Unit,
    onCloseAllCards: () -> Unit,
    onRestoreWorkspace: () -> Unit,
    onOpenGoogleDiscover: () -> Unit,
    onCategorySelected: (PlayBookTrayCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (PlayBookAppId) -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshDeviceApps: () -> Unit,
    onDefaultLauncherChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val openBuiltInIds = remember(openCards) { openCards.mapNotNull { it.appId }.toSet() }
    val openDeviceKeys = remember(openCards) {
        openCards.mapNotNull { it.deviceApp?.let { d -> "dev_${d.packageName}/${d.activityName}" } }.toSet()
    }
    val isTrayCollapsed by remember { derivedStateOf { trayProgressProvider() <= 0.002f } }
    val isTrayBlockingCards by remember { derivedStateOf { trayProgressProvider() > 0.04f } }
    val currentTrayProvider by rememberUpdatedState(trayProgressProvider)
    val currentOnTrayDelta by rememberUpdatedState(onTrayDragDelta)
    val currentOnTrayEnd by rememberUpdatedState(onTrayDragEnd)

    // Stationary screen-space NestedScrollConnection:
    // - Zero multi-tab state races: LazyVerticalGrid natively consumes scroll until row 0,
    //   then passes leftover downward delta synchronously into onPostScroll -> onPreScroll.
    // - ONLY onPreFling settles the sheet (prevents Compose onPostFling(Velocity.Zero) from cancelling flicks!).
    val stationaryTrayNestedScroll = remember {
        object : NestedScrollConnection {
            private var nestedDraggingSheet = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val p = currentTrayProvider().coerceIn(0f, 1f)
                if (nestedDraggingSheet || (p > 0.001f && p < 0.999f)) {
                    nestedDraggingSheet = true
                    currentOnTrayDelta(available.y)
                    val after = currentTrayProvider().coerceIn(0f, 1f)
                    if (after >= 0.9995f && available.y < 0f) {
                        // Sheet reached 100% open while finger keeps pushing up -> hand smoothly into grid scroll!
                        nestedDraggingSheet = false
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val p = currentTrayProvider().coerceIn(0f, 1f)
                if (available.y > 0f && p > 0.001f) {
                    nestedDraggingSheet = true
                    currentOnTrayDelta(available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val p = currentTrayProvider().coerceIn(0f, 1f)
                val wasDraggingSheet = nestedDraggingSheet
                nestedDraggingSheet = false
                if (wasDraggingSheet || (p > 0.001f && p < 0.999f)) {
                    currentOnTrayEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .nestedScroll(stationaryTrayNestedScroll)
            .iosUnconsumedVerticalDrag(
                canEngage = { _, dy ->
                    val p = currentTrayProvider()
                    if (p <= 0.01f) {
                        // Docked: ANY unconsumed upward swipe on the dock or desktop pulls All-Apps open!
                        // (Swiping up directly on an open Card is consumed first by the Card's own flick-to-close).
                        dy < 0f
                    } else {
                        // Expanded or mid-glide: vertical drags anywhere (header, dock, tabs, gaps) move the sheet 1:1
                        true
                    }
                },
                onDragDelta = { _, dy -> currentOnTrayDelta(dy) },
                onDragEnd = { _, vy -> currentOnTrayEnd(vy) }
            )
    ) {
        // KEPT PERMANENTLY MOUNTED: eliminates cold-mount freeze when starting downward pull from 1.0 -> 0.99!
        PlayBookActiveCardsCarousel(
            openCards = openCards,
            listState = carouselListState,
            zoomingCardKey = zoomingCardKey,
            zoomProgress = zoomProgressProvider(),
            onOpenCard = onOpenCard,
            onCloseCard = onCloseCard,
            onCloseAllCards = onCloseAllCards,
            onRestoreWorkspace = onRestoreWorkspace,
            onOpenGoogleDiscover = onOpenGoogleDiscover,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = dockHeight)
                .graphicsLayer {
                    val t = trayProgressProvider().coerceIn(0f, 1f)
                    val cardsRecede = 1f - (0.05f * t)
                    scaleX = cardsRecede
                    scaleY = cardsRecede
                    // Avoid 0 < alpha < 1 (eliminates 3.7MP saveLayer offscreen FBO!);
                    // alpha = 0f when tray covers screen skips drawing cards completely while scrolling All-Apps!
                    alpha = if (t >= 0.995f) 0f else 1f
                }
        )

        // Absorbs stationary taps behind All-Apps while letting unconsumed vertical drags pass straight through
        if (isTrayBlockingCards) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var movedBeyondSlop = false
                            var dx = 0f
                            var dy = 0f
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    if (!movedBeyondSlop) ch.consume()
                                    break
                                }
                                val d = ch.positionChange()
                                dx += d.x
                                dy += d.y
                                if (abs(dx) > slop || abs(dy) > slop) {
                                    movedBeyondSlop = true
                                    break
                                }
                            }
                        }
                    }
            )
        }

        CompositionLocalProvider(
            LocalTrayCollapsedFlag provides isTrayCollapsed
        ) {
            PlayBookAppTray(
                selectedCategory = selectedCategory,
                searchQuery = searchQuery,
                openAppIds = openBuiltInIds,
                openDeviceKeys = openDeviceKeys,
                deviceApps = deviceApps,
                isDefaultLauncher = isDefaultLauncher,
                expandProgressProvider = trayProgressProvider,
                openFolderName = openFolderName,
                onToggleExpand = onToggleTrayExpand,
                onOpenFolder = onOpenFolder,
                onCloseFolder = onCloseFolder,
                onCategorySelected = onCategorySelected,
                onSearchQueryChange = onSearchQueryChange,
                onLaunchApp = onLaunchApp,
                onLaunchDeviceApp = onLaunchDeviceApp,
                onOpenSettings = onOpenSettings,
                onRefreshDeviceApps = onRefreshDeviceApps,
                onDefaultLauncherChanged = onDefaultLauncherChanged,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = trayProgressProvider().coerceIn(0f, 1f)
                        translationY = maxTrayTravelPx * (1f - t)
                    }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayBookStationaryAppGestureFrame(
    enabled: Boolean,
    isDraggingWindow: Boolean,
    onDragWindowDelta: (dx: Float, dy: Float) -> Unit,
    onDragWindowEnd: (velocityY: Float) -> Unit,
    onSettingsDragDelta: (Float) -> Unit,
    onSettingsDragEnd: (Float) -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val topSettingsZonePx = with(density) { 18.dp.toPx() }
    val currentDragging by rememberUpdatedState(isDraggingWindow)
    val currentOnDragDelta by rememberUpdatedState(onDragWindowDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragWindowEnd)

    val appNestedPullDown = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && currentDragging) {
                    currentOnDragDelta(available.x, available.y)
                    return available
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    currentOnDragDelta(available.x, available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (currentDragging) {
                    currentOnDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (enabled) {
                    Modifier
                        .nestedScroll(appNestedPullDown)
                        .iosUnconsumedVerticalDrag(
                            canEngage = { startY, dyFromStart ->
                                startY > topSettingsZonePx && (dyFromStart > 0f || currentDragging)
                            },
                            onDragDelta = { dx, dy -> currentOnDragDelta(dx, dy) },
                            onDragEnd = { _, vy -> currentOnDragEnd(vy) }
                        )
                } else {
                    Modifier
                }
            )
    ) {
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            content()
        }

        if (enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(18.dp)
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { pos ->
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(System.currentTimeMillis(), pos)
                            },
                            onVerticalDrag = { change, dy ->
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                onSettingsDragDelta(dy)
                            },
                            onDragEnd = {
                                onSettingsDragEnd(velocityTracker.calculateVelocity().y)
                            },
                            onDragCancel = {
                                onSettingsDragEnd(0f)
                            }
                        )
                    }
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(24.dp)
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { pos ->
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(System.currentTimeMillis(), pos)
                            },
                            onVerticalDrag = { change, dy ->
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                currentOnDragDelta(0f, dy)
                            },
                            onDragEnd = {
                                currentOnDragEnd(velocityTracker.calculateVelocity().y)
                            },
                            onDragCancel = {
                                currentOnDragEnd(0f)
                            }
                        )
                    }
            )
        }
    }
}
