package com.lfa.bbplaybook.launcher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.text.Html
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

private val DiscoverBlue = Color(0xFF4285F4)
private val DiscoverRed = Color(0xFFEA4335)
private val DiscoverYellow = Color(0xFFFBBC05)
private val DiscoverGreen = Color(0xFF34A853)

internal data class DiscoverVisualCard(
    val id: String,
    val title: String,
    val summary: String,
    val imageUrl: String,
    val link: String,
    val publisher: String,
    val domain: String,
    val timeAgo: String
)

private data class PhotoFeedSource(
    val publisher: String,
    val domain: String,
    val rssUrl: String
)

private val DiscoverPhotoSources = listOf(
    PhotoFeedSource("BBC News Mundo", "bbc.com", "https://feeds.bbci.co.uk/mundo/rss.xml"),
    PhotoFeedSource("EL PAÍS", "elpais.com", "https://feeds.elpais.com/mrss-s/pages/ep/site/elpais.com/portada"),
    PhotoFeedSource("Infobae", "infobae.com", "https://www.infobae.com/arc/outboundfeeds/rss/"),
    PhotoFeedSource("France 24", "france24.com", "https://www.france24.com/es/rss"),
    PhotoFeedSource("Xataka", "xataka.com", "https://www.xataka.com/feedburner.xml")
)

internal object PlayBookDiscoverPhotoLoader {
    private const val PREFS_CACHE = "playbook_discover_visual_cache"
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val bitmapCache = object : LruCache<String, ImageBitmap>(42) {}

    fun getCachedBitmap(url: String): ImageBitmap? = synchronized(bitmapCache) {
        bitmapCache.get(url)
    }

    suspend fun loadBitmap(url: String): ImageBitmap? {
        if (url.isBlank()) return null
        getCachedBitmap(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 5000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", UA)
                }
                val bytes = try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { it.readBytes() }
                    } else {
                        null
                    }
                } finally {
                    conn.disconnect()
                } ?: return@runCatching null

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 960 || bounds.outHeight / sample > 640) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    ?.asImageBitmap()
                if (bmp != null) {
                    synchronized(bitmapCache) { bitmapCache.put(url, bmp) }
                }
                bmp
            }.getOrNull()
        }
    }

    suspend fun fetchVisualFeed(context: Context): List<DiscoverVisualCard> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
        val perSourceLists = coroutineScope {
            DiscoverPhotoSources.map { src ->
                async {
                    val xml = fetchText(src.rssUrl)
                    if (!xml.isNullOrBlank()) {
                        val parsed = parseFeedWithPhotos(xml, src)
                        if (parsed.isNotEmpty()) {
                            prefs.edit().putString("feed_${src.domain}", xml).apply()
                            return@async parsed
                        }
                    }
                    val cached = prefs.getString("feed_${src.domain}", null)
                    if (!cached.isNullOrBlank()) parseFeedWithPhotos(cached, src) else emptyList()
                }
            }.awaitAll()
        }

        // Interleave stories across publishers just like real Google Discover
        val interleaved = ArrayList<DiscoverVisualCard>(30)
        val maxLen = perSourceLists.maxOfOrNull { it.size } ?: 0
        val seenTitles = HashSet<String>()
        for (i in 0 until maxLen) {
            for (list in perSourceLists) {
                if (i < list.size) {
                    val item = list[i]
                    val key = item.title.lowercase(Locale.ROOT).take(48)
                    if (seenTitles.add(key)) {
                        interleaved += item
                    }
                }
                if (interleaved.size >= 28) break
            }
            if (interleaved.size >= 28) break
        }
        interleaved
    }

    private fun fetchText(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 5000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun parseFeedWithPhotos(xml: String, source: PhotoFeedSource): List<DiscoverVisualCard> {
        return runCatching {
            val itemRegex = Regex("<item[\\s>].*?</item>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val titleRegex = Regex("<title>(?:<!\\[CDATA\\[)?(.*?)(?:]]>)?</title>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val linkRegex = Regex("<link>(?:<!\\[CDATA\\[)?(https?://[^<\\]\\s]+)(?:]]>)?</link>", RegexOption.IGNORE_CASE)
            val pubRegex = Regex("<pubDate>(.*?)</pubDate>", RegexOption.IGNORE_CASE)
            val descRegex = Regex("<description>(?:<!\\[CDATA\\[)?(.*?)(?:]]>)?</description>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            val imgRegex = Regex("(?:url|src)=\"(https://[^\"]+\\.(?:jpg|jpeg|png|webp)[^\"]*)\"", RegexOption.IGNORE_CASE)

            val out = ArrayList<DiscoverVisualCard>(10)
            for (match in itemRegex.findAll(xml)) {
                if (out.size >= 8) break
                val block = match.value
                val rawImg = imgRegex.find(block)?.groupValues?.getOrNull(1) ?: continue
                if (rawImg.contains(".mp4", ignoreCase = true)) continue
                val hdImg = rawImg
                    .replace("&amp;", "&")
                    .replace("/ace/ws/240/", "/ace/ws/800/")

                val rawTitle = titleRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
                val cleanTitle = cleanHtmlText(rawTitle)
                val link = linkRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (cleanTitle.length < 14 || link.isBlank()) continue

                val rawDesc = descRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
                val cleanDesc = cleanHtmlText(rawDesc)
                    .takeIf { !it.equals(cleanTitle, ignoreCase = true) && it.length > 24 }
                    ?.take(170)
                    .orEmpty()
                val pubDate = pubRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()

                out += DiscoverVisualCard(
                    id = link,
                    title = cleanTitle,
                    summary = cleanDesc,
                    imageUrl = hdImg,
                    link = link,
                    publisher = source.publisher,
                    domain = source.domain,
                    timeAgo = relativeTimeEs(pubDate)
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    private fun cleanHtmlText(raw: String): String {
        if (raw.isBlank()) return ""
        return Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun relativeTimeEs(pubDate: String): String {
        if (pubDate.isBlank()) return "Hoy"
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz"
        )
        for (p in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("GMT")
                }.parse(pubDate.trim())
            }.getOrNull()
            if (parsed != null) {
                val mins = ((System.currentTimeMillis() - parsed.time) / 60_000L).coerceAtLeast(1L)
                return when {
                    mins < 60L -> "Hace ${mins} min"
                    mins < 1440L -> "Hace ${mins / 60L} h"
                    else -> "Hace ${mins / 1440L} d"
                }
            }
        }
        return "Hoy"
    }
}

@Composable
internal fun GoogleDiscoverDefaultFeedView(
    weather: GoogleWeatherInfo?,
    refreshNonce: Int,
    onSearchGoogle: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenUrl: (url: String, title: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var cards by remember { mutableStateOf<List<DiscoverVisualCard>>(emptyList()) }
    val likedIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(refreshNonce) {
        isLoading = true
        cards = PlayBookDiscoverPhotoLoader.fetchVisualFeed(context)
        isLoading = false
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth >= 700.dp
        val cols = if (isLandscape) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(cols),
            contentPadding = PaddingValues(bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // HERO HEADER: Authentic Android Google Discover Search + Weather + 4 Colorful Action Pills
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp)
                ) {
                    // Weather chip + Big 4-color Google Wordmark + Google.com live link
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (weather != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF171E29))
                                    .border(1.dp, Color(0xFF2B3648), RoundedCornerShape(18.dp))
                                    .clickable {
                                        onOpenUrl("https://www.google.com/search?q=clima+hoy&hl=es-419", "Google Clima")
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = null,
                                    tint = DiscoverYellow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${weather.tempFahrenheit} · ${weather.location.substringBefore(",")}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PlayBookColors.TextBright
                                )
                            }
                        }

                        // Iconic 4-Color "Google" Wordmark
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = DiscoverBlue)) { append("G") }
                                withStyle(SpanStyle(color = DiscoverRed)) { append("o") }
                                withStyle(SpanStyle(color = DiscoverYellow)) { append("o") }
                                withStyle(SpanStyle(color = DiscoverBlue)) { append("g") }
                                withStyle(SpanStyle(color = DiscoverGreen)) { append("l") }
                                withStyle(SpanStyle(color = DiscoverRed)) { append("e") }
                            },
                            fontSize = if (isLandscape) 34.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            modifier = Modifier.align(Alignment.Center)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF171E29))
                                .border(1.dp, DiscoverBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                .clickable {
                                    onOpenUrl("https://www.google.com/?hl=es-419", "Google")
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                tint = DiscoverBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Google.com",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PlayBookColors.TextBright
                            )
                        }
                    }

                    // Large Rounded Google Discover Search Pill (Search + Voice Mic + Google Lens)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth(if (isLandscape) 0.76f else 0.96f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(Color(0xFF1E2532))
                            .border(1.dp, Color(0xFF364256), RoundedCornerShape(25.dp))
                            .padding(horizontal = 18.dp)
                    ) {
                        GoogleGLogoCanvas(size = 22.dp)
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Buscar en Google...",
                                    fontSize = 15.sp,
                                    color = PlayBookColors.TextSilver
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = PlayBookColors.TextBright
                                ),
                                cursorBrush = SolidColor(DiscoverBlue),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onSearchGoogle(query)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Limpiar",
                                tint = PlayBookColors.TextSilver,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { query = "" }
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Voz de Google",
                            tint = DiscoverBlue,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable(onClick = onVoiceSearch)
                        )
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Google Lens",
                            tint = DiscoverYellow,
                            modifier = Modifier
                                .size(21.dp)
                                .clickable { launchGoogleLensOrFallback(context, onOpenUrl) }
                        )
                    }

                    // 4 Signature Colorful Android Google Discover Quick Pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiscoverActionPill(
                            icon = Icons.Filled.Search,
                            label = "Tendencias",
                            tint = DiscoverYellow,
                            bg = Color(0x29FBBC05),
                            onClick = {
                                onOpenUrl("https://trends.google.com/trending?geo=US&hl=es-419", "Tendencias de Google")
                            }
                        )
                        DiscoverActionPill(
                            icon = Icons.Filled.Translate,
                            label = "Traducir",
                            tint = DiscoverBlue,
                            bg = Color(0x294285F4),
                            onClick = {
                                onOpenUrl("https://translate.google.com/?hl=es", "Google Traductor")
                            }
                        )
                        DiscoverActionPill(
                            icon = Icons.Filled.TrendingUp,
                            label = "Finanzas",
                            tint = DiscoverGreen,
                            bg = Color(0x2934A853),
                            onClick = {
                                onOpenUrl("https://www.google.com/finance/?hl=es-419", "Google Finanzas")
                            }
                        )
                        DiscoverActionPill(
                            icon = Icons.Filled.Newspaper,
                            label = "Noticias Web",
                            tint = DiscoverRed,
                            bg = Color(0x29EA4335),
                            onClick = {
                                onOpenUrl("https://news.google.com/?hl=es-419&gl=US&ceid=US:es-419", "Google Noticias")
                            }
                        )
                    }

                    if (isLoading) {
                        LinearProgressIndicator(
                            color = DiscoverBlue,
                            trackColor = Color(0xFF1B222E),
                            modifier = Modifier
                                .fillMaxWidth(0.5f)
                                .height(2.dp)
                        )
                    }
                }
            }

            // VISUAL GOOGLE DISCOVER CARDS WITH REAL 16:9 HD PHOTOS
            items(
                items = cards,
                key = { it.id }
            ) { item ->
                val isLiked = item.id in likedIds
                DiscoverVisualPhotoCard(
                    card = item,
                    isLiked = isLiked,
                    onToggleLike = {
                        if (isLiked) likedIds.remove(item.id) else likedIds.add(item.id)
                    },
                    onShare = { shareArticleLink(context, item) },
                    onClick = { onOpenUrl(item.link, item.publisher) }
                )
            }
        }
    }
}

@Composable
private fun DiscoverActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = PlayBookColors.TextBright
        )
    }
}

@Composable
private fun DiscoverVisualPhotoCard(
    card: DiscoverVisualCard,
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onShare: () -> Unit,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    var bitmap by remember(card.imageUrl) {
        mutableStateOf(PlayBookDiscoverPhotoLoader.getCachedBitmap(card.imageUrl))
    }
    val accent = remember(card.publisher) {
        val colors = listOf(DiscoverBlue, DiscoverRed, DiscoverGreen, DiscoverYellow)
        colors[abs(card.publisher.hashCode()) % colors.size]
    }

    LaunchedEffect(card.imageUrl) {
        if (bitmap == null) {
            bitmap = PlayBookDiscoverPhotoLoader.loadBitmap(card.imageUrl)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF181E29))
            .border(1.dp, Color(0xFF283244), shape)
            .clickable(onClick = onClick)
    ) {
        // Full-bleed 16:9 Discover News Photograph
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF1F2A3A),
                            accent.copy(alpha = 0.22f),
                            Color(0xFF131924)
                        )
                    )
                )
        ) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    GoogleGLogoCanvas(size = 24.dp)
                    Text(
                        text = card.publisher,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PlayBookColors.TextSilver
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = card.title,
                fontSize = 16.5.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = PlayBookColors.TextBright,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (card.summary.isNotBlank()) {
                Text(
                    text = card.summary,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = PlayBookColors.TextSilver,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Authentic Google Discover Card Footer: Publisher badge + name + time | Heart + Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.26f))
                            .border(0.8.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = card.publisher.firstOrNull()?.uppercase() ?: "G",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "${card.publisher} · ${card.timeAgo}",
                        fontSize = 12.sp,
                        color = PlayBookColors.TextSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Me gusta",
                        tint = if (isLiked) DiscoverRed else PlayBookColors.TextSilver,
                        modifier = Modifier
                            .size(19.dp)
                            .clickable(onClick = onToggleLike)
                    )
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Compartir",
                        tint = PlayBookColors.TextSilver,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onShare)
                    )
                }
            }
        }
    }
}

private fun launchGoogleLensOrFallback(
    context: Context,
    onOpenUrl: (String, String) -> Unit
) {
    val lensIntent = Intent(Intent.ACTION_VIEW).apply {
        setPackage("com.google.android.googlequicksearchbox")
        data = android.net.Uri.parse("googleapp://lens")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(lensIntent)
        true
    }.getOrDefault(false)
    if (!opened) {
        onOpenUrl("https://images.google.com/?hl=es-419", "Google Imágenes")
    }
}

private fun shareArticleLink(context: Context, card: DiscoverVisualCard) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, card.title)
            putExtra(Intent.EXTRA_TEXT, "${card.title}\n${card.link}")
        }
        val chooser = Intent.createChooser(send, "Compartir noticia").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
