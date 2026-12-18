package com.lfa.bbplaybook.launcher

import android.annotation.SuppressLint
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookDefaultLauncherHelper
import com.lfa.bbplaybook.designsystem.PlayBookDeviceApp
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

private data class GoogleQuickAppSpec(
    val label: String,
    val packageName: String,
    val fallbackUrl: String,
    val dotColor: Color
)

private val GoogleSuiteSpecs = listOf(
    GoogleQuickAppSpec("Google", "com.google.android.googlequicksearchbox", "https://www.google.com", GoogleBlue),
    GoogleQuickAppSpec("Gemini", "com.google.android.apps.bard", "https://gemini.google.com", Color(0xFF7B9CFF)),
    GoogleQuickAppSpec("YouTube", "com.google.android.youtube", "https://m.youtube.com", GoogleRed),
    GoogleQuickAppSpec("Maps", "com.google.android.apps.maps", "https://maps.google.com", GoogleGreen),
    GoogleQuickAppSpec("Gmail", "com.google.android.gm", "https://mail.google.com", Color(0xFFF26B5B)),
    GoogleQuickAppSpec("Chrome", "com.android.chrome", "https://news.google.com/?hl=es-419&gl=US&ceid=US:es-419", GoogleYellow)
)

private enum class LeftSpaceTab {
    GOOGLE_DISCOVER,
    SUMMARY_PANEL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayBookGoogleDiscoverPanel(
    deviceApps: List<PlayBookDeviceApp>,
    readerUrl: String?,
    readerTitle: String,
    onOpenReader: (url: String, title: String) -> Unit,
    onCloseReader: () -> Unit,
    onLaunchDeviceApp: (PlayBookDeviceApp) -> Unit,
    onReturnToCards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    var activeTabName by rememberSaveable { mutableStateOf(LeftSpaceTab.GOOGLE_DISCOVER.name) }
    val activeTab = remember(activeTabName) {
        runCatching { LeftSpaceTab.valueOf(activeTabName) }.getOrDefault(LeftSpaceTab.GOOGLE_DISCOVER)
    }
    var selectedTopic by remember { mutableStateOf(GoogleDiscoverTopic.FOR_YOU) }
    var searchText by remember { mutableStateOf("") }
    var activeNewsQuery by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var isLoadingNews by remember { mutableStateOf(true) }
    var articles by remember { mutableStateOf<List<GoogleNewsArticle>>(emptyList()) }
    var snapshot by remember { mutableStateOf<GoogleSnapshotInfo?>(null) }

    val dateHeader = remember {
        SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "US"))
            .format(Date())
            .replaceFirstChar { it.titlecase(Locale("es", "US")) }
    }

    LaunchedEffect(refreshNonce) {
        snapshot = PlayBookGoogleDiscoverRepository.fetchSnapshotInfo(context)
    }

    LaunchedEffect(selectedTopic, activeNewsQuery, refreshNonce) {
        isLoadingNews = true
        articles = PlayBookGoogleDiscoverRepository.fetchNews(
            context = context,
            topic = selectedTopic,
            customQuery = activeNewsQuery
        )
        isLoadingNews = false
    }

    fun submitGoogleSearch(raw: String) {
        val q = raw.trim()
        focusManager.clearFocus()
        if (q.isEmpty()) {
            activeNewsQuery = null
            return
        }
        if (q.startsWith("http://") || q.startsWith("https://")) {
            onOpenReader(q, q)
        } else {
            val encoded = URLEncoder.encode(q, "UTF-8")
            onOpenReader("https://www.google.com/search?q=$encoded&hl=es-419", "Google: $q")
        }
    }

    fun launchGoogleSuiteItem(spec: GoogleQuickAppSpec) {
        val match = deviceApps.firstOrNull { it.packageName == spec.packageName }
        if (match != null) {
            onLaunchDeviceApp(match)
        } else if (!PlayBookDefaultLauncherHelper.launchPackage(context, spec.packageName)) {
            onOpenReader(spec.fallbackUrl, spec.label)
        }
    }

    if (readerUrl != null) {
        GoogleDiscoverEmbeddedReader(
            url = readerUrl,
            title = readerTitle,
            onBackToDiscover = onCloseReader,
            onReturnToCards = {
                onCloseReader()
                onReturnToCards()
            },
            modifier = modifier.fillMaxSize()
        )
        return
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xEB0E131B),
                        Color(0xF50B0E14),
                        Color(0xFA090B10)
                    )
                )
            )
    ) {
        val isLandscape = maxWidth >= 680.dp
        val columns = if (isLandscape) 2 else 1

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isLandscape) 22.dp else 14.dp, vertical = 10.dp)
        ) {
            // PERSISTENT TOP TAB SWITCHER BAR:
            // Tab 1 (DEFAULT): Google Discover | Tab 2: Panel Resumen (previous screen preserved 100%)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF141A23))
                        .border(1.dp, Color(0xFF283344), RoundedCornerShape(12.dp))
                        .padding(4.dp)
                ) {
                    val isDiscoverTab = activeTab == LeftSpaceTab.GOOGLE_DISCOVER
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isDiscoverTab) GoogleBlue.copy(alpha = 0.25f) else Color.Transparent
                            )
                            .then(
                                if (isDiscoverTab) {
                                    Modifier.border(1.dp, GoogleBlue, RoundedCornerShape(9.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { activeTabName = LeftSpaceTab.GOOGLE_DISCOVER.name }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        GoogleGLogoCanvas(size = 15.dp)
                        Text(
                            text = "Google Discover",
                            fontSize = 12.5.sp,
                            fontWeight = if (isDiscoverTab) FontWeight.Bold else FontWeight.Medium,
                            color = if (isDiscoverTab) PlayBookColors.TextBright else PlayBookColors.TextSilver
                        )
                    }

                    val isSummaryTab = activeTab == LeftSpaceTab.SUMMARY_PANEL
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (isSummaryTab) PlayBookColors.PlayBookCyan.copy(alpha = 0.22f)
                                else Color.Transparent
                            )
                            .then(
                                if (isSummaryTab) {
                                    Modifier.border(1.dp, PlayBookColors.PlayBookCyan, RoundedCornerShape(9.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { activeTabName = LeftSpaceTab.SUMMARY_PANEL.name }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TrendingUp,
                            contentDescription = null,
                            tint = if (isSummaryTab) PlayBookColors.PlayBookCyan else PlayBookColors.TextSilver,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Panel Resumen",
                            fontSize = 12.5.sp,
                            fontWeight = if (isSummaryTab) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSummaryTab) PlayBookColors.TextBright else PlayBookColors.TextSilver
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF181F2A))
                            .border(1.dp, Color(0xFF2F3847), RoundedCornerShape(9.dp))
                            .clickable { refreshNonce++ },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar",
                            tint = PlayBookColors.TextBright,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF223042), Color(0xFF151E2B))
                                )
                            )
                            .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                            .clickable(onClick = onReturnToCards)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Tarjetas",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.TextBright
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Ir a las tarjetas",
                            tint = PlayBookColors.PlayBookCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (activeTab == LeftSpaceTab.GOOGLE_DISCOVER) {
                GoogleDiscoverDefaultFeedView(
                    weather = snapshot?.weather,
                    refreshNonce = refreshNonce,
                    onSearchGoogle = ::submitGoogleSearch,
                    onVoiceSearch = { launchGoogleVoiceSearch(context) },
                    onOpenUrl = onOpenReader,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                // PRESERVED SUMMARY PANEL TAB ("esta pantalla"): Search Bar + Clima + Finanzas + Suite + Secciones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF171D27))
                            .border(1.dp, Color(0xFF333E4F), RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Buscar en Google",
                            tint = GoogleBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchText.isEmpty()) {
                                Text(
                                    text = "Buscar en Google o filtrar noticias...",
                                    fontSize = 13.5.sp,
                                    color = PlayBookColors.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 13.5.sp,
                                    color = PlayBookColors.TextBright,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(GoogleBlue),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { submitGoogleSearch(searchText) }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchText.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpiar búsqueda",
                                tint = PlayBookColors.TextSilver,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        searchText = ""
                                        activeNewsQuery = null
                                    }
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GoogleBlue)
                                    .clickable { submitGoogleSearch(searchText) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Ir",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Búsqueda por voz de Google",
                            tint = GoogleRed,
                            modifier = Modifier
                                .size(19.dp)
                                .clickable { launchGoogleVoiceSearch(context) }
                        )
                    }
                }

                if (isLoadingNews) {
                    LinearProgressIndicator(
                        color = GoogleBlue,
                        trackColor = Color(0xFF1B222E),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .height(2.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val heroArticle = articles.firstOrNull()
                val restArticles = if (articles.size > 1) articles.drop(1) else emptyList()

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // SECTION 1: Google At-a-Glance Info Widgets (Weather + Markets + Google Suite)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GoogleAtAGlanceSection(
                        dateHeader = dateHeader,
                        snapshot = snapshot,
                        isLandscape = isLandscape,
                        onOpenWeather = {
                            onOpenReader(
                                "https://www.google.com/search?q=clima+hoy&hl=es-419",
                                "Google Clima"
                            )
                        },
                        onOpenMarkets = {
                            onOpenReader(
                                "https://www.google.com/finance/?hl=es-419",
                                "Google Finanzas"
                            )
                        },
                        onSelectQuickTopic = { q ->
                            searchText = q
                            activeNewsQuery = q
                        },
                        onLaunchGoogleApp = ::launchGoogleSuiteItem
                    )
                }

                // SECTION 2: Topic Tabs (FlowRow -> zero horizontal swipe conflict with Home Pager!)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GoogleDiscoverTopic.entries.forEach { topic ->
                            val selected = activeNewsQuery == null && selectedTopic == topic
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) GoogleBlue.copy(alpha = 0.24f)
                                        else Color(0xFF161C26)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) GoogleBlue else Color(0xFF283140),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        activeNewsQuery = null
                                        searchText = ""
                                        selectedTopic = topic
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = topic.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color(0xFFEAF2FF) else PlayBookColors.TextSilver
                                )
                            }
                        }

                        // Direct Full Google News Web Portal chip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1A2330))
                                .border(1.dp, GoogleGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .clickable {
                                    onOpenReader(
                                        "https://news.google.com/?hl=es-419&gl=US&ceid=US:es-419",
                                        "Google Noticias Web"
                                    )
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = GoogleGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Portal Google Noticias",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD9FBE6)
                            )
                        }
                    }
                }

                // Active search filter banner if filtering news by topic
                if (activeNewsQuery != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF182232))
                                .border(1.dp, GoogleBlue.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Noticias sobre: \"$activeNewsQuery\"",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayBookColors.TextBright
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Buscar en Google.com ›",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoogleBlue,
                                    modifier = Modifier.clickable {
                                        submitGoogleSearch(activeNewsQuery.orEmpty())
                                    }
                                )
                                Text(
                                    text = "Ver todas",
                                    fontSize = 12.sp,
                                    color = PlayBookColors.TextSilver,
                                    modifier = Modifier.clickable {
                                        activeNewsQuery = null
                                        searchText = ""
                                    }
                                )
                            }
                        }
                    }
                }

                // SECTION 3: Featured Hero Google News Story
                if (heroArticle != null) {
                    item(
                        key = "hero_${heroArticle.id}",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        GoogleHeroNewsCard(
                            article = heroArticle,
                            onClick = { onOpenReader(heroArticle.link, heroArticle.sourceName) }
                        )
                    }
                }

                // SECTION 4: Multi-Column Google Discover News Cards
                items(
                    items = restArticles,
                    key = { it.id }
                ) { article ->
                    GoogleNewsItemCard(
                        article = article,
                        onClick = { onOpenReader(article.link, article.sourceName) }
                    )
                }
            }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoogleAtAGlanceSection(
    dateHeader: String,
    snapshot: GoogleSnapshotInfo?,
    isLandscape: Boolean,
    onOpenWeather: () -> Unit,
    onOpenMarkets: () -> Unit,
    onSelectQuickTopic: (String) -> Unit,
    onLaunchGoogleApp: (GoogleQuickAppSpec) -> Unit
) {
    val cardShape = RoundedCornerShape(10.dp)
    val weather = snapshot?.weather
    val markets = snapshot?.markets.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Live Local Weather
                WeatherSnapshotCard(
                    dateHeader = dateHeader,
                    weather = weather,
                    updatedAt = snapshot?.updatedAtLabel,
                    onClick = onOpenWeather,
                    modifier = Modifier.weight(1f)
                )
                // Card 2: Live Markets & FX
                MarketsSnapshotCard(
                    markets = markets,
                    onClick = onOpenMarkets,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            WeatherSnapshotCard(
                dateHeader = dateHeader,
                weather = weather,
                updatedAt = snapshot?.updatedAtLabel,
                onClick = onOpenWeather,
                modifier = Modifier.fillMaxWidth()
            )
            MarketsSnapshotCard(
                markets = markets,
                onClick = onOpenMarkets,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Google Apps & Instant Info Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Color(0xFF141A24))
                .border(1.dp, Color(0xFF263040), cardShape)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                GoogleSuiteSpecs.forEach { spec ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF1D2532))
                            .border(0.8.dp, spec.dotColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                            .clickable { onLaunchGoogleApp(spec) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(spec.dotColor)
                        )
                        Text(
                            text = spec.label,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PlayBookColors.TextBright
                        )
                    }
                }

                listOf("Última hora", "Inteligencia Artificial", " Economía EE. UU.").forEach { topic ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF18202C))
                            .border(0.8.dp, Color(0xFF2E394B), RoundedCornerShape(7.dp))
                            .clickable { onSelectQuickTopic(topic.trim()) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "# ${topic.trim()}",
                            fontSize = 11.sp,
                            color = PlayBookColors.TextSilver
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherSnapshotCard(
    dateHeader: String,
    weather: GoogleWeatherInfo?,
    updatedAt: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF172233), Color(0xFF131A26))
                )
            )
            .border(1.dp, Color(0xFF2B3A52), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = dateHeader,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoogleBlue
            )
            Text(
                text = weather?.location ?: "Cargando clima local...",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.TextBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (weather != null) {
                    "${weather.condition} · Humedad ${weather.humidity} · Viento ${weather.wind}"
                } else {
                    "Información meteorológica de Google en directo"
                },
                fontSize = 11.sp,
                color = PlayBookColors.TextSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WbSunny,
                contentDescription = null,
                tint = GoogleYellow,
                modifier = Modifier.size(28.dp)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = weather?.tempFahrenheit ?: "--°F",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlayBookColors.TextBright
                )
                Text(
                    text = buildString {
                        append(weather?.tempCelsius ?: "--°C")
                        if (!updatedAt.isNullOrBlank()) append(" · $updatedAt")
                    },
                    fontSize = 10.5.sp,
                    color = PlayBookColors.TextSilver
                )
            }
        }
    }
}

@Composable
private fun MarketsSnapshotCard(
    markets: List<GoogleMarketQuote>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF151E2A), Color(0xFF121722))
                )
            )
            .border(1.dp, Color(0xFF283548), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp)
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
                    imageVector = Icons.Filled.TrendingUp,
                    contentDescription = null,
                    tint = GoogleGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "GOOGLE FINANZAS Y DIVISAS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = PlayBookColors.TextSilver
                )
            }
            Text(
                text = "Abrir panel ›",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoogleBlue
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val displayQuotes = if (markets.isNotEmpty()) markets.take(4) else listOf(
                GoogleMarketQuote("BTC/USD", "Bitcoin", "...", null),
                GoogleMarketQuote("ETH/USD", "Ethereum", "...", null),
                GoogleMarketQuote("EUR/USD", "Euro", "...", null),
                GoogleMarketQuote("USD/MXN", "Peso MX", "...", null)
            )
            displayQuotes.forEach { q ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF1A2230))
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = q.symbol,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PlayBookColors.TextSilver,
                        maxLines = 1
                    )
                    Text(
                        text = q.valueText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlayBookColors.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val chg = q.changePercent
                    if (chg != null) {
                        val up = chg >= 0.0
                        Text(
                            text = String.format(Locale.US, "%s%.1f%%", if (up) "+" else "", chg),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (up) GoogleGreen else GoogleRed
                        )
                    } else {
                        Text(
                            text = q.label,
                            fontSize = 9.5.sp,
                            color = PlayBookColors.TextDim,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleHeroNewsCard(
    article: GoogleNewsArticle,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val accent = remember(article.sourceName) { publisherAccentColor(article.sourceName) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A2332), Color(0xFF131923))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.50f), shape)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PublisherBadge(name = article.sourceName, color = accent)
                Text(
                    text = article.sourceName,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PlayBookColors.TextBright
                )
                if (article.sourceDomain.isNotBlank()) {
                    Text(
                        text = "· ${article.sourceDomain}",
                        fontSize = 11.5.sp,
                        color = PlayBookColors.TextDim
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(GoogleBlue.copy(alpha = 0.22f))
                        .border(0.8.dp, GoogleBlue.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "DESTACADA",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFDCEBFF)
                    )
                }
                Text(
                    text = article.relativeTime,
                    fontSize = 11.5.sp,
                    color = PlayBookColors.TextSilver
                )
            }
        }

        Text(
            text = article.title,
            fontSize = 18.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.Bold,
            color = PlayBookColors.TextBright
        )

        if (article.relatedHeadlines.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0F141D))
                    .padding(10.dp)
            ) {
                Text(
                    text = "Cobertura completa en Google Noticias:",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GoogleBlue
                )
                article.relatedHeadlines.forEach { related ->
                    Text(
                        text = "• $related",
                        fontSize = 12.sp,
                        color = PlayBookColors.TextSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleNewsItemCard(
    article: GoogleNewsArticle,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val accent = remember(article.sourceName) { publisherAccentColor(article.sourceName) }

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .clip(shape)
            .background(Color(0xFF151B24))
            .border(1.dp, Color(0xFF263040), shape)
            .clickable(onClick = onClick)
            .padding(13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PublisherBadge(name = article.sourceName, color = accent)
                Text(
                    text = article.sourceName,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.TextSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = article.relativeTime,
                    fontSize = 10.5.sp,
                    color = PlayBookColors.TextDim
                )
            }

            Text(
                text = article.title,
                fontSize = 14.sp,
                lineHeight = 18.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.TextBright,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = article.sourceDomain.ifBlank { "news.google.com" },
                fontSize = 10.5.sp,
                color = PlayBookColors.TextDim,
                maxLines = 1
            )
            Text(
                text = "Leer noticia ›",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoogleBlue
            )
        }
    }
}

@Composable
private fun PublisherBadge(name: String, color: Color) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.24f))
            .border(0.8.dp, color.copy(alpha = 0.75f), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().firstOrNull()?.uppercase() ?: "G",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GoogleDiscoverEmbeddedReader(
    url: String,
    title: String,
    onBackToDiscover: () -> Unit,
    onReturnToCards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadingProgress by remember { mutableIntStateOf(15) }
    var currentTitle by remember(title) { mutableStateOf(title) }
    var currentUrl by remember(url) { mutableStateOf(url) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(
        modifier = modifier
            .background(PlayBookColors.ObsidianBase)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(Color(0xFF141A23))
                .padding(horizontal = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1F2836))
                    .border(1.dp, GoogleBlue.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .clickable {
                        val wv = webViewRef
                        if (wv != null && wv.canGoBack()) {
                            wv.goBack()
                        } else {
                            onBackToDiscover()
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver a Google Discover",
                    tint = GoogleBlue,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Discover",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.TextBright
                )
            }

            GoogleGLogoCanvas(size = 18.dp)

            Text(
                text = currentTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.TextBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF1D2532))
                    .clickable {
                        runCatching {
                            val ext = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(ext)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Abrir en navegador externo",
                    tint = PlayBookColors.TextSilver,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1F2D3E))
                    .border(1.dp, PlayBookColors.PlayBookCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onReturnToCards)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "Tarjetas",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PlayBookColors.TextBright
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Volver a tarjetas",
                    tint = PlayBookColors.PlayBookCyan,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        if (loadingProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadingProgress / 100f },
                color = GoogleBlue,
                trackColor = Color(0xFF1A212C),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(android.graphics.Color.parseColor("#0E131B"))
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val target = request?.url?.toString() ?: return false
                            if (target.startsWith("http://") || target.startsWith("https://")) {
                                currentUrl = target
                                return false
                            }
                            return true
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadingProgress = newProgress
                        }

                        override fun onReceivedTitle(view: WebView?, received: String?) {
                            if (!received.isNullOrBlank()) {
                                currentTitle = received
                            }
                        }
                    }
                    webViewRef = this
                    loadUrl(url)
                }
            },
            update = { wv ->
                webViewRef = wv
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
internal fun GoogleGLogoCanvas(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.21f
        val inset = stroke * 0.62f
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        // Red top arc
        drawArc(
            color = GoogleRed,
            startAngle = -148f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = GoogleYellow,
            startAngle = 145f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = GoogleGreen,
            startAngle = 44f,
            sweepAngle = 102f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        // Blue right arc + horizontal bar
        drawArc(
            color = GoogleBlue,
            startAngle = -10f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = GoogleBlue,
            start = Offset(this.size.width * 0.50f, this.size.height * 0.50f),
            end = Offset(this.size.width - inset * 0.65f, this.size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}

private fun publisherAccentColor(name: String): Color {
    val palette = listOf(GoogleBlue, GoogleRed, GoogleGreen, GoogleYellow, PlayBookColors.PlayBookCyan)
    return palette[abs(name.hashCode()) % palette.size]
}

private fun launchGoogleVoiceSearch(context: Context) {
    val voiceIntent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launchedVoice = runCatching {
        context.startActivity(voiceIntent)
        true
    }.getOrDefault(false)
    if (!launchedVoice) {
        val searchIntent = Intent(SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(searchIntent) }
    }
}
