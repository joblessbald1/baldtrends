package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.model.AiSourceRef
import com.example.data.model.ClaimClassification
import com.example.data.model.CountryOption
import com.example.data.model.CrossPlatformMatch
import com.example.data.model.CrossPlatformTopicReport
import com.example.data.model.DataVerification
import com.example.data.model.NewsSection
import com.example.data.model.NewsStory
import com.example.data.model.PersonProfile
import com.example.data.model.PlatformFeed
import com.example.data.model.SourceHealth
import com.example.data.model.TrendCategory
import com.example.data.model.TrendItem
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "LiveTrendsRepo"
private const val USER_AGENT = "android:com.aistudio.baldtrends.kqzmvp:v1.0 (by /u/BaldToaster)"
private const val FEED_CACHE_TTL_MS = 5 * 60_000L
private const val WIKI_CACHE_TTL_MS = 15 * 60_000L

private data class CacheEntry<T>(val data: T, val storedAtMs: Long)

data class SearchSuggestionResult(
    val didYouMean: String? = null,
    val suggestions: List<String> = emptyList()
)

class LiveTrendsRepository {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val trendsCache = ConcurrentHashMap<String, CacheEntry<List<TrendItem>>>()
    private val newsCache = ConcurrentHashMap<String, CacheEntry<List<NewsStory>>>()
    private val wikiCache = ConcurrentHashMap<String, CacheEntry<PersonProfile>>()

    @Volatile
    private var activeLanguage: AppLanguage = AppLanguage.EN

    fun setLanguage(language: AppLanguage) {
        if (activeLanguage != language) {
            activeLanguage = language
            trendsCache.clear()
            newsCache.clear()
            wikiCache.clear()
        }
    }

    private fun newsLocaleParams(countryCode: String, lang: AppLanguage): String {
        return if (lang == AppLanguage.EN) {
            val geo = if (countryCode.equals("WW", true)) "US" else countryCode.uppercase(Locale.US)
            "hl=en-US&gl=$geo&ceid=$geo:en"
        } else {
            "hl=${lang.googleNewsHl}&gl=${lang.googleNewsGeo}&ceid=${lang.googleNewsCeid}"
        }
    }

    private fun wikiBaseUrl(lang: AppLanguage): String = "https://${lang.wikiSubdomain}.wikipedia.org"

    private fun shouldForceCheck(countryCode: String, lang: AppLanguage): Boolean {
        if (lang != AppLanguage.EN) return true
        return countryCode.uppercase(Locale.US) !in setOf("US", "GB", "CA", "AU", "SG", "WW")
    }

    private val _sourceHealth = MutableStateFlow(
        listOf(
            SourceHealth("Google Trends RSS", "Officially Verified RSS", "IDLE", detail = "Awaiting first sync"),
            SourceHealth("Google News RSS", "Public News RSS", "IDLE", detail = "Awaiting first sync"),
            SourceHealth("Hacker News API", "Public JSON API", "IDLE", detail = "Awaiting first sync"),
            SourceHealth("Reddit Public JSON", "Public JSON Feed", "IDLE", detail = "Awaiting first sync"),
            SourceHealth("Wikipedia REST API", "Public JSON API", "IDLE", detail = "Ready for Who Is This? & Trend Detail"),
            SourceHealth("YouTube Data API v3", "Developer-Managed Key", "API_KEY_NEEDED", detail = "Developer-managed YOUTUBE_API_KEY enables official rankings. Showing news-inferred YouTube trends."),
            SourceHealth("Instagram / TikTok / X / FB", "Restricted Platforms", "API_KEY_NEEDED", detail = "No unrestricted public trend API. Transparently labeled Inferred from News."),
            SourceHealth("Twitch / Pinterest / Snapchat / Discord / LinkedIn / Spotify", "Restricted / OAuth", "API_KEY_NEEDED", detail = "Official APIs require developer credentials. Showing live public news-inferred coverage.")
        )
    )
    val sourceHealth: StateFlow<List<SourceHealth>> = _sourceHealth.asStateFlow()

    val trendingSubreddits = listOf(
        "popular", "OutOfTheLoop", "memes", "gaming", "technology",
        "worldnews", "news", "movies", "Music", "AskReddit",
        "india", "dubai", "unitedkingdom", "japan", "todayilearned"
    )

    private fun updateHealth(entry: SourceHealth) {
        _sourceHealth.value = _sourceHealth.value.map {
            if (it.name == entry.name) entry else it
        }
    }

    private fun recordCount(healthName: String, count: Int, detail: String? = null) {
        _sourceHealth.value = _sourceHealth.value.map {
            if (it.name == healthName && it.status == "LIVE") {
                it.copy(itemCount = count, detail = detail ?: "$count live items retrieved")
            } else it
        }
    }

    private fun fetchString(url: String, healthName: String? = null, endpointType: String = "HTTP"): String? {
        val start = System.currentTimeMillis()
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json, application/xml, text/xml, */*")
                .build()
            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                if (!response.isSuccessful) {
                    val code = response.code
                    Log.w(TAG, "HTTP $code for $url")
                    healthName?.let {
                        updateHealth(
                            SourceHealth(
                                name = it,
                                endpointType = endpointType,
                                status = if (code == 403 || code == 429) "DEGRADED" else "ERROR",
                                httpCode = code,
                                latencyMs = latency,
                                itemCount = 0,
                                detail = if (code == 429) "Rate limited (HTTP 429)" else "HTTP $code returned",
                                lastCheckedMillis = System.currentTimeMillis()
                            )
                        )
                    }
                    null
                } else {
                    val body = response.body?.string()
                    healthName?.let {
                        updateHealth(
                            SourceHealth(
                                name = it,
                                endpointType = endpointType,
                                status = "LIVE",
                                httpCode = response.code,
                                latencyMs = latency,
                                itemCount = 0,
                                detail = "Connected",
                                lastCheckedMillis = System.currentTimeMillis()
                            )
                        )
                    }
                    body
                }
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            Log.e(TAG, "Network error for $url", e)
            healthName?.let {
                updateHealth(
                    SourceHealth(
                        name = it,
                        endpointType = endpointType,
                        status = "ERROR",
                        httpCode = 0,
                        latencyMs = latency,
                        itemCount = 0,
                        detail = e.localizedMessage ?: "Connection failed",
                        lastCheckedMillis = System.currentTimeMillis()
                    )
                )
            }
            null
        }
    }

    private fun dedupeTrends(items: List<TrendItem>): List<TrendItem> =
        items.distinctBy {
            it.title.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"), "").take(60)
        }

    suspend fun fetchGoogleTrends(
        countryCode: String,
        forceRefresh: Boolean = false,
        language: AppLanguage = activeLanguage
    ): List<TrendItem> =
        withContext(Dispatchers.IO) {
            val geo = if (countryCode.equals("WW", true)) "US" else countryCode.uppercase(Locale.US)
            val cacheKey = "gt_${geo}_${language.code}"
            if (!forceRefresh) {
                trendsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
                    return@withContext it.data
                }
            }
            val xml = fetchString("https://trends.google.com/trending/rss?geo=$geo", "Google Trends RSS", "Officially Verified RSS")
                ?: return@withContext emptyList()
            val rawItems = dedupeTrends(parseGoogleTrendsRss(xml, if (countryCode.equals("WW", true)) "WW" else geo))
            val items = LiveTranslator.translateTrends(rawItems, language, forceCheck = shouldForceCheck(geo, language))
            if (items.isNotEmpty()) trendsCache[cacheKey] = CacheEntry(items, System.currentTimeMillis())
            recordCount("Google Trends RSS", items.size, "${items.size} trends ($geo · ${language.code.uppercase(Locale.US)})")
            items
        }

    suspend fun fetchCountryHeadlines(
        countryCode: String,
        forceRefresh: Boolean = false,
        language: AppLanguage = activeLanguage
    ): List<NewsStory> =
        withContext(Dispatchers.IO) {
            val geo = if (countryCode.equals("WW", true)) "US" else countryCode.uppercase(Locale.US)
            val cacheKey = "gn_${geo}_${language.code}"
            if (!forceRefresh) {
                newsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
                    return@withContext it.data
                }
            }
            val params = newsLocaleParams(geo, language)
            val xml = fetchString("https://news.google.com/rss?$params", "Google News RSS", "Public News RSS")
                ?: return@withContext emptyList()
            val rawStories = parseGoogleNewsRss(xml, NewsSection.GLOBAL, geo)
                .distinctBy { it.title.lowercase(Locale.ROOT).take(55) }
            val stories = LiveTranslator.translateNews(rawStories, language, forceCheck = shouldForceCheck(geo, language))
            if (stories.isNotEmpty()) newsCache[cacheKey] = CacheEntry(stories, System.currentTimeMillis())
            recordCount("Google News RSS", stories.size, "${stories.size} live headlines (${language.code.uppercase(Locale.US)})")
            stories
        }

    suspend fun fetchNewsSection(
        section: NewsSection,
        countryCode: String,
        forceRefresh: Boolean = false,
        language: AppLanguage = activeLanguage
    ): List<NewsStory> =
        withContext(Dispatchers.IO) {
            val geo = if (countryCode.equals("WW", true)) "US" else countryCode.uppercase(Locale.US)
            val cacheKey = "sec_${section.name}_${geo}_${language.code}"
            if (!forceRefresh) {
                newsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
                    return@withContext it.data
                }
            }
            val params = newsLocaleParams(geo, language)
            val url = if (language == AppLanguage.EN) {
                val q = URLEncoder.encode(section.query, "UTF-8")
                "https://news.google.com/rss/search?q=$q&$params"
            } else {
                when (section) {
                    NewsSection.BREAKING -> "https://news.google.com/rss?$params"
                    NewsSection.GLOBAL -> "https://news.google.com/rss/headlines/section/topic/WORLD?$params"
                    NewsSection.TECH -> "https://news.google.com/rss/headlines/section/topic/TECHNOLOGY?$params"
                    NewsSection.SPORTS -> "https://news.google.com/rss/headlines/section/topic/SPORTS?$params"
                    NewsSection.ENTERTAINMENT, NewsSection.VIRAL -> "https://news.google.com/rss/headlines/section/topic/ENTERTAINMENT?$params"
                    NewsSection.PERSONALITIES -> "https://news.google.com/rss/headlines/section/topic/NATION?$params"
                    NewsSection.DEVELOPMENTS -> "https://news.google.com/rss/headlines/section/topic/BUSINESS?$params"
                }
            }
            val xml = fetchString(url) ?: fetchString("https://news.google.com/rss?$params")
                ?: return@withContext emptyList()
            val rawList = parseGoogleNewsRss(xml, section, geo)
                .distinctBy { it.title.lowercase(Locale.ROOT).take(55) }
                .take(22)
            val list = LiveTranslator.translateNews(rawList, language, forceCheck = shouldForceCheck(geo, language))
            if (list.isNotEmpty()) newsCache[cacheKey] = CacheEntry(list, System.currentTimeMillis())
            list
        }

    suspend fun fetchHackerNewsTop(
        limit: Int = 14,
        forceRefresh: Boolean = false,
        language: AppLanguage = activeLanguage
    ): List<TrendItem> =
        withContext(Dispatchers.IO) {
            val cacheKey = "hn_${limit}_${language.code}"
            if (!forceRefresh) {
                trendsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
                    return@withContext it.data
                }
            }
            val idsJson = fetchString("https://hacker-news.firebaseio.com/v0/topstories.json", "Hacker News API", "Public JSON API")
                ?: return@withContext emptyList()
            val idsArray = try { JSONArray(idsJson) } catch (_: Exception) { return@withContext emptyList() }
            val topIds = (0 until minOf(limit, idsArray.length())).mapNotNull {
                idsArray.optInt(it, -1).takeIf { id -> id > 0 }
            }
            val rawItems = coroutineScope {
                topIds.map { id ->
                    async {
                        val raw = fetchString("https://hacker-news.firebaseio.com/v0/item/$id.json") ?: return@async null
                        parseHackerNewsItem(raw)
                    }
                }.awaitAll().filterNotNull()
            }
            val items = LiveTranslator.translateTrends(rawItems, language)
            if (items.isNotEmpty()) trendsCache[cacheKey] = CacheEntry(items, System.currentTimeMillis())
            recordCount("Hacker News API", items.size, "${items.size} top tech stories (${language.code.uppercase(Locale.US)})")
            items
        }

    suspend fun fetchRedditSubreddit(
        subreddit: String,
        category: TrendCategory,
        platformFeed: PlatformFeed? = PlatformFeed.REDDIT,
        countryLabel: String = "WW",
        limit: Int = 18,
        updateHealthFlag: Boolean = false,
        forceRefresh: Boolean = false,
        language: AppLanguage = activeLanguage
    ): List<TrendItem> = withContext(Dispatchers.IO) {
        val cleanSub = subreddit.removePrefix("r/").trim().ifEmpty { "popular" }
        val cacheKey = "rd_${cleanSub}_${limit}_${language.code}"
        if (!forceRefresh) {
            trendsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
                return@withContext it.data
            }
        }
        val url = "https://www.reddit.com/r/$cleanSub/hot.json?limit=$limit&raw_json=1"
        val raw = fetchString(url, if (updateHealthFlag) "Reddit Public JSON" else null, "Public JSON Feed")
            ?: return@withContext emptyList()
        val rawItems = dedupeTrends(parseRedditJson(raw, cleanSub, category, platformFeed, countryLabel))
        val forceSub = shouldForceCheck(countryLabel, language) ||
            cleanSub.lowercase(Locale.ROOT) in setOf("india", "japan", "korea", "brasil", "de", "france", "dubai")
        val items = LiveTranslator.translateTrends(rawItems, language, forceCheck = forceSub)
        if (items.isNotEmpty()) trendsCache[cacheKey] = CacheEntry(items, System.currentTimeMillis())
        if (updateHealthFlag) recordCount("Reddit Public JSON", items.size, "${items.size} posts from r/$cleanSub (${language.code.uppercase(Locale.US)})")
        items
    }

    suspend fun fetchPlatformFeed(
        platform: PlatformFeed,
        countryCode: String,
        subcategory: String = "All",
        searchQuery: String = "",
        customSubreddit: String = "",
        forceRefresh: Boolean = false,
        language: AppLanguage = activeLanguage
    ): List<TrendItem> = withContext(Dispatchers.IO) {
        val country = CountryOption.byCode(countryCode)
        val geo = country.googleGeo
        val countryName = if (country.code == "WW") "" else country.name
        val subPart = if (subcategory == "All") "" else subcategory
        val userQuery = searchQuery.trim()
        val cacheKey = "pf_${platform.name}_${country.code}_${subPart}_${userQuery}_${customSubreddit}_${language.code}"
        if (!forceRefresh) {
            trendsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
                return@withContext it.data
            }
        }

        val items = when (platform) {
            PlatformFeed.GOOGLE_SEARCH -> {
                if (userQuery.isBlank() && (subcategory == "All" || subcategory == "Top Searches")) {
                    fetchGoogleTrends(country.code, forceRefresh, language).map {
                        it.copy(platformFeed = PlatformFeed.GOOGLE_SEARCH, subcategory = subcategory)
                    }
                } else {
                    val q = listOf("trending", subPart, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                    fetchNewsAsTrends(q, "Google News / Search", TrendCategory.WORLDWIDE, PlatformFeed.GOOGLE_SEARCH, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
                }
            }
            PlatformFeed.REDDIT -> {
                val targetSub = when {
                    customSubreddit.isNotBlank() -> customSubreddit
                    subcategory == "Memes" -> "memes"
                    subcategory == "Controversies" -> "OutOfTheLoop"
                    subcategory == "Interesting" -> "todayilearned"
                    subcategory == "Country" -> country.localSubreddit
                    else -> if (country.code == "WW") "popular" else country.localSubreddit
                }
                val direct = if (userQuery.isBlank()) {
                    fetchRedditSubreddit(targetSub, TrendCategory.REDDIT, PlatformFeed.REDDIT, country.code, 20, updateHealthFlag = true, forceRefresh = forceRefresh, language = language)
                } else emptyList()
                if (direct.isNotEmpty()) direct
                else {
                    val q = listOf("reddit", targetSub.takeIf { it != "popular" }.orEmpty(), subPart, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                    fetchNewsAsTrends(q, "Reddit (via News)", TrendCategory.REDDIT, PlatformFeed.REDDIT, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
                }
            }
            PlatformFeed.TECH -> {
                if (userQuery.isBlank() && (subcategory == "All" || subcategory == "Startups")) {
                    coroutineScope {
                        val hn = async { fetchHackerNewsTop(12, forceRefresh, language).map { it.copy(platformFeed = PlatformFeed.TECH, subcategory = "All") } }
                        val news = async {
                            fetchNewsAsTrends("technology AI $countryName $subPart".trim(), "Tech News", TrendCategory.TECH, PlatformFeed.TECH, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
                        }
                        dedupeTrends(hn.await() + news.await())
                    }
                } else {
                    val q = listOf("technology", subPart, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                    fetchNewsAsTrends(q, "Tech News", TrendCategory.TECH, PlatformFeed.TECH, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
                }
            }
            PlatformFeed.GAMING -> {
                coroutineScope {
                    val rd = if (userQuery.isBlank()) async { fetchRedditSubreddit("gaming", TrendCategory.GAMING, PlatformFeed.GAMING, country.code, 10, forceRefresh = forceRefresh, language = language) } else null
                    val q = listOf("gaming video game", subPart, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                    val news = async { fetchNewsAsTrends(q, "Gaming News", TrendCategory.GAMING, PlatformFeed.GAMING, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language) }
                    dedupeTrends((rd?.await() ?: emptyList()) + news.await())
                }
            }
            PlatformFeed.MEMES -> {
                coroutineScope {
                    val rd = if (userQuery.isBlank()) async { fetchRedditSubreddit("memes", TrendCategory.MEMES, PlatformFeed.MEMES, country.code, 10, forceRefresh = forceRefresh, language = language) } else null
                    val q = listOf("viral internet meme", subPart, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                    val news = async { fetchNewsAsTrends(q, "Meme Culture", TrendCategory.MEMES, PlatformFeed.MEMES, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language) }
                    dedupeTrends((rd?.await() ?: emptyList()) + news.await())
                }
            }
            PlatformFeed.INSTAGRAM -> {
                val q = listOf("\"Instagram\"", subPart.ifEmpty { "viral trend reel" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Instagram (Inferred)", TrendCategory.INSTAGRAM, PlatformFeed.INSTAGRAM, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.TIKTOK -> {
                val q = listOf("\"TikTok\"", subPart.ifEmpty { "viral trend" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "TikTok (Inferred)", TrendCategory.TIKTOK, PlatformFeed.TIKTOK, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.YOUTUBE -> {
                val q = listOf("\"YouTube\"", subPart.ifEmpty { "trending viral creator" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "YouTube (Inferred)", TrendCategory.YOUTUBE, PlatformFeed.YOUTUBE, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.X_TWITTER -> {
                val q = listOf("(\"X\" OR \"Twitter\")", subPart.ifEmpty { "trending viral" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "X / Twitter (Inferred)", TrendCategory.WORLDWIDE, PlatformFeed.X_TWITTER, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.FACEBOOK -> {
                val q = listOf("\"Facebook\"", subPart.ifEmpty { "viral trending" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Facebook (Inferred)", TrendCategory.WORLDWIDE, PlatformFeed.FACEBOOK, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.TWITCH -> {
                val q = listOf("\"Twitch\"", subPart.ifEmpty { "streamer viral esports" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Twitch (Inferred)", TrendCategory.GAMING, PlatformFeed.TWITCH, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.PINTEREST -> {
                val q = listOf("\"Pinterest\"", subPart.ifEmpty { "trend aesthetic ideas" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Pinterest (Inferred)", TrendCategory.WORLDWIDE, PlatformFeed.PINTEREST, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.SNAPCHAT -> {
                val q = listOf("\"Snapchat\"", subPart.ifEmpty { "spotlight viral trend" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Snapchat (Inferred)", TrendCategory.WORLDWIDE, PlatformFeed.SNAPCHAT, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.DISCORD -> {
                val q = listOf("\"Discord\"", subPart.ifEmpty { "community server update" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Discord (Inferred)", TrendCategory.TECH, PlatformFeed.DISCORD, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.LINKEDIN -> {
                val q = listOf("\"LinkedIn\"", subPart.ifEmpty { "viral career workplace trend" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "LinkedIn (Inferred)", TrendCategory.WORLDWIDE, PlatformFeed.LINKEDIN, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.SPOTIFY -> {
                val q = listOf("\"Spotify\"", subPart.ifEmpty { "viral song chart podcast" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Spotify (Inferred)", TrendCategory.MUSIC, PlatformFeed.SPOTIFY, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.GITHUB -> {
                val q = listOf("\"GitHub\"", subPart.ifEmpty { "trending repository open source" }, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "GitHub (Inferred)", TrendCategory.TECH, PlatformFeed.GITHUB, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
            PlatformFeed.MUSIC -> {
                val q = listOf("viral song music trend", subPart, countryName, userQuery).filter { it.isNotBlank() }.joinToString(" ")
                fetchNewsAsTrends(q, "Music News", TrendCategory.MUSIC, PlatformFeed.MUSIC, DataVerification.INFERRED_NEWS, country.code, geo, subcategory, language)
            }
        }
        if (items.isNotEmpty()) trendsCache[cacheKey] = CacheEntry(items, System.currentTimeMillis())
        items
    }

    /**
     * Checks how a specific topic, meme, or person appears across multiple platforms simultaneously.
     * Reports the earliest publication timestamp observed strictly among retrieved items — never invents origin claims.
     */
    suspend fun compareTopicAcrossPlatforms(
        query: String,
        platforms: List<PlatformFeed>,
        countryCode: String,
        language: AppLanguage = activeLanguage
    ): CrossPlatformTopicReport = withContext(Dispatchers.IO) {
        val clean = query.trim()
        val matches = coroutineScope {
            platforms.map { pf ->
                async {
                    val items = fetchPlatformFeed(
                        platform = pf,
                        countryCode = countryCode,
                        subcategory = "All",
                        searchQuery = clean,
                        forceRefresh = false,
                        language = language
                    ).filter {
                        it.title.contains(clean, ignoreCase = true) ||
                            it.subtitle.contains(clean, ignoreCase = true) ||
                            clean.split(" ").filter { w -> w.length >= 3 }.any { w -> it.title.contains(w, ignoreCase = true) }
                    }.take(4)
                    CrossPlatformMatch(platform = pf, items = items)
                }
            }.awaitAll()
        }
        val allDated = matches.flatMap { it.items }.filter { it.publishedAtMillis > 0L }
        val earliest = allDated.minByOrNull { it.publishedAtMillis }
        LiveTranslator.translateCrossPlatformReport(
            CrossPlatformTopicReport(
                query = clean,
                countryCode = countryCode,
                matches = matches,
                earliestObserved = earliest,
                sharedPlatformCount = matches.count { it.items.isNotEmpty() }
            ),
            language
        )
    }

    suspend fun fetchCategoryTrends(
        category: TrendCategory,
        countryCode: String,
        language: AppLanguage = activeLanguage
    ): List<TrendItem> =
        when (category) {
            TrendCategory.WORLDWIDE -> fetchGoogleTrends(countryCode, language = language)
            TrendCategory.INSTAGRAM -> fetchPlatformFeed(PlatformFeed.INSTAGRAM, countryCode, language = language)
            TrendCategory.TIKTOK -> fetchPlatformFeed(PlatformFeed.TIKTOK, countryCode, language = language)
            TrendCategory.YOUTUBE -> fetchPlatformFeed(PlatformFeed.YOUTUBE, countryCode, language = language)
            TrendCategory.REDDIT -> fetchPlatformFeed(PlatformFeed.REDDIT, countryCode, language = language)
            TrendCategory.MEMES -> fetchPlatformFeed(PlatformFeed.MEMES, countryCode, language = language)
            TrendCategory.GAMING -> fetchPlatformFeed(PlatformFeed.GAMING, countryCode, language = language)
            TrendCategory.MUSIC -> fetchPlatformFeed(PlatformFeed.MUSIC, countryCode, language = language)
            TrendCategory.TECH -> fetchPlatformFeed(PlatformFeed.TECH, countryCode, language = language)
            TrendCategory.SLANG -> fetchNewsAsTrends("internet slang meaning viral", "Slang Reports", TrendCategory.SLANG, null, DataVerification.INFERRED_NEWS, countryCode, CountryOption.byCode(countryCode).googleGeo, "Slang", language)
            TrendCategory.CHALLENGES -> fetchNewsAsTrends("viral social media challenge", "Challenge Reports", TrendCategory.CHALLENGES, null, DataVerification.INFERRED_NEWS, countryCode, CountryOption.byCode(countryCode).googleGeo, "Challenges", language)
            TrendCategory.CELEBRITY -> fetchNewsAsTrends("celebrity viral trending news", "Celebrity News", TrendCategory.CELEBRITY, null, DataVerification.INFERRED_NEWS, countryCode, CountryOption.byCode(countryCode).googleGeo, "Celebrity", language)
        }

    suspend fun fetchNewsAsTrends(
        query: String,
        platform: String,
        category: TrendCategory,
        platformFeed: PlatformFeed?,
        verification: DataVerification,
        countryCode: String,
        geoCode: String,
        subcategory: String = "All",
        language: AppLanguage = activeLanguage
    ): List<TrendItem> = withContext(Dispatchers.IO) {
        val cacheKey = "nt_${platformFeed?.name ?: category.name}_${geoCode}_${subcategory}_${query}_${language.code}"
        trendsCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < FEED_CACHE_TTL_MS }?.let {
            return@withContext it.data
        }
        val params = newsLocaleParams(geoCode, language)
        val q = URLEncoder.encode(query, "UTF-8")
        val url = "https://news.google.com/rss/search?q=$q&$params"
        val xml = fetchString(url) ?: return@withContext emptyList()
        val rawItems = dedupeTrends(
            parseGoogleNewsRss(xml, NewsSection.VIRAL, countryCode).take(20).map { story ->
                TrendItem(
                    id = "${platformFeed?.name ?: category.name}_${story.id}",
                    title = story.title,
                    subtitle = story.summary.ifBlank { "Via ${story.source}" },
                    source = story.source,
                    platform = platform,
                    country = countryCode,
                    url = story.url,
                    publishedAtMillis = story.publishedAtMillis,
                    trafficHint = verification.badgeLabel,
                    trafficScore = 0,
                    isEstimatedPopularity = true,
                    subcategory = subcategory,
                    category = category,
                    platformFeed = platformFeed,
                    verification = verification,
                    imageUrl = story.imageUrl
                )
            }
        )
        val translated = LiveTranslator.translateTrends(rawItems, language, forceCheck = shouldForceCheck(geoCode, language))
        if (translated.isNotEmpty()) trendsCache[cacheKey] = CacheEntry(translated, System.currentTimeMillis())
        translated
    }

    suspend fun lookupPerson(
        query: String,
        countryCode: String,
        language: AppLanguage = activeLanguage
    ): PersonProfile? = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext null
        val cacheKey = "${language.code}_${trimmed.lowercase(Locale.ROOT)}"
        wikiCache[cacheKey]?.takeIf { System.currentTimeMillis() - it.storedAtMs < WIKI_CACHE_TTL_MS }?.let {
            return@withContext it.data
        }
        val wikiHost = wikiBaseUrl(language)
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val searchRaw = fetchString("$wikiHost/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=1&format=json", "Wikipedia REST API", "Public JSON API")
            ?: return@withContext null
        val pageTitle = try {
            val arr = JSONObject(searchRaw).optJSONObject("query")?.optJSONArray("search") ?: return@withContext null
            if (arr.length() == 0) return@withContext null
            arr.getJSONObject(0).optString("title")
        } catch (_: Exception) {
            return@withContext null
        }
        if (pageTitle.isBlank()) return@withContext null
        val summaryTitle = URLEncoder.encode(pageTitle.replace(" ", "_"), "UTF-8")
        val summaryRaw = fetchString("$wikiHost/api/rest_v1/page/summary/$summaryTitle") ?: return@withContext null
        val news = fetchPersonNews(pageTitle, countryCode, language)
        try {
            val obj = JSONObject(summaryRaw)
            val thumb = obj.optJSONObject("thumbnail")?.optString("source").orEmpty()
            val pageUrl = obj.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page").orEmpty()
                .ifBlank { "$wikiHost/wiki/$summaryTitle" }
            val desc = obj.optString("description").ifBlank { "Public topic / notable entry" }
            val extract = obj.optString("extract").ifBlank { "No summary extract returned." }
            val rawProfile = PersonProfile(
                title = obj.optString("title").ifBlank { pageTitle },
                description = desc,
                extract = extract,
                wikipediaUrl = pageUrl,
                thumbnailUrl = thumb,
                knownFor = desc.replaceFirstChar { it.uppercase() },
                relatedNews = news
            )
            val profile = LiveTranslator.translatePerson(rawProfile, language, forceCheck = shouldForceCheck(countryCode, language))
            wikiCache[cacheKey] = CacheEntry(profile, System.currentTimeMillis())
            recordCount("Wikipedia REST API", 1, "Resolved '$pageTitle' (${language.code})")
            profile
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchPersonNews(
        name: String,
        countryCode: String,
        language: AppLanguage = activeLanguage
    ): List<NewsStory> = withContext(Dispatchers.IO) {
        val params = newsLocaleParams(countryCode, language)
        val q = URLEncoder.encode("\"$name\"", "UTF-8")
        val xml = fetchString("https://news.google.com/rss/search?q=$q&$params") ?: return@withContext emptyList()
        parseGoogleNewsRss(xml, NewsSection.PERSONALITIES, countryCode).take(8)
    }

    suspend fun universalSearch(
        query: String,
        countryCode: String,
        language: AppLanguage = activeLanguage
    ): Pair<List<TrendItem>, List<NewsStory>> =
        withContext(Dispatchers.IO) {
            val params = newsLocaleParams(countryCode, language)
            val q = URLEncoder.encode(query.trim(), "UTF-8")
            coroutineScope {
                val newsDeferred = async {
                    val xml = fetchString("https://news.google.com/rss/search?q=$q&$params") ?: return@async emptyList()
                    parseGoogleNewsRss(xml, NewsSection.BREAKING, countryCode).take(16)
                }
                val wikiDeferred = async { lookupPerson(query, countryCode, language) }
                val news = newsDeferred.await()
                val wiki = wikiDeferred.await()
                val trends = buildList {
                    if (wiki != null) {
                        add(
                            TrendItem(
                                id = "wiki_${wiki.title.hashCode()}",
                                title = wiki.title,
                                subtitle = wiki.extract.take(180),
                                source = "Wikipedia (${language.wikiSubdomain})",
                                platform = "Reference",
                                country = "WW",
                                url = wiki.wikipediaUrl,
                                publishedAtMillis = wiki.updatedAtMillis,
                                trafficHint = "Verified Ref",
                                isEstimatedPopularity = false,
                                category = TrendCategory.CELEBRITY,
                                verification = DataVerification.VERIFIED_DIRECT,
                                imageUrl = wiki.thumbnailUrl
                            )
                        )
                    }
                    news.take(6).forEach { story ->
                        add(
                            TrendItem(
                                id = "search_${story.id}",
                                title = story.title,
                                subtitle = story.summary.ifBlank { "Via ${story.source}" },
                                source = story.source,
                                platform = "News Search",
                                country = countryCode,
                                url = story.url,
                                publishedAtMillis = story.publishedAtMillis,
                                trafficHint = story.classification.label,
                                category = TrendCategory.WORLDWIDE,
                                verification = DataVerification.INFERRED_NEWS
                            )
                        )
                    }
                }
                val forceSearch = shouldForceCheck(countryCode, language)
                val translatedTrends = LiveTranslator.translateTrends(dedupeTrends(trends), language, forceCheck = forceSearch)
                val translatedNews = LiveTranslator.translateNews(news, language, forceCheck = forceSearch)
                translatedTrends to translatedNews
            }
        }

    suspend fun fetchSearchSuggestions(
        query: String,
        limit: Int = 6,
        language: AppLanguage = activeLanguage
    ): SearchSuggestionResult =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.length < 2) return@withContext SearchSuggestionResult()
            val wikiHost = wikiBaseUrl(language)
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val collected = linkedSetOf<String>()
            var didYouMean: String? = null

            // Fast prefix & close-match autocomplete via language-matched Wikipedia OpenSearch
            val openRaw = fetchString(
                "$wikiHost/w/api.php?action=opensearch&search=$encoded&limit=$limit&namespace=0&format=json"
            )
            if (openRaw != null) {
                try {
                    val root = JSONArray(openRaw)
                    val titles = root.optJSONArray(1)
                    if (titles != null) {
                        for (i in 0 until titles.length()) {
                            val title = titles.optString(i).trim()
                            if (title.isNotEmpty()) collected.add(title)
                        }
                    }
                } catch (_: Exception) {
                }
            }

            // If sparse or likely misspelled, ask Wikipedia search for "Did you mean?" + close matches
            if (collected.size < 3) {
                val srRaw = fetchString(
                    "$wikiHost/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=5&srinfo=suggestion&format=json"
                )
                if (srRaw != null) {
                    try {
                        val queryObj = JSONObject(srRaw).optJSONObject("query")
                        val suggested = queryObj?.optJSONObject("searchinfo")?.optString("suggestion")?.trim()
                        if (!suggested.isNullOrEmpty() && !suggested.equals(clean, ignoreCase = true)) {
                            didYouMean = suggested
                            collected.add(suggested)
                        }
                        val hits = queryObj?.optJSONArray("search")
                        if (hits != null) {
                            for (i in 0 until hits.length()) {
                                val title = hits.optJSONObject(i)?.optString("title")?.trim().orEmpty()
                                if (title.isNotEmpty()) collected.add(title)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            SearchSuggestionResult(
                didYouMean = didYouMean,
                suggestions = collected.take(limit)
            )
        }

    suspend fun retrieveAiContext(
        query: String,
        countryCode: String,
        language: AppLanguage = activeLanguage
    ): List<AiSourceRef> = withContext(Dispatchers.IO) {
        val params = newsLocaleParams(countryCode, language)
        val refs = mutableListOf<AiSourceRef>()
        coroutineScope {
            val wikiTask = async { lookupPerson(query, countryCode, language) }
            val newsTask = async {
                val q = URLEncoder.encode(query.trim(), "UTF-8")
                val xml = fetchString("https://news.google.com/rss/search?q=$q&$params")
                if (xml != null) parseGoogleNewsRss(xml, NewsSection.BREAKING, countryCode).take(5) else emptyList()
            }
            val wiki = wikiTask.await()
            if (wiki != null) {
                refs.add(AiSourceRef(wiki.title, "Wikipedia", wiki.wikipediaUrl, wiki.extract.take(600)))
            }
            newsTask.await().forEach { story ->
                refs.add(AiSourceRef(story.title, story.source, story.url, story.summary.ifBlank { "Headline published on ${story.source}." }.take(300)))
            }
        }
        refs
    }

    private fun parseGoogleTrendsRss(xml: String, countryCode: String): List<TrendItem> {
        val results = mutableListOf<TrendItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var insideItem = false
            var title = ""; var link = ""; var pubDate = ""; var traffic = ""
            var picture = ""; var newsTitle = ""; var newsSource = ""; var newsUrl = ""
            var insideNewsItem = false

            while (event != XmlPullParser.END_DOCUMENT) {
                val name = parser.name?.lowercase(Locale.US).orEmpty()
                when (event) {
                    XmlPullParser.START_TAG -> when (name) {
                        "item" -> { insideItem = true; title = ""; link = ""; pubDate = ""; traffic = ""; picture = ""; newsTitle = ""; newsSource = ""; newsUrl = "" }
                        "ht:news_item" -> insideNewsItem = true
                        "title" -> if (insideItem && !insideNewsItem) title = safeNextText(parser)
                        "link" -> if (insideItem && !insideNewsItem) link = safeNextText(parser)
                        "pubdate" -> if (insideItem && !insideNewsItem) pubDate = safeNextText(parser)
                        "ht:approx_traffic" -> if (insideItem) traffic = safeNextText(parser)
                        "ht:picture" -> if (insideItem) picture = safeNextText(parser)
                        "ht:news_item_title" -> if (insideNewsItem && newsTitle.isBlank()) newsTitle = cleanHtml(safeNextText(parser))
                        "ht:news_item_source" -> if (insideNewsItem && newsSource.isBlank()) newsSource = safeNextText(parser)
                        "ht:news_item_url" -> if (insideNewsItem && newsUrl.isBlank()) newsUrl = safeNextText(parser)
                    }
                    XmlPullParser.END_TAG -> {
                        if (name == "ht:news_item") insideNewsItem = false
                        if (name == "item" && insideItem) {
                            insideItem = false
                            if (title.isNotBlank()) {
                                results.add(
                                    TrendItem(
                                        id = "gt_${countryCode}_${title.hashCode()}",
                                        title = cleanHtml(title),
                                        subtitle = if (newsTitle.isNotBlank()) newsTitle else "Trending search in ${CountryOption.byCode(countryCode).name}",
                                        source = newsSource.ifBlank { "Google Trends" },
                                        platform = "Google Search",
                                        country = countryCode,
                                        url = newsUrl.ifBlank { link },
                                        publishedAtMillis = parseRssDate(pubDate),
                                        trafficHint = traffic.ifBlank { "Trending" },
                                        trafficScore = parseTrafficScore(traffic),
                                        isEstimatedPopularity = traffic.contains("+"),
                                        subcategory = "Top Searches",
                                        category = TrendCategory.WORLDWIDE,
                                        platformFeed = PlatformFeed.GOOGLE_SEARCH,
                                        verification = DataVerification.VERIFIED_DIRECT,
                                        imageUrl = picture,
                                        relatedHeadline = newsTitle
                                    )
                                )
                            }
                        }
                    }
                }
                event = parser.next()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Google Trends RSS", e)
        }
        return results
    }

    private fun parseGoogleNewsRss(xml: String, section: NewsSection, countryCode: String): List<NewsStory> {
        val results = mutableListOf<NewsStory>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var insideItem = false
            var title = ""; var link = ""; var pubDate = ""; var description = ""; var source = ""

            while (event != XmlPullParser.END_DOCUMENT) {
                val name = parser.name?.lowercase(Locale.US).orEmpty()
                when (event) {
                    XmlPullParser.START_TAG -> when (name) {
                        "item" -> { insideItem = true; title = ""; link = ""; pubDate = ""; description = ""; source = "" }
                        "title" -> if (insideItem) title = safeNextText(parser)
                        "link" -> if (insideItem) link = safeNextText(parser)
                        "pubdate" -> if (insideItem) pubDate = safeNextText(parser)
                        "description" -> if (insideItem) description = safeNextText(parser)
                        "source" -> if (insideItem) source = safeNextText(parser)
                    }
                    XmlPullParser.END_TAG -> if (name == "item" && insideItem) {
                        insideItem = false
                        if (title.isNotBlank()) {
                            val finalTitle = cleanHtml(title).substringBeforeLast(" - $source").trim().ifBlank { cleanHtml(title) }
                            val cleanedDesc = cleanHtml(description)
                            val summaryText = if (cleanedDesc.equals(finalTitle, ignoreCase = true) || cleanedDesc.length < 18) "" else cleanedDesc
                            results.add(
                                NewsStory(
                                    id = "gn_${countryCode}_${finalTitle.hashCode()}",
                                    title = finalTitle,
                                    summary = summaryText.take(280),
                                    source = source.ifBlank { "News Source" },
                                    url = link,
                                    publishedAtMillis = parseRssDate(pubDate),
                                    section = section,
                                    classification = classifyHeadline(finalTitle),
                                    country = countryCode
                                )
                            )
                        }
                    }
                }
                event = parser.next()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Google News RSS", e)
        }
        return results
    }

    private fun parseHackerNewsItem(raw: String): TrendItem? = try {
        val obj = JSONObject(raw)
        val title = obj.optString("title")
        if (title.isBlank()) null
        else {
            val id = obj.optLong("id")
            val score = obj.optInt("score", 0)
            val comments = obj.optInt("descendants", 0)
            TrendItem(
                id = "hn_$id",
                title = title,
                subtitle = "$score points · $comments comments · by ${obj.optString("by")}",
                source = "Hacker News",
                platform = "Hacker News",
                country = "WW",
                url = obj.optString("url").ifBlank { "https://news.ycombinator.com/item?id=$id" },
                publishedAtMillis = obj.optLong("time", 0L) * 1000L,
                trafficHint = "$score pts",
                trafficScore = score,
                isEstimatedPopularity = false,
                subcategory = "Tech",
                category = TrendCategory.TECH,
                platformFeed = PlatformFeed.TECH,
                verification = DataVerification.PUBLIC_OBSERVED
            )
        }
    } catch (_: Exception) { null }

    private fun parseRedditJson(
        raw: String,
        subreddit: String,
        category: TrendCategory,
        platformFeed: PlatformFeed?,
        countryLabel: String
    ): List<TrendItem> {
        val list = mutableListOf<TrendItem>()
        try {
            val children = JSONObject(raw).optJSONObject("data")?.optJSONArray("children") ?: return emptyList()
            for (i in 0 until children.length()) {
                val data = children.optJSONObject(i)?.optJSONObject("data") ?: continue
                if (data.optBoolean("over_18", false)) continue
                val title = data.optString("title")
                if (title.isBlank()) continue
                val score = data.optInt("score", 0)
                val comments = data.optInt("num_comments", 0)
                val permalink = data.optString("permalink")
                val sub = data.optString("subreddit").ifBlank { subreddit }
                val thumb = data.optString("thumbnail").takeIf { it.startsWith("http") }.orEmpty()
                list.add(
                    TrendItem(
                        id = "rd_${data.optString("id")}",
                        title = cleanHtml(title),
                        subtitle = "$score upvotes · $comments comments in r/$sub",
                        source = "r/$sub",
                        platform = "Reddit",
                        country = countryLabel,
                        url = if (permalink.isNotBlank()) "https://www.reddit.com$permalink" else data.optString("url"),
                        publishedAtMillis = data.optLong("created_utc", 0L) * 1000L,
                        trafficHint = "${formatCompactCount(score)} ups",
                        trafficScore = score,
                        isEstimatedPopularity = false,
                        subcategory = "r/$sub",
                        category = category,
                        platformFeed = platformFeed,
                        verification = DataVerification.PUBLIC_OBSERVED,
                        imageUrl = thumb
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing Reddit JSON", e)
        }
        return list
    }

    private fun classifyHeadline(title: String): ClaimClassification {
        val lower = title.lowercase(Locale.US)
        val unconfirmedWords = listOf("rumor", "rumour", "alleged", "allegedly", "claims", "reportedly", "leak", "leaked", "speculation", "unconfirmed", "sources say", "gossip")
        val opinionWords = listOf("opinion:", "editorial:", "analysis:", "why i ", "commentary", "review:", "op-ed", "column:")
        return when {
            unconfirmedWords.any { it in lower } -> ClaimClassification.UNCONFIRMED_CLAIM
            opinionWords.any { it in lower } -> ClaimClassification.ANALYSIS_OPINION
            else -> ClaimClassification.CONFIRMED_REPORT
        }
    }

    private fun safeNextText(parser: XmlPullParser): String = try { parser.nextText().trim() } catch (_: Exception) { "" }

    private fun cleanHtml(text: String): String =
        text.replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&").replace("&quot;", "\"")
            .replace("&#39;", "'").replace("&apos;", "'")
            .replace("&lt;", "<").replace("&gt;", ">")
            .replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()

    private fun parseTrafficScore(traffic: String): Int {
        val base = traffic.filter { it.isDigit() }.toIntOrNull() ?: return 0
        return when {
            traffic.contains("M", true) -> base * 1_000_000
            traffic.contains("K", true) -> base * 1_000
            else -> base
        }
    }

    private fun parseRssDate(raw: String): Long {
        if (raw.isBlank()) return 0L
        val formats = listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss zzz", "yyyy-MM-dd'T'HH:mm:ss'Z'")
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                sdf.parse(raw)?.let { return it.time }
            } catch (_: Exception) {}
        }
        return 0L
    }

    private fun formatCompactCount(count: Int): String = when {
        count >= 1_000_000 -> "${count / 1_000_000}M"
        count >= 1_000 -> "${count / 1_000}K"
        else -> count.toString()
    }
}
