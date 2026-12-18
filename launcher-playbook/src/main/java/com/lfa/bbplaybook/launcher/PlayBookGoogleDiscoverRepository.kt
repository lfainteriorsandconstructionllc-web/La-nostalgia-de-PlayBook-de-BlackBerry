package com.lfa.bbplaybook.launcher

import android.content.Context
import android.text.Html
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

internal enum class GoogleDiscoverTopic(
    val label: String,
    val feedPath: String
) {
    FOR_YOU("Para ti", "https://news.google.com/rss?hl=es-419&gl=US&ceid=US:es-419"),
    US("EE. UU.", "https://news.google.com/rss/headlines/section/topic/NATION?hl=es-419&gl=US&ceid=US:es-419"),
    WORLD("Mundo", "https://news.google.com/rss/headlines/section/topic/WORLD?hl=es-419&gl=US&ceid=US:es-419"),
    BUSINESS("Negocios", "https://news.google.com/rss/headlines/section/topic/BUSINESS?hl=es-419&gl=US&ceid=US:es-419"),
    TECH("Tecnología", "https://news.google.com/rss/headlines/section/topic/TECHNOLOGY?hl=es-419&gl=US&ceid=US:es-419"),
    SPORTS("Deportes", "https://news.google.com/rss/headlines/section/topic/SPORTS?hl=es-419&gl=US&ceid=US:es-419"),
    SCIENCE_HEALTH("Salud y Ciencia", "https://news.google.com/rss/headlines/section/topic/HEALTH?hl=es-419&gl=US&ceid=US:es-419")
}

internal data class GoogleNewsArticle(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceDomain: String,
    val link: String,
    val relativeTime: String,
    val relatedHeadlines: List<String>
)

internal data class GoogleWeatherInfo(
    val location: String,
    val tempFahrenheit: String,
    val tempCelsius: String,
    val condition: String,
    val humidity: String,
    val wind: String
)

internal data class GoogleMarketQuote(
    val symbol: String,
    val label: String,
    val valueText: String,
    val changePercent: Double?
)

internal data class GoogleSnapshotInfo(
    val weather: GoogleWeatherInfo,
    val markets: List<GoogleMarketQuote>,
    val updatedAtLabel: String
)

internal object PlayBookGoogleDiscoverRepository {
    private const val PREFS_NAME = "playbook_google_discover_cache"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    suspend fun fetchNews(
        context: Context,
        topic: GoogleDiscoverTopic,
        customQuery: String? = null
    ): List<GoogleNewsArticle> = withContext(Dispatchers.IO) {
        val cleanQuery = customQuery?.trim()?.takeIf { it.isNotEmpty() }
        val url = if (cleanQuery != null) {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            "https://news.google.com/rss/search?q=$encoded&hl=es-419&gl=US&ceid=US:es-419"
        } else {
            topic.feedPath
        }
        val cacheKey = "rss_${cleanQuery ?: topic.name}"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val liveXml = httpGet(url)
        if (!liveXml.isNullOrBlank()) {
            val parsed = parseRssXml(liveXml)
            if (parsed.isNotEmpty()) {
                prefs.edit().putString(cacheKey, liveXml).apply()
                return@withContext parsed
            }
        }

        val cachedXml = prefs.getString(cacheKey, null)
        if (!cachedXml.isNullOrBlank()) {
            val cachedParsed = parseRssXml(cachedXml)
            if (cachedParsed.isNotEmpty()) return@withContext cachedParsed
        }

        fallbackArticles(topic)
    }

    suspend fun fetchSnapshotInfo(context: Context): GoogleSnapshotInfo = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        coroutineScope {
            val weatherDeferred = async { fetchLiveWeather(prefs) }
            val marketsDeferred = async { fetchLiveMarkets(prefs) }
            val nowLabel = SimpleDateFormat("h:mm a", Locale("es", "US")).format(System.currentTimeMillis())
            GoogleSnapshotInfo(
                weather = weatherDeferred.await(),
                markets = marketsDeferred.await(),
                updatedAtLabel = nowLabel
            )
        }
    }

    private fun fetchLiveWeather(prefs: android.content.SharedPreferences): GoogleWeatherInfo {
        val raw = httpGet(
            urlString = "https://wttr.in/?format=%l|%t|%C|%h|%w&u&lang=es",
            timeoutMs = 4500,
            userAgent = "curl/8.4.0"
        )
        if (!raw.isNullOrBlank() && !raw.trimStart().startsWith("<") && raw.count { it == '|' } >= 4) {
            val parts = raw.trim().split("|")
            if (parts.size >= 5) {
                val loc = parts[0].split(",").take(2).joinToString(", ").trim().ifBlank { "Ubicación local" }
                val fRaw = parts[1].trim().replace("+", "")
                val fNum = fRaw.filter { it.isDigit() || it == '-' }.toIntOrNull()
                val fText = if (fNum != null) "${fNum}°F" else fRaw.ifBlank { "68°F" }
                val cText = if (fNum != null) "${((fNum - 32) * 5.0 / 9.0).roundToInt()}°C" else "20°C"
                val cond = translateWeatherCondition(parts[2].trim())
                val hum = parts[3].trim().ifBlank { "55%" }
                val windDigits = Regex("[0-9]+\\s*(mph|km/h)", RegexOption.IGNORE_CASE)
                    .find(parts[4])?.value ?: "5 mph"
                prefs.edit().putString("weather_v2", "$loc|$fText|$cText|$cond|$hum|$windDigits").apply()
                return GoogleWeatherInfo(loc, fText, cText, cond, hum, windDigits)
            }
        }
        val cached = prefs.getString("weather_v2", null)
            ?.takeIf { !it.contains("<") }
            ?.split("|")
        if (cached != null && cached.size >= 6) {
            return GoogleWeatherInfo(cached[0], cached[1], cached[2], cached[3], cached[4], cached[5])
        }
        return GoogleWeatherInfo(
            location = "Estados Unidos",
            tempFahrenheit = "68°F",
            tempCelsius = "20°C",
            condition = "Despejado",
            humidity = "54%",
            wind = "5 mph"
        )
    }

    private fun fetchLiveMarkets(prefs: android.content.SharedPreferences): List<GoogleMarketQuote> {
        val quotes = mutableListOf<GoogleMarketQuote>()
        val cryptoJson = httpGet(
            "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum&vs_currencies=usd&include_24hr_change=true",
            timeoutMs = 4500
        )
        if (!cryptoJson.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(cryptoJson)
                root.optJSONObject("bitcoin")?.let { btc ->
                    val usd = btc.optDouble("usd", 0.0)
                    val chg = btc.optDouble("usd_24h_change", 0.0)
                    if (usd > 0) {
                        quotes += GoogleMarketQuote(
                            symbol = "BTC/USD",
                            label = "Bitcoin",
                            valueText = "$" + String.format(Locale.US, "%,.0f", usd),
                            changePercent = chg
                        )
                    }
                }
                root.optJSONObject("ethereum")?.let { eth ->
                    val usd = eth.optDouble("usd", 0.0)
                    val chg = eth.optDouble("usd_24h_change", 0.0)
                    if (usd > 0) {
                        quotes += GoogleMarketQuote(
                            symbol = "ETH/USD",
                            label = "Ethereum",
                            valueText = "$" + String.format(Locale.US, "%,.0f", usd),
                            changePercent = chg
                        )
                    }
                }
            }
        }

        val fxJson = httpGet("https://api.frankfurter.app/latest?from=USD&to=EUR,MXN", timeoutMs = 4500)
        if (!fxJson.isNullOrBlank()) {
            runCatching {
                val rates = JSONObject(fxJson).optJSONObject("rates")
                val eur = rates?.optDouble("EUR", 0.0) ?: 0.0
                val mxn = rates?.optDouble("MXN", 0.0) ?: 0.0
                if (eur > 0.0) {
                    quotes += GoogleMarketQuote(
                        symbol = "EUR/USD",
                        label = "Euro",
                        valueText = String.format(Locale.US, "%.3f", 1.0 / eur),
                        changePercent = null
                    )
                }
                if (mxn > 0.0) {
                    quotes += GoogleMarketQuote(
                        symbol = "USD/MXN",
                        label = "Peso MX",
                        valueText = String.format(Locale.US, "%.2f", mxn),
                        changePercent = null
                    )
                }
            }
        }

        if (quotes.isNotEmpty()) {
            val serialized = quotes.joinToString("\n") {
                "${it.symbol}|${it.label}|${it.valueText}|${it.changePercent ?: ""}"
            }
            prefs.edit().putString("markets_v1", serialized).apply()
            return quotes
        }

        val cached = prefs.getString("markets_v1", null)
            ?.lines()
            ?.mapNotNull { line ->
                val p = line.split("|")
                if (p.size >= 4) {
                    GoogleMarketQuote(p[0], p[1], p[2], p[3].toDoubleOrNull())
                } else {
                    null
                }
            }
            .orEmpty()
        if (cached.isNotEmpty()) return cached

        return listOf(
            GoogleMarketQuote("BTC/USD", "Bitcoin", "$46,109", 6.8),
            GoogleMarketQuote("ETH/USD", "Ethereum", "$1,487", 11.8),
            GoogleMarketQuote("EUR/USD", "Euro", "1.071", null),
            GoogleMarketQuote("USD/MXN", "Peso MX", "19.86", null)
        )
    }

    private fun httpGet(
        urlString: String,
        timeoutMs: Int = 5500,
        userAgent: String = USER_AGENT
    ): String? {
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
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
    }

    private fun parseRssXml(xml: String): List<GoogleNewsArticle> {
        return runCatching {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            val articles = ArrayList<GoogleNewsArticle>(24)
            var insideItem = false
            var rawTitle = ""
            var link = ""
            var guid = ""
            var pubDate = ""
            var description = ""
            var sourceName = ""
            var sourceUrl = ""

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT && articles.size < 26) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name) {
                            "item" -> {
                                insideItem = true
                                rawTitle = ""
                                link = ""
                                guid = ""
                                pubDate = ""
                                description = ""
                                sourceName = ""
                                sourceUrl = ""
                            }
                            "title" -> if (insideItem) rawTitle = parser.nextText().trim()
                            "link" -> if (insideItem) link = parser.nextText().trim()
                            "guid" -> if (insideItem) guid = parser.nextText().trim()
                            "pubDate" -> if (insideItem) pubDate = parser.nextText().trim()
                            "description" -> if (insideItem) description = parser.nextText().trim()
                            "source" -> if (insideItem) {
                                sourceUrl = parser.getAttributeValue(null, "url").orEmpty()
                                sourceName = parser.nextText().trim()
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name == "item" && insideItem) {
                            insideItem = false
                            if (rawTitle.isNotBlank() && link.isNotBlank()) {
                                val (cleanHeadline, fallbackSource) = splitHeadlineAndSource(rawTitle, sourceName)
                                val publisher = sourceName.ifBlank { fallbackSource }.ifBlank { "Google Noticias" }
                                val domain = extractDomain(sourceUrl)
                                val related = extractRelatedHeadlines(description, cleanHeadline)
                                articles += GoogleNewsArticle(
                                    id = guid.ifBlank { link },
                                    title = cleanHeadline,
                                    sourceName = publisher,
                                    sourceDomain = domain,
                                    link = link,
                                    relativeTime = formatPubDateRelative(pubDate),
                                    relatedHeadlines = related
                                )
                            }
                        }
                    }
                }
                event = parser.next()
            }
            articles
        }.getOrDefault(emptyList())
    }

    private fun splitHeadlineAndSource(rawTitle: String, explicitSource: String): Pair<String, String> {
        if (explicitSource.isNotBlank()) {
            val suffix = " - $explicitSource"
            if (rawTitle.endsWith(suffix, ignoreCase = true)) {
                return rawTitle.dropLast(suffix.length).trim() to explicitSource
            }
        }
        val lastDash = rawTitle.lastIndexOf(" - ")
        if (lastDash > 24 && lastDash < rawTitle.length - 2) {
            val titlePart = rawTitle.substring(0, lastDash).trim()
            val srcPart = rawTitle.substring(lastDash + 3).trim()
            return titlePart to srcPart
        }
        return rawTitle to explicitSource
    }

    private fun extractDomain(url: String): String {
        if (url.isBlank()) return ""
        return runCatching {
            URL(url).host.removePrefix("www.")
        }.getOrDefault("")
    }

    private fun extractRelatedHeadlines(descriptionHtml: String, primaryHeadline: String): List<String> {
        if (descriptionHtml.isBlank()) return emptyList()
        val anchorRegex = Regex("<a[^>]*>(.*?)</a>", RegexOption.IGNORE_CASE)
        return anchorRegex.findAll(descriptionHtml)
            .map { match ->
                Html.fromHtml(match.groupValues[1], Html.FROM_HTML_MODE_LEGACY)
                    .toString()
                    .trim()
            }
            .filter { it.length > 20 && !it.equals(primaryHeadline, ignoreCase = true) }
            .distinct()
            .take(3)
            .toList()
    }

    private fun formatPubDateRelative(pubDate: String): String {
        if (pubDate.isBlank()) return "Hoy"
        return runCatching {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT")
            }
            val parsed = fmt.parse(pubDate) ?: return "Hoy"
            val diffMin = ((System.currentTimeMillis() - parsed.time) / 60_000L).coerceAtLeast(1L)
            when {
                diffMin < 60L -> "Hace ${diffMin} min"
                diffMin < 1440L -> "Hace ${diffMin / 60L} h"
                else -> "Hace ${diffMin / 1440L} d"
            }
        }.getOrDefault("Hoy")
    }

    private fun translateWeatherCondition(raw: String): String {
        val low = raw.lowercase(Locale.ROOT)
        return when {
            low.contains("sunny") || low.contains("clear") -> "Soleado y despejado"
            low.contains("partly") -> "Parcialmente nublado"
            low.contains("cloud") || low.contains("overcast") -> "Nublado"
            low.contains("rain") || low.contains("shower") || low.contains("drizzle") -> "Lluvia ligera"
            low.contains("snow") -> "Nieve"
            low.contains("storm") || low.contains("thunder") -> "Tormenta"
            raw.isNotBlank() -> raw.replaceFirstChar { it.titlecase(Locale.getDefault()) }
            else -> "Despejado"
        }
    }

    private fun fallbackArticles(topic: GoogleDiscoverTopic): List<GoogleNewsArticle> = listOf(
        GoogleNewsArticle(
            id = "fallback_1_${topic.name}",
            title = "Abre Google Noticias en vivo o pulsa Actualizar para cargar los titulares más recientes de ${topic.label}",
            sourceName = "Google Noticias",
            sourceDomain = "news.google.com",
            link = "https://news.google.com/?hl=es-419&gl=US&ceid=US:es-419",
            relativeTime = "En directo",
            relatedHeadlines = listOf(
                "Cobertura verificada en tiempo real de medios internacionales y locales",
                "Toca cualquier tarjeta para leer la noticia completa en el visor integrado"
            )
        )
    )
}
