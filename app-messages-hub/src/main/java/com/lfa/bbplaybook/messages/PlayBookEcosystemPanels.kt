package com.lfa.bbplaybook.messages

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookDeviceApp
import com.lfa.bbplaybook.designsystem.PlayBookDivider
import com.lfa.bbplaybook.designsystem.PlayBookLightSplitPane
import com.lfa.bbplaybook.designsystem.PlayBookLightTextField
import com.lfa.bbplaybook.designsystem.PlayBookSilverHeader
import com.lfa.bbplaybook.designsystem.PlayBookTypography
import kotlinx.coroutines.delay

private val EcosystemGoogleBlue = Color(0xFF4285F4)
private val EcosystemGoogleBlueDeep = Color(0xFF1A73E8)
private val EcosystemGoogleRed = Color(0xFFEA4335)
private val EcosystemGoogleYellow = Color(0xFFFBBC05)
private val EcosystemGoogleGreen = Color(0xFF34A853)
private val EcosystemTabletBlue = Color(0xFF2B6CF6)
private val EcosystemTabletBlueDeep = Color(0xFF1547B8)

internal enum class PlayBookHubEcosystem(
    val tabLabel: String,
    val accentColor: Color
) {
    BLACKBERRY("BlackBerry", PlayBookColors.PlayBookCyan),
    GOOGLE("Google", EcosystemGoogleBlue),
    TABLET("Tablet", EcosystemTabletBlue)
}

private data class DiscoverTopic(
    val label: String,
    val query: String,
    val accent: Color,
    val icon: ImageVector
)

private val DiscoverTopics = listOf(
    DiscoverTopic("Noticias", "Noticias hoy", EcosystemGoogleRed, Icons.Filled.Newspaper),
    DiscoverTopic("Clima", "Clima hoy", EcosystemGoogleBlue, Icons.Filled.WbSunny),
    DiscoverTopic("Finanzas", "Finanzas mercados hoy", EcosystemGoogleGreen, Icons.Filled.AccountBalance),
    DiscoverTopic("Deportes", "Deportes resultados hoy", EcosystemGoogleYellow, Icons.Filled.SportsSoccer)
)

/**
 * 40.dp dark metallic PlayBook top ecosystem switcher strip:
 * [ BlackBerry (badge) | Google | Tablet ] + right-side [ ★ Predeterminado / ✓ Predeterminado ]
 */
@Composable
internal fun PlayBookEcosystemTopBar(
    selected: PlayBookHubEcosystem,
    unreadCount: Int,
    isDefaultHome: Boolean,
    onSelect: (PlayBookHubEcosystem) -> Unit,
    onRequestDefaultHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PlayBookColors.StatusBarTop,
                        Color(0xFF161A22),
                        PlayBookColors.StatusBarBottom
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left/Main 3-Tab Switcher
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayBookHubEcosystem.entries.forEachIndexed { index, ecosystem ->
                    val isSelected = ecosystem == selected
                    val tabBg = if (isSelected) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF28303D),
                                Color(0xFF181D27),
                                Color(0xFF11151C)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A1E26),
                                Color(0xFF101319)
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(tabBg)
                            .clickable { onSelect(ecosystem) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top luminous hairline when active
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(
                                    if (isSelected) ecosystem.accentColor else Color.Transparent
                                )
                        )

                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            when (ecosystem) {
                                PlayBookHubEcosystem.BLACKBERRY -> PlayBookBlackBerry7PipEmblem(
                                    size = 16.dp,
                                    pipColor = if (isSelected) Color.White else Color(0xFFA2ABB8)
                                )
                                PlayBookHubEcosystem.GOOGLE -> PlayBookGoogleGEmblem(
                                    size = 16.dp
                                )
                                PlayBookHubEcosystem.TABLET -> PlayBookTabletSystemEmblem(
                                    size = 17.dp,
                                    active = isSelected
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = ecosystem.tabLabel,
                                color = if (isSelected) Color.White else PlayBookColors.TextSilver,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                letterSpacing = 0.25.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (ecosystem == PlayBookHubEcosystem.BLACKBERRY && unreadCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF39C4F8),
                                                    PlayBookColors.PlayBookCyan,
                                                    PlayBookColors.PlayBookBlueDeep
                                                )
                                            )
                                        )
                                        .border(
                                            0.8.dp,
                                            Color(0xFF8BE2FF).copy(alpha = 0.7f),
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Bottom active cyan/blue bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .background(
                                    if (isSelected) ecosystem.accentColor else Color.Transparent
                                )
                        )
                    }

                    if (index < PlayBookHubEcosystem.entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(PlayBookColors.BevelBorder)
                        )
                    }
                }
            }

            // Metallic vertical divider before Predeterminado action
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(PlayBookColors.BevelHighlight.copy(alpha = 0.5f))
            )

            // Right-side compact ★ Predeterminado / ✓ Predeterminado bevel button
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(Color(0xFF101319))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                val pillShape = RoundedCornerShape(5.dp)
                val pillBg = if (isDefaultHome) {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF288E56), Color(0xFF1B6B3E))
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF3A4454), Color(0xFF232934))
                    )
                }
                val pillBorder = if (isDefaultHome) {
                    Color(0xFF5CE094).copy(alpha = 0.75f)
                } else {
                    PlayBookColors.AmberOrangeTop.copy(alpha = 0.85f)
                }

                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clip(pillShape)
                        .background(pillBg)
                        .border(1.dp, pillBorder, pillShape)
                        .clickable(onClick = onRequestDefaultHome)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isDefaultHome) "✓" else "★",
                        color = if (isDefaultHome) Color(0xFFD5FFE7) else PlayBookColors.AmberOrangeTop,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Predeterminado",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        maxLines = 1
                    )
                }
            }
        }

        PlayBookDivider(color = PlayBookColors.BevelHighlight.copy(alpha = 0.45f))
    }
}

/**
 * Clean-room mini 7-pip BlackBerry silhouette emblem drawn on Canvas.
 */
@Composable
internal fun PlayBookBlackBerry7PipEmblem(
    size: Dp = 16.dp,
    pipColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pipW = w * 0.27f
        val pipH = h * 0.19f
        val radius = CornerRadius(pipH * 0.48f, pipH * 0.48f)

        val centers = listOf(
            // Left column (2 pips)
            Offset(w * 0.19f, h * 0.24f),
            Offset(w * 0.17f, h * 0.52f),
            // Center column (3 pips)
            Offset(w * 0.51f, h * 0.20f),
            Offset(w * 0.49f, h * 0.48f),
            Offset(w * 0.47f, h * 0.76f),
            // Right column (2 pips)
            Offset(w * 0.82f, h * 0.36f),
            Offset(w * 0.80f, h * 0.64f)
        )

        centers.forEach { center ->
            rotate(degrees = -12f, pivot = center) {
                drawRoundRect(
                    color = pipColor,
                    topLeft = Offset(center.x - pipW / 2f, center.y - pipH / 2f),
                    size = Size(pipW, pipH),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Clean-room 4-color Google "G" emblem drawn on Canvas.
 */
@Composable
internal fun PlayBookGoogleGEmblem(
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeW = this.size.minDimension * 0.21f
        val inset = strokeW * 0.65f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)
        val style = Stroke(width = strokeW, cap = StrokeCap.Butt)

        // Red top-left to top-right
        drawArc(
            color = EcosystemGoogleRed,
            startAngle = -148f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Yellow left
        drawArc(
            color = EcosystemGoogleYellow,
            startAngle = 148f,
            sweepAngle = 64f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Green bottom
        drawArc(
            color = EcosystemGoogleGreen,
            startAngle = 48f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Blue bottom-right up to center bar
        drawArc(
            color = EcosystemGoogleBlue,
            startAngle = -6f,
            sweepAngle = 58f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Horizontal blue G crossbar
        val cy = this.size.height * 0.50f
        drawLine(
            color = EcosystemGoogleBlue,
            start = Offset(this.size.width * 0.52f, cy),
            end = Offset(this.size.width - inset * 0.45f, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Square
        )
    }
}

/**
 * Clean-room metallic landscape Tablet / Android System emblem drawn on Canvas.
 */
@Composable
internal fun PlayBookTabletSystemEmblem(
    size: Dp = 17.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val padX = w * 0.06f
        val padY = h * 0.14f
        val bodyW = w - padX * 2f
        val bodyH = h - padY * 2f

        // Outer metallic bezel
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = if (active) {
                    listOf(Color(0xFFE3ECFA), Color(0xFF7FA8F8), Color(0xFF2B6CF6))
                } else {
                    listOf(Color(0xFFBAC4D2), Color(0xFF748091))
                }
            ),
            topLeft = Offset(padX, padY),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Inner glossy screen
        val screenPadX = w * 0.17f
        val screenPadY = h * 0.24f
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = if (active) {
                    listOf(Color(0xFF14357A), Color(0xFF0A1B40))
                } else {
                    listOf(Color(0xFF1E242E), Color(0xFF11151B))
                }
            ),
            topLeft = Offset(screenPadX, screenPadY),
            size = Size(w - screenPadX * 2f, h - screenPadY * 2f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Subtle screen cyan/cobalt accent bars
        drawLine(
            color = if (active) Color(0xFF66B2FF) else Color(0xFF8C97A8),
            start = Offset(w * 0.27f, h * 0.44f),
            end = Offset(w * 0.73f, h * 0.44f),
            strokeWidth = h * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = if (active) Color(0xFF34A853) else Color(0xFF6E7785),
            start = Offset(w * 0.27f, h * 0.60f),
            end = Offset(w * 0.58f, h * 0.60f),
            strokeWidth = h * 0.07f,
            cap = StrokeCap.Round
        )

        // Tiny right bezel home dot
        drawCircle(
            color = if (active) Color.White else Color(0xFFCFD6DF),
            radius = w * 0.04f,
            center = Offset(w - padX - w * 0.055f, h * 0.50f)
        )
    }
}

/**
 * TAB 2 — Google Hub & Discover Landscape Split Pane.
 */
@Composable
internal fun PlayBookGoogleHubPane(
    googleApps: List<PlayBookDeviceApp>,
    isLoadingApps: Boolean,
    onRefreshApps: () -> Unit,
    onMinimize: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var searchQuery by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3200L)
            statusMessage = null
        }
    }

    fun submitGoogleSearch(rawQuery: String) {
        val clean = rawQuery.trim()
        keyboardController?.hide()
        val opened = if (clean.isEmpty()) {
            openGoogleDiscover(context)
        } else {
            openGoogleQuery(context, clean)
        }
        statusMessage = if (opened) {
            if (clean.isEmpty()) "Abriendo Google Discover..." else "Buscando \"$clean\" en Google..."
        } else {
            "No se encontró una app de navegador o Google"
        }
    }

    PlayBookLightSplitPane(
        leftWeight = 0.36f,
        leftContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayBookColors.SidebarSilver)
            ) {
                PlayBookSilverHeader(
                    title = "Google Hub",
                    subtitle = "Búsqueda y Discover",
                    actions = {
                        PlayBookGoogleGEmblem(size = 20.dp)
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Google Search Beveled Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(6.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BÚSQUEDA GOOGLE",
                            style = PlayBookTypography.SectionCap,
                            color = EcosystemGoogleBlueDeep,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(5.dp))
                                .background(PlayBookColors.PaperOffWhite)
                                .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
                                .padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Buscar",
                                tint = EcosystemGoogleBlueDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Buscar en Google...",
                                        color = PlayBookColors.InkMuted,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = PlayBookTypography.Body.copy(
                                        color = PlayBookColors.InkPrimary,
                                        fontSize = 13.sp
                                    ),
                                    cursorBrush = SolidColor(EcosystemGoogleBlue),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { submitGoogleSearch(searchQuery) }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = PlayBookColors.InkSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }

                        // Compact Bevel Search Submit Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF5B9BFF), EcosystemGoogleBlue, EcosystemGoogleBlueDeep)
                                    )
                                )
                                .border(1.dp, Color(0xFF1255B8), RoundedCornerShape(5.dp))
                                .clickable { submitGoogleSearch(searchQuery) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Buscar en Google",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Prominent Blue Abrir Google Discover Button
                    val discoverShape = RoundedCornerShape(7.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(discoverShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF5397FF),
                                        EcosystemGoogleBlue,
                                        EcosystemGoogleBlueDeep
                                    )
                                )
                            )
                            .border(1.2.dp, Color(0xFF104BA1), discoverShape)
                            .clickable {
                                val opened = openGoogleDiscover(context)
                                statusMessage = if (opened) {
                                    "Abriendo Google Discover..."
                                } else {
                                    "No se pudo abrir Google Discover"
                                }
                            }
                    ) {
                        // Classic PlayBook top glass sheen
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.24f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.20f))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Explore,
                                    contentDescription = "Google Discover",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Abrir Google Discover",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Noticias, clima y tarjetas en vivo",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Quick Discover Topic Buttons (2x2 Metallic Grid)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "TEMAS RÁPIDOS DE DISCOVER",
                            style = PlayBookTypography.SectionCap,
                            color = PlayBookColors.InkSecondary,
                            fontSize = 10.sp
                        )
                        DiscoverTopics.chunked(2).forEach { rowTopics ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTopics.forEach { topic ->
                                    PlayBookDiscoverTopicButton(
                                        topic = topic,
                                        onClick = { submitGoogleSearch(topic.query) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Silver Footer
                PlayBookDivider(color = PlayBookColors.LightBorder)
                PlayBookPanelFooterBar(
                    label = "${googleApps.size} apps de Google",
                    onRefresh = onRefreshApps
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
                    title = "Apps de Google",
                    subtitle = "Todas las apps de Google instaladas en esta tablet",
                    actions = {
                        PlayBookCompactCountChip(
                            text = "${googleApps.size}",
                            accent = EcosystemGoogleBlueDeep
                        )
                        PlayBookHeaderSquareIconButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = "Actualizar apps",
                            onClick = onRefreshApps
                        )
                        PlayBookHeaderSquareIconButton(
                            icon = Icons.Filled.Minimize,
                            contentDescription = "Minimizar",
                            onClick = onMinimize
                        )
                    }
                )

                if (statusMessage != null) {
                    PlayBookEcosystemStatusBanner(
                        message = statusMessage.orEmpty(),
                        accentColor = EcosystemGoogleBlueDeep
                    )
                }

                if (isLoadingApps && googleApps.isEmpty()) {
                    PlayBookEmptyAppsState(
                        title = "Cargando apps de Google...",
                        subtitle = "Escaneando paquetes instalados en la tablet.",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else if (googleApps.isEmpty()) {
                    PlayBookEmptyAppsState(
                        title = "No se detectaron apps de Google",
                        subtitle = "Puedes abrir Google Discover en el navegador o refrescar la lista.",
                        actionLabel = "Abrir Google Web",
                        onAction = { submitGoogleSearch("") },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(PlayBookColors.PaperWhite),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = googleApps,
                            key = { "${it.packageName}/${it.activityName}" }
                        ) { app ->
                            PlayBookDeviceAppTile(
                                app = app,
                                fallbackAccent = EcosystemGoogleBlue,
                                onClick = {
                                    val launched = PlayBookDefaultLauncherHelper.launchPackage(
                                        context = context,
                                        packageName = app.packageName,
                                        activityName = app.activityName
                                    )
                                    statusMessage = if (launched) {
                                        "Abriendo ${app.label}..."
                                    } else {
                                        "No se pudo abrir ${app.label}"
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    )
}

/**
 * TAB 3 — Tablet / Sistema Launcher & Apps Landscape Split Pane.
 */
@Composable
internal fun PlayBookTabletSystemPane(
    tabletApps: List<PlayBookDeviceApp>,
    isLoadingApps: Boolean,
    isDefaultHome: Boolean,
    currentHomeLabel: String,
    onRequestDefaultHome: () -> Unit,
    onRefreshApps: () -> Unit,
    onMinimize: () -> Unit
) {
    val context = LocalContext.current
    var filterQuery by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(3200L)
            statusMessage = null
        }
    }

    val filteredTabletApps = remember(tabletApps, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) {
            tabletApps
        } else {
            tabletApps.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
    }

    PlayBookLightSplitPane(
        leftWeight = 0.36f,
        leftContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayBookColors.SidebarSilver)
            ) {
                PlayBookSilverHeader(
                    title = "Tablet / Sistema",
                    subtitle = "Launcher y Apps del Dispositivo",
                    actions = {
                        PlayBookTabletSystemEmblem(size = 20.dp, active = true)
                    }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Current Default Launcher Status Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(PlayBookColors.PaperWhite)
                            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(7.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF232934), Color(0xFF151921))
                                    )
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "LAUNCHER PREDETERMINADO",
                                color = PlayBookColors.TextSilver,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (isDefaultHome) {
                                            PlayBookColors.StatusGreen.copy(alpha = 0.22f)
                                        } else {
                                            EcosystemTabletBlue.copy(alpha = 0.24f)
                                        }
                                    )
                                    .border(
                                        0.8.dp,
                                        if (isDefaultHome) PlayBookColors.StatusGreen else EcosystemTabletBlue,
                                        RoundedCornerShape(3.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (isDefaultHome) "PLAYBOOK ACTIVO" else "SISTEMA",
                                    color = if (isDefaultHome) Color(0xFF8FF5B8) else Color(0xFFA8C8FF),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0xFFE7EFFA), Color(0xFFD2E0F5))
                                        )
                                    )
                                    .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                PlayBookTabletSystemEmblem(size = 24.dp, active = true)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = currentHomeLabel,
                                    color = PlayBookColors.InkPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isDefaultHome) {
                                        "El botón Inicio regresa directamente a PlayBook OS."
                                    } else {
                                        "Establece PlayBook como inicio o alterna al launcher original."
                                    },
                                    color = PlayBookColors.InkSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 1-Tap Action 1: Poner PlayBook Predeterminado
                    PlayBookSystemActionButton(
                        title = if (isDefaultHome) "PlayBook ya es Predeterminado" else "Poner PlayBook Predeterminado",
                        subtitle = if (isDefaultHome) "Toca para gestionar en ajustes de inicio" else "Activar PlayBook OS como pantalla de inicio",
                        icon = if (isDefaultHome) Icons.Filled.Check else Icons.Filled.Star,
                        primaryGradient = if (isDefaultHome) {
                            listOf(Color(0xFF2EA062), Color(0xFF1D7344))
                        } else {
                            listOf(Color(0xFF4282FF), EcosystemTabletBlue, EcosystemTabletBlueDeep)
                        },
                        borderColor = if (isDefaultHome) Color(0xFF155733) else Color(0xFF0E348C),
                        isLight = false,
                        onClick = onRequestDefaultHome
                    )

                    // Action 2: Abrir Launcher del Sistema
                    PlayBookSystemActionButton(
                        title = "Abrir Launcher del Sistema",
                        subtitle = "Ir al escritorio nativo de la tablet",
                        icon = Icons.Filled.Home,
                        primaryGradient = listOf(Color(0xFF394250), Color(0xFF222832)),
                        borderColor = Color(0xFF141820),
                        isLight = false,
                        onClick = {
                            val opened = PlayBookDefaultLauncherHelper.openDefaultSystemLauncher(context)
                            statusMessage = if (opened) {
                                "Abriendo launcher del sistema..."
                            } else {
                                "No se encontró otro launcher en la tablet"
                            }
                        }
                    )

                    // Action 3: Ajustes de Inicio
                    PlayBookSystemActionButton(
                        title = "Ajustes de Inicio",
                        subtitle = "Cambiar app de inicio en Android",
                        icon = Icons.Filled.Settings,
                        primaryGradient = listOf(PlayBookColors.PaperWhite, PlayBookColors.ChromeToolbarBottom),
                        borderColor = PlayBookColors.LightBorder,
                        isLight = true,
                        onClick = {
                            PlayBookDefaultLauncherHelper.openHomeSettings(context)
                            statusMessage = "Abriendo ajustes de pantalla de inicio..."
                        }
                    )
                }

                // Bottom Silver Footer
                PlayBookDivider(color = PlayBookColors.LightBorder)
                PlayBookPanelFooterBar(
                    label = "${tabletApps.size} apps de la tablet",
                    onRefresh = onRefreshApps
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
                    title = "Apps de la Tablet",
                    subtitle = "Aplicaciones del sistema y terceros instaladas",
                    actions = {
                        PlayBookCompactCountChip(
                            text = "${filteredTabletApps.size}",
                            accent = EcosystemTabletBlueDeep
                        )
                        PlayBookHeaderSquareIconButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = "Actualizar apps",
                            onClick = onRefreshApps
                        )
                        PlayBookHeaderSquareIconButton(
                            icon = Icons.Filled.Minimize,
                            contentDescription = "Minimizar",
                            onClick = onMinimize
                        )
                    }
                )

                // Compact Light Filter Bar for Tablet Apps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PlayBookColors.SidebarSilver)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Filtrar apps",
                        tint = PlayBookColors.InkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    PlayBookLightTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = "Filtrar apps de la tablet...",
                        modifier = Modifier.weight(1f)
                    )
                    if (filterQuery.isNotEmpty()) {
                        PlayBookHeaderSquareIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = "Limpiar filtro",
                            onClick = { filterQuery = "" }
                        )
                    }
                }
                PlayBookDivider(color = PlayBookColors.LightBorder)

                if (statusMessage != null) {
                    PlayBookEcosystemStatusBanner(
                        message = statusMessage.orEmpty(),
                        accentColor = EcosystemTabletBlueDeep
                    )
                }

                if (isLoadingApps && tabletApps.isEmpty()) {
                    PlayBookEmptyAppsState(
                        title = "Cargando apps de la tablet...",
                        subtitle = "Escaneando lanzadores disponibles.",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else if (filteredTabletApps.isEmpty()) {
                    PlayBookEmptyAppsState(
                        title = if (filterQuery.isNotBlank()) "Sin coincidencias" else "No se encontraron apps",
                        subtitle = if (filterQuery.isNotBlank()) {
                            "Ninguna app coincide con \"$filterQuery\"."
                        } else {
                            "Toca actualizar para volver a leer las apps instaladas."
                        },
                        actionLabel = if (filterQuery.isNotBlank()) "Limpiar filtro" else "Actualizar",
                        onAction = {
                            if (filterQuery.isNotBlank()) filterQuery = "" else onRefreshApps()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(PlayBookColors.PaperWhite),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = filteredTabletApps,
                            key = { "${it.packageName}/${it.activityName}" }
                        ) { app ->
                            PlayBookDeviceAppTile(
                                app = app,
                                fallbackAccent = EcosystemTabletBlue,
                                onClick = {
                                    val launched = PlayBookDefaultLauncherHelper.launchPackage(
                                        context = context,
                                        packageName = app.packageName,
                                        activityName = app.activityName
                                    )
                                    statusMessage = if (launched) {
                                        "Abriendo ${app.label}..."
                                    } else {
                                        "No se pudo abrir ${app.label}"
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun PlayBookDiscoverTopicButton(
    topic: DiscoverTopic,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(PlayBookColors.PaperWhite, Color(0xFFE9EFF6))
                )
            )
            .border(1.dp, PlayBookColors.LightBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(topic.accent.copy(alpha = 0.14f))
                .border(0.8.dp, topic.accent.copy(alpha = 0.45f), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = topic.icon,
                contentDescription = topic.label,
                tint = topic.accent,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = topic.label,
            color = PlayBookColors.InkPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlayBookSystemActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primaryGradient: List<Color>,
    borderColor: Color,
    isLight: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val contentTint = if (isLight) PlayBookColors.InkPrimary else Color.White
    val subtitleTint = if (isLight) PlayBookColors.InkSecondary else Color.White.copy(alpha = 0.82f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(primaryGradient))
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isLight) 0.45f else 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        if (isLight) PlayBookColors.SidebarSilver else Color.White.copy(alpha = 0.16f)
                    )
                    .border(
                        0.8.dp,
                        if (isLight) PlayBookColors.LightBorder else Color.White.copy(alpha = 0.28f),
                        RoundedCornerShape(5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isLight) EcosystemTabletBlueDeep else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = contentTint,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = subtitleTint,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlayBookDeviceAppTile(
    app: PlayBookDeviceApp,
    fallbackAccent: Color,
    onClick: () -> Unit
) {
    val tileShape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier
            .clip(tileShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(PlayBookColors.PaperWhite, PlayBookColors.PaperOffWhite)
                )
            )
            .border(1.dp, PlayBookColors.LightBorder.copy(alpha = 0.85f), tileShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val iconShape = RoundedCornerShape(10.dp)
        if (app.icon != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(iconShape)
                    .background(PlayBookColors.PaperWhite)
                    .border(0.8.dp, PlayBookColors.LightBorder, iconShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = app.icon!!,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        } else {
            PlayBookMonogramAvatar(
                initials = app.label.take(2).uppercase(),
                baseColor = fallbackAccent,
                size = 48.dp
            )
        }

        Text(
            text = app.label,
            color = PlayBookColors.InkPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
private fun PlayBookCompactCountChip(
    text: String,
    accent: Color
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.45f), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun PlayBookHeaderSquareIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(PlayBookColors.PaperWhite)
            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = PlayBookColors.InkPrimary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun PlayBookPanelFooterBar(
    label: String,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(
                Brush.verticalGradient(
                    listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom)
                )
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = PlayBookColors.InkSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(PlayBookColors.PaperWhite)
                .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(4.dp))
                .clickable(onClick = onRefresh)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Actualizar",
                tint = PlayBookColors.InkPrimary,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "Actualizar",
                color = PlayBookColors.InkPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlayBookEcosystemStatusBanner(
    message: String,
    accentColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(accentColor.copy(alpha = 0.10f))
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        PlayBookDivider(color = accentColor.copy(alpha = 0.30f))
    }
}

@Composable
private fun PlayBookEmptyAppsState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = PlayBookTypography.PanelTitle,
                color = PlayBookColors.InkPrimary,
                fontSize = 15.sp
            )
            Text(
                text = subtitle,
                style = PlayBookTypography.Caption,
                color = PlayBookColors.InkSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4CA8EB), PlayBookColors.PlayBookRoyalBlue)
                            )
                        )
                        .border(1.dp, Color(0xFF0E4578), RoundedCornerShape(5.dp))
                        .clickable(onClick = onAction)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = actionLabel,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun openGoogleDiscover(context: Context): Boolean {
    val launchedApp = PlayBookDefaultLauncherHelper.launchPackage(
        context = context,
        packageName = "com.google.android.googlequicksearchbox"
    )
    if (launchedApp) return true
    return runCatching {
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(webIntent)
        true
    }.getOrDefault(false)
}

private fun openGoogleQuery(context: Context, query: String): Boolean {
    val webSearchOpened = runCatching {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(searchIntent)
        true
    }.getOrDefault(false)
    if (webSearchOpened) return true

    return runCatching {
        val encoded = Uri.encode(query)
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
        true
    }.getOrDefault(false)
}
