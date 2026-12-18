package com.lfa.bbplaybook.launcher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookAppIcon
import com.lfa.bbplaybook.designsystem.PlayBookAppId
import com.lfa.bbplaybook.designsystem.PlayBookBevelButton
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDeviceApp
import com.lfa.bbplaybook.designsystem.PlayBookOpenCard
import kotlinx.coroutines.launch
import kotlin.math.abs

internal fun defaultPlayBookOpenCards(): List<PlayBookOpenCard> = listOf(
    createPlayBookOpenCard(PlayBookAppId.CALCULATOR),
    createPlayBookOpenCard(PlayBookAppId.NOTES),
    createPlayBookOpenCard(PlayBookAppId.CALENDAR),
    createPlayBookOpenCard(PlayBookAppId.MESSAGES)
)

internal fun createPlayBookOpenCard(appId: PlayBookAppId): PlayBookOpenCard = when (appId) {
    PlayBookAppId.CALCULATOR -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Calculadora",
        summaryDetail = "Ans^(2)"
    )
    PlayBookAppId.CALENDAR -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Calendario",
        summaryDetail = "3 eventos hoy"
    )
    PlayBookAppId.MESSAGES -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Mensajes",
        summaryDetail = "Bandeja Unificada"
    )
    PlayBookAppId.BROWSER -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Navegador",
        summaryDetail = "PlayBook Tablet Portal"
    )
    PlayBookAppId.CLOCK -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Reloj",
        summaryDetail = "Alarma 07:00"
    )
    PlayBookAppId.CONTACTS -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Contactos",
        summaryDetail = "Directorio"
    )
    PlayBookAppId.NOTES -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "GroovyNotes",
        summaryDetail = "DR. · Thu Dec. 17"
    )
    PlayBookAppId.MEDIA -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Multimedia",
        summaryDetail = "Fotos y Video"
    )
    PlayBookAppId.FILES -> PlayBookOpenCard(
        appId = appId,
        summaryTitle = "Archivos",
        summaryDetail = "Explorador"
    )
}

internal fun createPlayBookDeviceOpenCard(app: PlayBookDeviceApp): PlayBookOpenCard = PlayBookOpenCard(
    appId = null,
    deviceApp = app,
    summaryTitle = app.label,
    summaryDetail = when {
        app.isMedia -> "Multimedia · Ventana activa"
        app.isGame -> "Juego · Ventana activa"
        else -> "Aplicación · Ventana activa"
    }
)

@Composable
internal fun PlayBookActiveCardsCarousel(
    openCards: List<PlayBookOpenCard>,
    listState: LazyListState,
    zoomingCardKey: String? = null,
    zoomProgress: Float = 0f,
    onOpenCard: (PlayBookOpenCard) -> Unit,
    onCloseCard: (String) -> Unit,
    onCloseAllCards: () -> Unit = {},
    onRestoreWorkspace: () -> Unit,
    onOpenGoogleDiscover: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val availableHeight = maxHeight
        val isPortrait = maxHeight > maxWidth
        val compactStage = availableHeight < 220.dp
        val cardPreviewWidth: Dp
        val cardPreviewHeight: Dp
        if (isPortrait) {
            cardPreviewWidth = (maxWidth * 0.82f).coerceIn(240.dp, 540.dp)
            cardPreviewHeight = (cardPreviewWidth / 1.56f).coerceIn(170.dp, 350.dp)
        } else {
            val reservedVertical = if (compactStage) 28.dp else 48.dp
            cardPreviewHeight = (availableHeight - reservedVertical).coerceIn(130.dp, 340.dp)
            cardPreviewWidth = (cardPreviewHeight * 1.62f).coerceIn(210.dp, (maxWidth * 0.62f).coerceAtLeast(360.dp))
        }
        val horizontalEdgePadding = ((maxWidth - cardPreviewWidth) / 2f).coerceAtLeast(20.dp)
        val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

        // Compute centered card index smoothly from LazyListState
        val centeredIndex by remember(openCards.size) {
            derivedStateOf {
                val layoutInfo = listState.layoutInfo
                val visibleItems = layoutInfo.visibleItemsInfo
                if (visibleItems.isEmpty()) return@derivedStateOf 0
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { item ->
                    val itemCenter = item.offset + item.size / 2
                    abs(itemCenter - viewportCenter)
                }?.index ?: 0
            }
        }

        if (openCards.isEmpty()) {
            EmptyCarouselStage(
                onRestoreWorkspace = onRestoreWorkspace,
                modifier = Modifier.align(Alignment.Center)
            )
            GoogleDiscoverLeftPeekHandle(
                onClick = onOpenGoogleDiscover,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
            )
        } else {
            val isAtLeftmostCard = centeredIndex == 0
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LazyRow(
                        state = listState,
                        flingBehavior = snapFling,
                        contentPadding = PaddingValues(horizontal = horizontalEdgePadding),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        itemsIndexed(
                            items = openCards,
                            key = { _, card -> card.cardKey }
                        ) { index, card ->
                            val isCentered = index == centeredIndex
                            val handoffAlpha = if (card.cardKey == zoomingCardKey && zoomProgress > 0.01f) {
                                (1f - (zoomProgress / 0.14f)).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            PlayBookActiveCardItem(
                                card = card,
                                cardWidth = cardPreviewWidth,
                                cardHeight = cardPreviewHeight,
                                isCentered = isCentered,
                                compactStage = compactStage,
                                handoffAlpha = handoffAlpha,
                                onOpen = { onOpenCard(card) },
                                onClose = { onCloseCard(card.cardKey) }
                            )
                        }
                    }

                    // Clean minimal PlayBook page indicator dots + leftmost Google (-1) slot indicator
                    Row(
                        modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (isAtLeftmostCard) Color(0x384285F4)
                                    else Color.White.copy(alpha = 0.14f)
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = if (isAtLeftmostCard) Color(0xFF4285F4).copy(alpha = 0.85f)
                                    else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .clickable(onClick = onOpenGoogleDiscover)
                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GoogleGLogoCanvas(size = 9.dp)
                        }

                        openCards.forEachIndexed { idx, _ ->
                            val active = idx == centeredIndex
                            Box(
                                modifier = Modifier
                                    .size(if (active) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) Color(0xFFF2FBFF)
                                        else Color.White.copy(alpha = 0.36f)
                                    )
                                    .then(
                                        if (active) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = PlayBookColors.PlayBookCyan.copy(alpha = 0.85f),
                                                shape = CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }

                        if (openCards.size >= 2) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x881A2029))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                                    .clickable(onClick = onCloseAllCards)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✕ Cerrar (${openCards.size})",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFDCE4EE)
                                )
                            }
                        }
                    }
                }

                if (isAtLeftmostCard) {
                    GoogleDiscoverLeftPeekHandle(
                        onClick = onOpenGoogleDiscover,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleDiscoverLeftPeekHandle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, bottomStart = 4.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xCC182230), Color(0xD9101620))
                )
            )
            .border(1.dp, Color(0xFF4285F4).copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 12.dp)
    ) {
        GoogleGLogoCanvas(size = 16.dp)
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF4285F4).copy(alpha = 0.72f))
        )
    }
}

@Composable
private fun EmptyCarouselStage(
    onRestoreWorkspace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A222E).copy(alpha = 0.85f), Color(0xFF0E131B).copy(alpha = 0.92f))
                )
            )
            .border(1.dp, PlayBookColors.BevelHighlight.copy(alpha = 0.35f), shape)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF131B26))
                .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Layers,
                contentDescription = null,
                tint = PlayBookColors.PlayBookCyan,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "No Active Applications",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.TextBright
            )
            Text(
                text = "Tap any app in the tray below to launch in multitasking view",
                fontSize = 11.sp,
                color = PlayBookColors.TextSilver
            )
        }
        PlayBookBevelButton(
            text = "Restore Cards",
            onClick = onRestoreWorkspace,
            accent = true,
            modifier = Modifier
                .width(114.dp)
                .height(34.dp)
        )
    }
}

@Composable
private fun PlayBookActiveCardItem(
    card: PlayBookOpenCard,
    cardWidth: Dp,
    cardHeight: Dp,
    isCentered: Boolean,
    compactStage: Boolean,
    handoffAlpha: Float,
    onOpen: () -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissThresholdPx = with(density) { -70.dp.toPx() }
    val tossTargetPx = with(density) { -240.dp.toPx() }
    val dragOffsetY = remember(card.cardKey) { Animatable(0f) }

    val focusScale by animateFloatAsState(
        targetValue = if (isCentered) 1.045f else 0.945f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cardFocusScale"
    )

    val dismissProgress = ((-dragOffsetY.value) / abs(dismissThresholdPx)).coerceIn(0f, 1.3f)
    val cardAlpha = (1f - (dismissProgress * 0.45f)).coerceIn(0.18f, 1f)
    val swipeScale = (1f - (dismissProgress * 0.08f)).coerceIn(0.86f, 1f)
    val isReadyToDismiss = dragOffsetY.value < dismissThresholdPx

    val frameShape = RoundedCornerShape(4.dp)
    val borderColor = when {
        isReadyToDismiss -> PlayBookColors.AlertCrimson.copy(alpha = 0.9f)
        isCentered -> Color(0xFF8C94A0).copy(alpha = 0.80f)
        else -> PlayBookColors.BevelHighlight.copy(alpha = 0.48f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(cardWidth)
            .graphicsLayer {
                translationY = dragOffsetY.value
                scaleX = focusScale * swipeScale
                scaleY = focusScale * swipeScale
                alpha = cardAlpha * handoffAlpha
            }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    scope.launch {
                        val current = dragOffsetY.value
                        val next = if (delta > 0 && current >= 0f) {
                            (current + delta * 0.2f).coerceAtMost(24f)
                        } else {
                            (current + delta).coerceIn(tossTargetPx, 24f)
                        }
                        dragOffsetY.snapTo(next)
                    }
                },
                onDragStopped = { velocity ->
                    scope.launch {
                        if (dragOffsetY.value < dismissThresholdPx || velocity < -950f) {
                            dragOffsetY.animateTo(
                                targetValue = tossTargetPx,
                                animationSpec = tween(durationMillis = 175)
                            )
                            onClose()
                        } else {
                            dragOffsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                }
            )
    ) {
        // Real-Photo PlayBook Floating Active Card Frame (04_home_tarjeta_activa_calculadora.jpg):
        // Live miniature app preview on top + attached translucent charcoal title bar at bottom (icon | title | X)
        Column(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .shadow(
                    elevation = if (isCentered) 20.dp else 10.dp,
                    shape = frameShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(frameShape)
                .border(
                    width = if (isReadyToDismiss) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = frameShape
                )
                .clickable(onClick = onOpen)
        ) {
            // Top Live App Preview Viewport (~85% of card)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF14181F))
            ) {
                PlayBookMiniCardPreviewContent(card = card)

                if (isReadyToDismiss) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(PlayBookColors.AlertCrimson.copy(alpha = 0.88f))
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SOLTAR PARA CERRAR",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            // Attached Translucent Smoked-Glass Card Footer Bar (04_home_tarjeta_activa_calculadora.jpg)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.28f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactStage) 30.dp else 38.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x8C363D49),
                                Color(0xA41B1F27)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp)
            ) {
                val footerIconSize = if (compactStage) 20.dp else 26.dp
                if (card.appId != null) {
                    PlayBookAppIcon(
                        appId = card.appId!!,
                        size = footerIconSize,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                } else {
                    DeviceCardFooterIcon(
                        app = card.deviceApp,
                        size = footerIconSize,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }

                Text(
                    text = card.summaryTitle,
                    fontSize = if (compactStage) 12.sp else 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 36.dp)
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable {
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = tossTargetPx,
                                    animationSpec = tween(durationMillis = 165)
                                )
                                onClose()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar ${card.summaryTitle}",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (!compactStage) {
            PlayBookCardReflectionStrip(
                appId = card.appId ?: PlayBookAppId.BROWSER,
                isCentered = isCentered,
                modifier = Modifier
                    .width(cardWidth * 0.985f)
                    .height(14.dp)
            )
        }
    }
}

@Composable
private fun PlayBookCardReflectionStrip(
    appId: PlayBookAppId,
    isCentered: Boolean,
    modifier: Modifier = Modifier
) {
    val baseTint = when (appId) {
        PlayBookAppId.CALCULATOR -> Color(0xFFCED8E3)
        PlayBookAppId.CALENDAR, PlayBookAppId.MESSAGES, PlayBookAppId.CONTACTS, PlayBookAppId.FILES -> Color(0xFFF0F6FC)
        PlayBookAppId.NOTES -> Color(0xFFFFF6CC)
        PlayBookAppId.BROWSER -> Color(0xFF66C7FF)
        PlayBookAppId.CLOCK, PlayBookAppId.MEDIA -> Color(0xFF8FB6D9)
    }
    val topAlpha = if (isCentered) 0.28f else 0.18f

    Canvas(
        modifier = modifier.clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
    ) {
        val w = size.width
        val h = size.height

        // Main glossy mirror reflection fading gently downward over the wallpaper
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    baseTint.copy(alpha = topAlpha),
                    baseTint.copy(alpha = topAlpha * 0.42f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h
            )
        )

        // Subtle mirrored specular edge highlight right underneath the card bottom bezel
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (isCentered) 0.36f else 0.20f),
                    Color.White.copy(alpha = if (isCentered) 0.42f else 0.24f),
                    Color.Transparent
                )
            ),
            start = Offset(w * 0.04f, 0.8f),
            end = Offset(w * 0.96f, 0.8f),
            strokeWidth = 1.2f
        )

        // Soft mirrored glass diagonal catch
        val glossPath = Path().apply {
            moveTo(w * 0.08f, 0f)
            lineTo(w * 0.52f, 0f)
            lineTo(w * 0.36f, h * 0.78f)
            lineTo(w * 0.04f, h * 0.78f)
            close()
        }
        drawPath(
            path = glossPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isCentered) 0.14f else 0.08f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.78f
            )
        )
    }
}

@Composable
private fun DeviceCardFooterIcon(
    app: PlayBookDeviceApp?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF1A2029))
            .border(0.7.dp, Color.White.copy(alpha = 0.28f), shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = app?.icon
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
            )
        } else {
            Text(
                text = app?.label?.firstOrNull()?.uppercase() ?: "A",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.PlayBookCyan
            )
        }
    }
}

@Composable
internal fun PlayBookMiniCardPreviewContent(card: PlayBookOpenCard) {
    val builtIn = card.appId
    val device = card.deviceApp
    when {
        builtIn != null -> PlayBookMiniAppPreview(builtIn)
        device != null -> MiniDeviceAppPreview(device)
        else -> Box(modifier = Modifier.fillMaxSize().background(Color(0xFF14181F)))
    }
}

private fun extractBrandAccentColor(app: PlayBookDeviceApp): Color {
    val bmp = app.icon ?: return PlayBookColors.PlayBookCyan
    return runCatching {
        val androidBmp = bmp.asAndroidBitmap()
        val w = androidBmp.width
        val h = androidBmp.height
        if (w <= 0 || h <= 0) return PlayBookColors.PlayBookCyan
        var bestColor: Color? = null
        var bestScore = -1f
        val steps = 6
        for (ix in 1 until steps) {
            for (iy in 1 until steps) {
                val px = androidBmp.getPixel((w * ix) / steps, (h * iy) / steps)
                val a = (px ushr 24) and 0xFF
                if (a < 180) continue
                val r = ((px ushr 16) and 0xFF) / 255f
                val g = ((px ushr 8) and 0xFF) / 255f
                val b = (px and 0xFF) / 255f
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val sat = if (maxC > 0.01f) (maxC - minC) / maxC else 0f
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                if (lum in 0.14f..0.88f && sat > 0.22f) {
                    val score = sat * (1f - abs(lum - 0.52f))
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = Color(r, g, b, 1f)
                    }
                }
            }
        }
        bestColor ?: PlayBookColors.PlayBookCyan
    }.getOrDefault(PlayBookColors.PlayBookCyan)
}

@Composable
private fun MiniDeviceAppPreview(app: PlayBookDeviceApp) {
    val accent = remember(app.packageName) { extractBrandAccentColor(app) }
    val darkSurfaceTop = remember(accent) {
        Color(
            red = (0.09f + accent.red * 0.14f).coerceIn(0f, 1f),
            green = (0.11f + accent.green * 0.14f).coerceIn(0f, 1f),
            blue = (0.14f + accent.blue * 0.16f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(darkSurfaceTop, Color(0xFF141820), Color(0xFF0D1016))
                )
            )
    ) {
        val cardH = maxHeight
        val headerH = (cardH * 0.16f).coerceIn(24.dp, 46.dp)
        val centerIconSize = (cardH * 0.30f).coerceIn(48.dp, 108.dp)

        Column(modifier = Modifier.fillMaxSize()) {
            // Top PlayBook-styled Window Title Header with extracted app brand accent
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.65f), PlayBookColors.PlayBookCyan.copy(alpha = 0.55f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerH)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF272D37), Color(0xFF1A1E25)))
                    )
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    DeviceCardFooterIcon(app = app, size = (headerH * 0.62f).coerceIn(16.dp, 26.dp))
                    Text(
                        text = app.label,
                        fontSize = (cardH.value * 0.048f).coerceIn(11f, 16f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x3300A8E8))
                        .border(0.7.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF39E68B))
                    )
                    Text(
                        text = "Activa",
                        fontSize = (cardH.value * 0.034f).coerceIn(8.5f, 11.5f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFEAF7FF),
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Main Live Window Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Soft brand radial aura + subtle window wireframe lines
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.44f),
                            radius = size.minDimension * 0.72f
                        ),
                        radius = size.minDimension * 0.72f,
                        center = Offset(size.width * 0.5f, size.height * 0.44f)
                    )
                    // Subtle tablet dual-pane workspace chrome silhouette
                    val sideW = size.width * 0.24f
                    drawRect(
                        color = Color.White.copy(alpha = 0.04f),
                        topLeft = Offset.Zero,
                        size = Size(sideW, size.height)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(sideW, 0f),
                        end = Offset(sideW, size.height),
                        strokeWidth = 1f
                    )
                }

                // Crisp high-res app emblem & windowed resume cue
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val badgeShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .size(centerIconSize)
                            .shadow(elevation = 12.dp, shape = badgeShape)
                            .clip(badgeShape)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF28313E), Color(0xFF151A22)))
                            )
                            .border(1.2.dp, accent.copy(alpha = 0.55f), badgeShape)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = app.icon
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = app.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Text(
                                text = app.label.firstOrNull()?.uppercase() ?: "A",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }

                    Text(
                        text = app.label,
                        fontSize = (cardH.value * 0.056f).coerceIn(13f, 20f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tocar para traer al frente · Deslizar arriba para cerrar",
                        fontSize = (cardH.value * 0.034f).coerceIn(8.5f, 12f).sp,
                        color = Color.White.copy(alpha = 0.65f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayBookMiniAppPreview(appId: PlayBookAppId) {
    when (appId) {
        PlayBookAppId.CALCULATOR -> MiniCalculatorPreview()
        PlayBookAppId.CALENDAR -> MiniCalendarPreview()
        PlayBookAppId.MESSAGES -> MiniMessagesPreview()
        PlayBookAppId.BROWSER -> MiniBrowserPreview()
        PlayBookAppId.CLOCK -> MiniClockPreview()
        PlayBookAppId.CONTACTS -> MiniContactsPreview()
        PlayBookAppId.NOTES -> MiniNotesPreview()
        PlayBookAppId.MEDIA -> MiniMediaPreview()
        PlayBookAppId.FILES -> MiniFilesPreview()
    }
}

@Composable
private fun MiniCalculatorPreview() {
    // 1:1 Miniature of the real PlayBook 2-Panel Calculator from 04_home_tarjeta_activa_calculadora.jpg
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cardH = maxHeight
        val panelW = maxWidth * 0.36f
        val tapePadH = (panelW * 0.065f).coerceIn(5.dp, 12.dp)
        val teethH = (cardH * 0.032f).coerceIn(5.dp, 9.dp)
        val lcdH = (cardH * 0.185f).coerceIn(28.dp, 54.dp)
        val bodyPad = (cardH * 0.024f).coerceIn(4.dp, 8.dp)

        Row(modifier = Modifier.fillMaxSize()) {
            // Left 36%: Petrol-teal metallic background + warm yellow-cream serrated paper tape
            Box(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                PlayBookColors.CalcPetrolTop,
                                PlayBookColors.CalcPetrolMid,
                                PlayBookColors.CalcPetrolBottom
                            )
                        )
                    )
            ) {
                // Tape anchored cleanly to the very top edge
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = tapePadH)
                ) {
                    // White/cool-silver paper roll top header ("Cálculos anteriores")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(PlayBookColors.CalcPaperRollHeader, Color(0xFFDDE5EC))
                                )
                            )
                            .padding(horizontal = 5.dp, vertical = (cardH * 0.014f).coerceIn(2.dp, 5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cálculos anteriores",
                            fontSize = (cardH.value * 0.034f).coerceIn(7f, 10.5f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF282D34),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Tear-bar shadow crease separating white header from warm yellow paper body
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.5.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF9EA5A2), PlayBookColors.CalcPaperYellowShadow)
                                )
                            )
                    )

                    // Warm yellow-cream paper tape body (#F6E8B8 -> #F1E1AA -> #EAD79C)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        PlayBookColors.CalcPaperYellowTop,
                                        PlayBookColors.CalcPaperYellowMid,
                                        PlayBookColors.CalcPaperYellowBottom
                                    )
                                )
                            )
                            .padding(
                                horizontal = (panelW * 0.055f).coerceIn(5.dp, 9.dp),
                                vertical = (cardH * 0.022f).coerceIn(4.dp, 8.dp)
                            )
                    ) {
                        Spacer(modifier = Modifier.height((cardH * 0.012f).coerceIn(2.dp, 5.dp)))
                        Text(
                            text = "65×2 =",
                            fontSize = (cardH.value * 0.036f).coerceIn(7.5f, 11f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2A2C2E),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "130",
                            fontSize = (cardH.value * 0.058f).coerceIn(11f, 16.5f).sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF141619),
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height((cardH * 0.026f).coerceIn(5.dp, 10.dp)))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Canvas(modifier = Modifier.size((cardH * 0.034f).coerceIn(6.dp, 9.dp))) {
                                val w = size.width
                                val h = size.height
                                val ink = Color(0xFF3E4246)
                                drawLine(ink, Offset(w * 0.12f, h * 0.22f), Offset(w * 0.88f, h * 0.22f), strokeWidth = 1.2f)
                                drawLine(ink, Offset(w * 0.36f, h * 0.10f), Offset(w * 0.64f, h * 0.10f), strokeWidth = 1.2f)
                                drawRect(
                                    color = ink,
                                    topLeft = Offset(w * 0.22f, h * 0.25f),
                                    size = Size(w * 0.56f, h * 0.68f),
                                    style = Stroke(width = 1.1f)
                                )
                            }
                            Text(
                                text = "Borrar todo",
                                fontSize = (cardH.value * 0.030f).coerceIn(6.5f, 9f).sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF3A3D42),
                                maxLines = 1
                            )
                        }
                    }

                    // 15 bold sawtooth bottom teeth with petrol cast shadow underneath
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(teethH)
                    ) {
                        val teeth = 15
                        val step = size.width / teeth
                        val shadowOffsetY = size.height * 0.24f
                        val toothH = size.height - shadowOffsetY

                        val shadowPath = Path().apply {
                            moveTo(0f, shadowOffsetY)
                            lineTo(size.width, shadowOffsetY)
                            for (i in teeth - 1 downTo 0) {
                                lineTo(i * step + step * 0.5f, size.height)
                                lineTo(i * step, shadowOffsetY)
                            }
                            close()
                        }
                        drawPath(shadowPath, Color(0x5C001D2E))

                        val paperPath = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            for (i in teeth - 1 downTo 0) {
                                lineTo(i * step + step * 0.5f, toothH)
                                lineTo(i * step, 0f)
                            }
                            close()
                        }
                        drawPath(paperPath, PlayBookColors.CalcPaperYellowBottom)
                    }
                }

                // Debossed 7-pip emblem + "PlayBook" text in lower teal zone
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = (cardH * 0.27f).coerceIn(28.dp, 74.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Canvas(modifier = Modifier.size((cardH * 0.050f).coerceIn(10.dp, 15.dp))) {
                        val pipW = size.width * 0.24f
                        val pipH = size.height * 0.18f
                        val coords = listOf(
                            0.08f to 0.14f, 0.36f to 0.14f,
                            0.04f to 0.42f, 0.32f to 0.42f, 0.62f to 0.32f,
                            0.28f to 0.70f, 0.58f to 0.60f
                        )
                        coords.forEach { (rx, ry) ->
                            drawOval(
                                color = Color(0xFF003B59),
                                topLeft = Offset(size.width * rx, size.height * ry),
                                size = Size(pipW, pipH)
                            )
                        }
                    }
                    Text(
                        text = "PlayBook",
                        style = TextStyle(
                            fontSize = (cardH.value * 0.044f).coerceIn(9f, 13.5f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF003B59),
                            shadow = Shadow(
                                color = Color(0x4558CCF5),
                                offset = Offset(0f, 0.8f),
                                blurRadius = 0.5f
                            )
                        ),
                        maxLines = 1
                    )
                }

                // Right dark vertical divider seam separating petrol panel from graphite keypad housing
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(1.5.dp)
                        .background(Color(0xAA07131C))
                )
            }

            // Right 64%: Dark graphite housing + dark espresso-brown recessed LCD ("Ans^(2)") + bold 6x5 keys
            Column(
                modifier = Modifier
                    .weight(0.64f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(PlayBookColors.CalcGraphiteTop, PlayBookColors.CalcGraphiteBottom)
                        )
                    )
                    .padding(bodyPad),
                verticalArrangement = Arrangement.spacedBy(bodyPad)
            ) {
                // Dark espresso-brown recessed mini LCD showing large crisp white "Ans^(2)"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(lcdH)
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(Color(0xFF1A1D22))
                        .padding(1.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF423834),
                                0.48f to Color(0xFF352C28),
                                0.52f to Color(0xFF2B2320),
                                1.0f to Color(0xFF241D1B)
                            )
                        )
                        .border(0.75.dp, Color(0x66848A94), RoundedCornerShape(3.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "Ans^(2)",
                        fontSize = (cardH.value * 0.088f).coerceIn(15f, 22f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                // Exact 6x5 3D beveled miniature PlayBook keypad with LARGE BOLD numerals & operators
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val gap = (maxHeight * 0.024f).coerceIn(2.5.dp, 4.dp)
                    val keyH = ((maxHeight - gap * 4) / 5f).value.coerceAtLeast(18f)

                    val digitSp = (keyH * 0.52f).coerceIn(13f, 20f).sp
                    val memSp = (keyH * 0.34f).coerceIn(9.5f, 13.5f).sp
                    val opSp = (keyH * 0.42f).coerceIn(11f, 16.5f).sp
                    val clearSp = (keyH * 0.43f).coerceIn(11.5f, 16.5f).sp
                    val equalsSp = (keyH * 0.54f).coerceIn(15f, 22f).sp

                    val cyanBg = Brush.verticalGradient(listOf(Color(0xFF10BEFF), Color(0xFF009CE2), Color(0xFF007FC2)))
                    val silverBackBg = Brush.verticalGradient(listOf(Color(0xFFDCE3EB), Color(0xFFB3BECB), Color(0xFF9AA6B5)))
                    val orangeBg = Brush.verticalGradient(listOf(Color(0xFFFF6633), Color(0xFFE7491C), Color(0xFFC83410)))
                    val whiteNumBg = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEEF4F9), Color(0xFFDCE6F0)))
                    val opSlateBg = Brush.verticalGradient(listOf(Color(0xFFD3DCE5), Color(0xFFB2BDCB), Color(0xFF93A1B2)))
                    val equalsCyanBg = Brush.verticalGradient(listOf(Color(0xFF14BEFF), Color(0xFF0095DF), Color(0xFF0071B8)))

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        // Row 1: M+, M-, MR, MC (cyan), ← (silver sculpted arrow), C (orange-red)
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            listOf("M+", "M-", "MR", "MC", "←", "C").forEachIndexed { idx, lbl ->
                                val bg = when (idx) {
                                    in 0..3 -> cyanBg
                                    4 -> silverBackBg
                                    else -> orangeBg
                                }
                                val fontSp = when (idx) {
                                    in 0..3 -> memSp
                                    4 -> opSp
                                    else -> clearSp
                                }
                                MiniCalcKeyCell(
                                    label = lbl,
                                    bg = bg,
                                    textColor = Color.White,
                                    fontSize = fontSp,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }

                        // Row 2: 7, 8, 9 (white), (-), (, ) (slate)
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            listOf("7", "8", "9", "(-)", "(", ")").forEachIndexed { idx, lbl ->
                                val isNum = idx < 3
                                MiniCalcKeyCell(
                                    label = lbl,
                                    bg = if (isNum) whiteNumBg else opSlateBg,
                                    textColor = if (isNum) Color(0xFF121820) else Color.White,
                                    fontSize = if (isNum) digitSp else opSp,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }

                        // Rows 3-5 left 5 cols + right tall cyan "="
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(3f),
                            horizontalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            Column(
                                modifier = Modifier.weight(5f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(gap)
                            ) {
                                listOf(
                                    listOf("4", "5", "6", "x²", "√"),
                                    listOf("1", "2", "3", "×", "÷")
                                ).forEach { rowKeys ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(gap)
                                    ) {
                                        rowKeys.forEachIndexed { idx, lbl ->
                                            val isNum = idx < 3
                                            MiniCalcKeyCell(
                                                label = lbl,
                                                bg = if (isNum) whiteNumBg else opSlateBg,
                                                textColor = if (isNum) Color(0xFF121820) else Color.White,
                                                fontSize = if (isNum) digitSp else opSp,
                                                modifier = Modifier.weight(1f).fillMaxHeight()
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(gap)
                                ) {
                                    MiniCalcKeyCell("0", whiteNumBg, Color(0xFF121820), digitSp, Modifier.weight(2f).fillMaxHeight())
                                    MiniCalcKeyCell(".", whiteNumBg, Color(0xFF121820), digitSp, Modifier.weight(1f).fillMaxHeight())
                                    MiniCalcKeyCell("+", opSlateBg, Color.White, opSp, Modifier.weight(1f).fillMaxHeight())
                                    MiniCalcKeyCell("−", opSlateBg, Color.White, opSp, Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                            MiniCalcKeyCell(
                                label = "=",
                                bg = equalsCyanBg,
                                textColor = Color.White,
                                fontSize = equalsSp,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCalcKeyCell(
    label: String,
    bg: Brush,
    textColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier
) {
    val outerShape = RoundedCornerShape(3.5.dp)
    val innerShape = RoundedCornerShape(2.8.dp)

    Box(
        modifier = modifier
            .clip(outerShape)
            .background(PlayBookColors.CalcChannelDark)
            .padding(0.9.dp)
            .clip(innerShape)
            .background(bg)
            .border(
                width = 0.7.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.58f), Color.Black.copy(alpha = 0.22f))
                ),
                shape = innerShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (label == "←") {
            // Sculpted thick white left arrow matching 04_home_tarjeta_activa_calculadora.jpg
            Canvas(modifier = Modifier.fillMaxSize(0.56f)) {
                val w = size.width
                val h = size.height
                val cy = h * 0.5f
                val path = Path().apply {
                    moveTo(w * 0.10f, cy)
                    lineTo(w * 0.48f, h * 0.14f)
                    lineTo(w * 0.48f, h * 0.36f)
                    lineTo(w * 0.90f, h * 0.36f)
                    lineTo(w * 0.90f, h * 0.64f)
                    lineTo(w * 0.48f, h * 0.64f)
                    lineTo(w * 0.48f, h * 0.86f)
                    close()
                }
                drawPath(path, Color.White)
            }
        } else {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun MiniCalendarPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        // Authentic Light Brushed-Chrome Calendar Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                    )
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("OCTOBER · SCHEDULE", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary)
            Text("TODAY", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookRed)
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(PlayBookColors.LightBorder))
        Row(modifier = Modifier.weight(1f)) {
            // Left Crisp White/Silver Mini Month Grid
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .background(PlayBookColors.PaperOffWhite)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                        Text(it, fontSize = 6.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkSecondary)
                    }
                }
                for (week in 0..3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (day in 1..7) {
                            val num = week * 7 + day
                            val isToday = num == 16
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (isToday) PlayBookColors.PlayBookRoyalBlue else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$num",
                                    fontSize = 6.sp,
                                    color = if (isToday) Color.White else PlayBookColors.InkPrimary,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(PlayBookColors.LightBorder))
            // Right White Agenda Timeline with Blue, Green, and Orange Event Blocks
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .background(PlayBookColors.PaperWhite)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MiniAgendaBlock("09:30", "QNX Design Sync", PlayBookColors.PlayBookRoyalBlue, Color(0xFFEAF4FC))
                MiniAgendaBlock("13:00", "Enterprise Briefing", Color(0xFF239B56), Color(0xFFEAF8EF))
                MiniAgendaBlock("16:15", "Tablet OS Build", PlayBookColors.PlayBookOrange, Color(0xFFFFF4E6))
            }
        }
    }
}

@Composable
private fun MiniAgendaBlock(time: String, title: String, accent: Color, tintBg: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(tintBg)
            .border(0.5.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.width(2.5.dp).height(16.dp).background(accent))
        Column {
            Text(time, fontSize = 6.sp, color = accent, fontWeight = FontWeight.Bold)
            Text(title, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniMessagesPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                    )
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("UNIFIED INBOX", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.PlayBookRoyalBlue)
            Text("3 UNREAD", fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkSecondary)
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(PlayBookColors.LightBorder))
        Row(modifier = Modifier.weight(1f)) {
            // Left Light Silver Inbox List
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight()
                    .background(PlayBookColors.SidebarSilver)
                    .padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MiniInboxRow("Marcus Vance", "BES Policy Update", unread = true, selected = true)
                MiniInboxRow("Elena Ross", "PlayBook Q4 Deck", unread = true, selected = false)
                MiniInboxRow("BB Bridge", "Paired · Secure", unread = true, selected = false)
                MiniInboxRow("Dev Ops", "Build #418 Green", unread = false, selected = false)
            }
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(PlayBookColors.LightBorder))
            // Right Crisp White Reading Pane
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
                    .background(PlayBookColors.PaperWhite)
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("BES Policy Update", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary)
                Text("From: Marcus Vance · 10:24 AM", fontSize = 6.sp, color = PlayBookColors.PlayBookRoyalBlue)
                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(PlayBookColors.LightBorder))
                Box(modifier = Modifier.fillMaxWidth(0.95f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFD5DCE4)))
                Box(modifier = Modifier.fillMaxWidth(0.88f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE3E8EE)))
                Box(modifier = Modifier.fillMaxWidth(0.74f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFE3E8EE)))
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.fillMaxWidth(0.5f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(PlayBookColors.PlayBookRoyalBlue))
            }
        }
    }
}

@Composable
private fun MiniInboxRow(sender: String, subject: String, unread: Boolean, selected: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) Color(0xFFD6E9FA) else PlayBookColors.PaperWhite)
            .border(
                width = 0.5.dp,
                color = if (selected) PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.55f) else PlayBookColors.LightBorder,
                shape = RoundedCornerShape(3.dp)
            )
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (unread) PlayBookColors.PlayBookRoyalBlue else Color.Transparent)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(sender, fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary, maxLines = 1)
            Text(subject, fontSize = 5.5.sp, color = PlayBookColors.InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MiniBrowserPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B3F72))
    ) {
        // Bright Metallic-Silver PlayBook Browser Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(17.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFDCE3EC), Color(0xFFC2CCD8))
                    )
                )
                .padding(start = 6.dp, end = 6.dp, top = 2.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Active Crisp White/Silver Tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFF0F4F8))
                        )
                    )
                    .border(0.6.dp, PlayBookColors.LightBorder, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "PlayBook Portal",
                    fontSize = 6.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.InkPrimary
                )
            }
            // Inactive Metallic Silver Tab
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFE2E8F0), Color(0xFFCBD4DF))
                        )
                    )
                    .border(0.5.dp, Color(0xFFAEB9C7), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "QNX Docs",
                    fontSize = 6.sp,
                    color = PlayBookColors.InkSecondary
                )
            }
            // Tiny New-Tab '+' Pill
            Box(
                modifier = Modifier
                    .padding(bottom = 1.dp)
                    .size(11.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFE7ECF2))
                    .border(0.5.dp, Color(0xFFA8B4C2), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("+", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkSecondary)
            }
        }

        // Bright Brushed-Silver Address Bar Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                    )
                )
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("◀", fontSize = 5.5.sp, color = PlayBookColors.InkSecondary)
            Text("▶", fontSize = 5.5.sp, color = PlayBookColors.InkMuted)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(PlayBookColors.PaperWhite)
                    .border(0.6.dp, Color(0xFFAAB5C4), RoundedCornerShape(3.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "https://blackberry.com/playbook",
                    fontSize = 6.sp,
                    fontWeight = FontWeight.Medium,
                    color = PlayBookColors.PlayBookRoyalBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(Color(0xFFA5B1C0)))

        // PlayBook Luminous Blue Portal Wallpaper Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF072347),
                            Color(0xFF0E4D88),
                            Color(0xFF177BC4),
                            Color(0xFF0A396B)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                // Luminous PlayBook cyan wave ribbon across portal backdrop
                val wave = Path().apply {
                    moveTo(0f, h * 0.62f)
                    cubicTo(w * 0.28f, h * 0.25f, w * 0.62f, h * 0.72f, w, h * 0.22f)
                    lineTo(w, h * 0.46f)
                    cubicTo(w * 0.60f, h * 0.90f, w * 0.26f, h * 0.46f, 0f, h * 0.80f)
                    close()
                }
                drawPath(
                    path = wave,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x3038C8FF),
                            Color(0x557AE4FF),
                            Color(0x38FFFFFF)
                        )
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Crisp frosted white/blue Portal Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xD8FFFFFF), Color(0xC2E4F4FF))
                            )
                        )
                        .border(0.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column {
                        Text(
                            text = "PLAYBOOK PORTAL",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0B3D70)
                        )
                        Text(
                            text = "BlackBerry Tablet OS · HTML5 WebKit",
                            fontSize = 5.5.sp,
                            color = PlayBookColors.PlayBookRoyalBlue
                        )
                    }
                }

                // Bright Translucent Glass Speed-Dial Portal Tiles
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val tiles = listOf(
                        Triple("News", Color(0xFF1E7CC8), Color(0xE8F6FBFF)),
                        Triple("Docs", Color(0xFF1F9A58), Color(0xE8F4FBF7)),
                        Triple("Media", Color(0xFFEB831C), Color(0xE8FFF9F2))
                    )
                    tiles.forEach { (label, accent, cardBg) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(cardBg)
                                .border(0.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = label,
                                    fontSize = 5.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PlayBookColors.InkPrimary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(accent.copy(alpha = 0.35f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(Color(0xFFC5D2E0))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniClockPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF142434), Color(0xFF090C10)))),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Canvas(modifier = Modifier.size(56.dp)) {
                val r = size.minDimension / 2f
                drawCircle(color = Color(0xFF17212C), radius = r)
                drawCircle(color = PlayBookColors.PlayBookCyan.copy(alpha = 0.6f), radius = r, style = Stroke(2.dp.toPx()))
                drawLine(Color.White, center, Offset(center.x, center.y - r * 0.55f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(PlayBookColors.PlayBookCyan, center, Offset(center.x + r * 0.6f, center.y + r * 0.15f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
            Column {
                Text("10:08", fontSize = 20.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, color = PlayBookColors.TextBright)
                Text("BEDSIDE MODE", fontSize = 6.sp, color = PlayBookColors.PlayBookCyan, fontWeight = FontWeight.Bold)
                Text("Alarm 07:00 AM", fontSize = 6.5.sp, color = PlayBookColors.TextSilver)
            }
        }
    }
}

@Composable
private fun MiniContactsPreview() {
    Row(modifier = Modifier.fillMaxSize().background(PlayBookColors.PaperWhite)) {
        Column(
            modifier = Modifier.weight(0.42f).fillMaxHeight().background(PlayBookColors.SidebarSilver).padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("CONTACTS", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1F8A4C))
            listOf("A. Chen", "D. Mercer", "E. Ross", "M. Vance").forEachIndexed { i, name ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i == 0) Color(0xFFD6F2E0) else PlayBookColors.PaperWhite)
                        .border(0.5.dp, PlayBookColors.LightBorder, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Text(name, fontSize = 6.5.sp, fontWeight = FontWeight.Medium, color = PlayBookColors.InkPrimary)
                }
            }
        }
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(PlayBookColors.LightBorder))
        Column(
            modifier = Modifier.weight(0.58f).fillMaxHeight().background(PlayBookColors.PaperWhite).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF239B56)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("AC", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column {
                    Text("Alex Chen", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = PlayBookColors.InkPrimary)
                    Text("VP Hardware Systems", fontSize = 6.sp, color = PlayBookColors.InkSecondary)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PlayBookColors.LightBorder))
            Text("BBM PIN: 28F9C410", fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.PlayBookRoyalBlue)
            Text("alex.chen@rim-qnx.local", fontSize = 6.sp, color = PlayBookColors.InkSecondary)
        }
    }
}

@Composable
private fun MiniNotesPreview() {
    // Miniature GroovyNotes Spiral Notebook matching 03_groovynotes_cuaderno.jpg
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0E12))
            .padding(3.dp)
    ) {
        Column(
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight()
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                PlayBookColors.GroovyTabOrange,
                PlayBookColors.GroovyTabLavender,
                PlayBookColors.GroovyTabPink,
                PlayBookColors.GroovyTabPurple,
                PlayBookColors.GroovyTabGreen
            ).forEach { col ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp))
                        .background(col)
                )
            }
        }

        Row(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Left cream page with ochre month headers
            Column(
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
                    .background(PlayBookColors.GroovyCreamPage)
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.GroovyMonthOchre)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text("DECEMBER 2026", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text("17  DR.", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D1610))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.GroovyMonthOchre)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text("JUNE 2013", fontSize = 5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text("28  Untitled", fontSize = 6.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1D1610))
            }

            // Center black spine with mini silver rings
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0A0C0F)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    repeat(6) {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(2.5.dp)
                                .background(Color(0xFFD5DCE4))
                        )
                    }
                }
            }

            // Right white ruled page
            Box(
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight()
                    .background(Color.White)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    var y = 20.dp.toPx()
                    while (y < size.height) {
                        drawLine(PlayBookColors.GroovyRuledLine, Offset(0f, y), Offset(size.width, y), 0.7.dp.toPx())
                        y += 12.dp.toPx()
                    }
                }
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("DR.", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF14181E))
                    Text("Category:   Tags:", fontSize = 5.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3A414A))
                    Text("2675 Crestone 1 C", fontSize = 6.5.sp, color = Color(0xFF181C22))
                }
            }
        }
    }
}

@Composable
private fun MiniMediaPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101218))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val colors = listOf(Color(0xFF7D3C98), Color(0xFF1F618D), Color(0xFFB9770E))
            colors.forEach { c ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(c, Color(0xFF12151C))))
                        .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF1A1F28))
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("▶  Stereo Playback · 1080p", fontSize = 6.5.sp, color = PlayBookColors.TextBright)
            Box(modifier = Modifier.width(42.dp).height(3.dp).background(PlayBookColors.PlayBookCyan))
        }
    }
}

@Composable
private fun MiniFilesPreview() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                    )
                )
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("/accounts/1000/shared", fontSize = 6.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = PlayBookColors.PlayBookRoyalBlue)
            Text("42.8 GB", fontSize = 6.sp, color = PlayBookColors.InkSecondary)
        }
        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(PlayBookColors.LightBorder))
        Row(modifier = Modifier.weight(1f).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .background(PlayBookColors.SidebarSilver, RoundedCornerShape(4.dp))
                    .border(0.5.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                    .padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("▸ documents", "▸ downloads", "▸ photos", "▸ music").forEach {
                    Text(it, fontSize = 6.sp, color = PlayBookColors.InkPrimary)
                }
            }
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .background(PlayBookColors.PaperOffWhite, RoundedCornerShape(4.dp))
                    .border(0.5.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                    .padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("PlayBook_Spec.pdf", fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary)
                Text("QNX_Overview.pptx", fontSize = 6.sp, fontWeight = FontWeight.SemiBold, color = PlayBookColors.InkPrimary)
                Text("Archive_2026.zip", fontSize = 6.sp, color = PlayBookColors.InkSecondary)
            }
        }
    }
}
