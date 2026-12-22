package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DataVerification(val badgeLabel: String, val explanation: String) {
    VERIFIED_DIRECT("Official Feed", "Comes straight from the website's own public feed."),
    PUBLIC_OBSERVED("Public Posts", "Pulled live from public community boards like Reddit or Hacker News."),
    INFERRED_NEWS("From News", "This site doesn't share a public list, so we show what news sites say is trending."),
    UNAVAILABLE("Can't Load", "We couldn't reach this site right now, or it needs a key.")
}

enum class PlatformGroup(val label: String) {
    SOCIAL("Social & Messaging"),
    VIDEO_LIVE("Video & Live Streaming"),
    SEARCH_COMMUNITY("Search & Communities"),
    CULTURE_AUDIO("Culture, Music & Tech")
}

enum class PlatformFeed(
    val label: String,
    val shortLabel: String,
    val group: PlatformGroup,
    val officialUrl: String,
    val loginMayBeRequired: Boolean,
    val loginNote: String,
    val verification: DataVerification,
    val subcategories: List<String>,
    val limitationNote: String
) {
    GOOGLE_SEARCH(
        label = "Google Trends",
        shortLabel = "Google",
        group = PlatformGroup.SEARCH_COMMUNITY,
        officialUrl = "https://trends.google.com/trending",
        loginMayBeRequired = false,
        loginNote = "Anyone can open this without signing in.",
        verification = DataVerification.VERIFIED_DIRECT,
        subcategories = listOf("All", "Top Searches", "Breaking", "Entertainment", "Sports", "Tech"),
        limitationNote = "Comes straight from Google Trends' public daily list."
    ),
    REDDIT(
        label = "Reddit",
        shortLabel = "Reddit",
        group = PlatformGroup.SEARCH_COMMUNITY,
        officialUrl = "https://www.reddit.com/r/popular/",
        loginMayBeRequired = false,
        loginNote = "Most public posts open without signing in.",
        verification = DataVerification.PUBLIC_OBSERVED,
        subcategories = listOf("All", "Popular", "Fast-Growing", "Memes", "Controversies", "Country", "Interesting"),
        limitationNote = "Pulled live from public Reddit posts. Switches to news updates if Reddit limits requests."
    ),
    YOUTUBE(
        label = "YouTube",
        shortLabel = "YouTube",
        group = PlatformGroup.VIDEO_LIVE,
        officialUrl = "https://www.youtube.com/feed/trending",
        loginMayBeRequired = false,
        loginNote = "Public videos open without signing in (age-restricted videos need Google).",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Trending Videos", "Shorts", "Creators", "Gaming", "Music", "Discussions"),
        limitationNote = "Shows trending YouTube videos and creators talked about in today's news."
    ),
    TIKTOK(
        label = "TikTok",
        shortLabel = "TikTok",
        group = PlatformGroup.VIDEO_LIVE,
        officialUrl = "https://www.tiktok.com/explore",
        loginMayBeRequired = true,
        loginNote = "TikTok often asks you to sign in to see comments or scroll further.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Viral Videos", "Challenges", "Sounds & Music", "Creators", "Memes & Slang"),
        limitationNote = "TikTok doesn't share a public live list, so we show viral TikTok topics from the news."
    ),
    INSTAGRAM(
        label = "Instagram",
        shortLabel = "Instagram",
        group = PlatformGroup.SOCIAL,
        officialUrl = "https://www.instagram.com/explore/",
        loginMayBeRequired = true,
        loginNote = "Instagram usually asks you to sign in to view Reels and posts.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Reels", "Creators", "Hashtags", "Memes", "Discussions", "Slang"),
        limitationNote = "Instagram doesn't share a public live list, so we show viral Instagram topics from the news."
    ),
    X_TWITTER(
        label = "X (Twitter)",
        shortLabel = "X / Twitter",
        group = PlatformGroup.SOCIAL,
        officialUrl = "https://x.com/explore",
        loginMayBeRequired = true,
        loginNote = "X asks you to sign in to read replies and explore trends.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Topics", "Hashtags", "Discussions", "Personalities", "Breaking"),
        limitationNote = "X charges for direct trend access, so we show trending X topics from live news."
    ),
    FACEBOOK(
        label = "Facebook",
        shortLabel = "Facebook",
        group = PlatformGroup.SOCIAL,
        officialUrl = "https://www.facebook.com/",
        loginMayBeRequired = true,
        loginNote = "Facebook asks you to sign in to view most posts and groups.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Viral Posts", "Public Pages", "Events", "Communities"),
        limitationNote = "Facebook doesn't share a public live list, so we show viral Facebook stories from the news."
    ),
    TWITCH(
        label = "Twitch",
        shortLabel = "Twitch",
        group = PlatformGroup.VIDEO_LIVE,
        officialUrl = "https://www.twitch.tv/directory",
        loginMayBeRequired = false,
        loginNote = "You can watch public streams without signing in (chat needs an account).",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Top Streamers", "Just Chatting", "Esports", "Viral Clips", "Events"),
        limitationNote = "Shows trending streamers and big Twitch moments covered in live news."
    ),
    PINTEREST(
        label = "Pinterest",
        shortLabel = "Pinterest",
        group = PlatformGroup.SOCIAL,
        officialUrl = "https://www.pinterest.com/ideas/",
        loginMayBeRequired = true,
        loginNote = "Pinterest lets you browse some ideas, then asks you to sign in.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Aesthetics", "Fashion", "Home Decor", "Food", "Art & Design"),
        limitationNote = "Pinterest doesn't share a public live list, so we show style and trend stories from the news."
    ),
    SNAPCHAT(
        label = "Snapchat",
        shortLabel = "Snapchat",
        group = PlatformGroup.SOCIAL,
        officialUrl = "https://www.snapchat.com/spotlight",
        loginMayBeRequired = true,
        loginNote = "Some Spotlight clips open publicly; Stories usually need a Snapchat login.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Spotlight", "Lenses & Filters", "Creators", "Viral News", "Culture"),
        limitationNote = "Snapchat doesn't share a public live list, so we show viral Snapchat news."
    ),
    DISCORD(
        label = "Discord Communities",
        shortLabel = "Discord",
        group = PlatformGroup.SEARCH_COMMUNITY,
        officialUrl = "https://discord.com/discovery/servers",
        loginMayBeRequired = true,
        loginNote = "You can preview public servers; joining chat needs a Discord account.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Public Servers", "Gaming", "AI & Tech", "Creator Hubs", "Community News"),
        limitationNote = "Discord servers are private, so we show public Discord community news."
    ),
    LINKEDIN(
        label = "LinkedIn",
        shortLabel = "LinkedIn",
        group = PlatformGroup.SOCIAL,
        officialUrl = "https://www.linkedin.com/pulse/topics/home/",
        loginMayBeRequired = true,
        loginNote = "LinkedIn usually asks you to sign in to read full posts.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Careers", "AI & Work", "Startups", "Leadership", "Viral Posts"),
        limitationNote = "LinkedIn doesn't share a public live list, so we show trending work and startup news."
    ),
    SPOTIFY(
        label = "Spotify",
        shortLabel = "Spotify",
        group = PlatformGroup.CULTURE_AUDIO,
        officialUrl = "https://open.spotify.com/genre/browse",
        loginMayBeRequired = true,
        loginNote = "You can preview songs publicly; full playback needs a Spotify account.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Viral Charts", "New Releases", "Podcasts", "Global Hits", "Artists"),
        limitationNote = "Shows hit songs, artists, and podcasts covered in live music news."
    ),
    MEMES(
        label = "Global Internet Memes",
        shortLabel = "Memes",
        group = PlatformGroup.CULTURE_AUDIO,
        officialUrl = "https://www.reddit.com/r/memes/",
        loginMayBeRequired = false,
        loginNote = "Most meme links open without signing in.",
        verification = DataVerification.PUBLIC_OBSERVED,
        subcategories = listOf("All", "Viral Formats", "Reddit Memes", "Culture", "Slang"),
        limitationNote = "Combines public meme posts from Reddit with internet culture news."
    ),
    GAMING(
        label = "Gaming",
        shortLabel = "Gaming",
        group = PlatformGroup.CULTURE_AUDIO,
        officialUrl = "https://www.reddit.com/r/gaming/",
        loginMayBeRequired = false,
        loginNote = "Public gaming posts and news open without signing in.",
        verification = DataVerification.PUBLIC_OBSERVED,
        subcategories = listOf("All", "Releases", "Esports", "PC & Console", "Mobile", "Community"),
        limitationNote = "Combines public Reddit gaming posts with live gaming news."
    ),
    MUSIC(
        label = "Music & Viral Sounds",
        shortLabel = "Music",
        group = PlatformGroup.CULTURE_AUDIO,
        officialUrl = "https://news.google.com/search?q=viral+music+charts",
        loginMayBeRequired = false,
        loginNote = "Music news opens without signing in; playing songs may need an account.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Viral Songs", "Charts", "Albums", "Audio Trends"),
        limitationNote = "Shows viral songs and music charts from today's news."
    ),
    TECH(
        label = "Technology",
        shortLabel = "Tech",
        group = PlatformGroup.CULTURE_AUDIO,
        officialUrl = "https://news.ycombinator.com/",
        loginMayBeRequired = false,
        loginNote = "Tech posts and articles open without signing in.",
        verification = DataVerification.PUBLIC_OBSERVED,
        subcategories = listOf("All", "AI", "Startups", "Hardware", "Apps", "Security"),
        limitationNote = "Pulled live from Hacker News and top tech news sites."
    ),
    GITHUB(
        label = "GitHub & Open Source",
        shortLabel = "GitHub",
        group = PlatformGroup.SEARCH_COMMUNITY,
        officialUrl = "https://github.com/explore",
        loginMayBeRequired = false,
        loginNote = "Public coding projects open without signing in.",
        verification = DataVerification.INFERRED_NEWS,
        subcategories = listOf("All", "Trending Repos", "AI Tools", "Web & Mobile", "Open Source News"),
        limitationNote = "Shows popular free coding projects mentioned in tech news."
    )
}

fun extractHostLabel(url: String): String {
    if (url.isBlank()) return ""
    return try {
        val host = android.net.Uri.parse(url).host.orEmpty().removePrefix("www.")
        when {
            host.contains("reddit.com") -> "Reddit"
            host.contains("youtube.com") || host.contains("youtu.be") -> "YouTube"
            host.contains("tiktok.com") -> "TikTok"
            host.contains("instagram.com") -> "Instagram"
            host.contains("x.com") || host.contains("twitter.com") -> "X"
            host.contains("facebook.com") -> "Facebook"
            host.contains("twitch.tv") -> "Twitch"
            host.contains("pinterest.com") -> "Pinterest"
            host.contains("snapchat.com") -> "Snapchat"
            host.contains("discord.com") || host.contains("discord.gg") -> "Discord"
            host.contains("linkedin.com") -> "LinkedIn"
            host.contains("spotify.com") -> "Spotify"
            host.contains("github.com") -> "GitHub"
            host.contains("ycombinator.com") -> "Hacker News"
            host.contains("wikipedia.org") -> "Wikipedia"
            host.contains("trends.google.com") -> "Google Trends"
            host.contains("news.google.com") -> "Google News"
            else -> host
        }
    } catch (_: Exception) {
        ""
    }
}

fun urlMatchesDirectPlatform(url: String, platform: PlatformFeed?): Boolean {
    if (url.isBlank() || platform == null) return false
    val host = try { android.net.Uri.parse(url).host.orEmpty().lowercase() } catch (_: Exception) { "" }
    return when (platform) {
        PlatformFeed.REDDIT, PlatformFeed.MEMES, PlatformFeed.GAMING -> host.contains("reddit.com")
        PlatformFeed.YOUTUBE -> host.contains("youtube.com") || host.contains("youtu.be")
        PlatformFeed.TIKTOK -> host.contains("tiktok.com")
        PlatformFeed.INSTAGRAM -> host.contains("instagram.com")
        PlatformFeed.X_TWITTER -> host.contains("x.com") || host.contains("twitter.com")
        PlatformFeed.FACEBOOK -> host.contains("facebook.com")
        PlatformFeed.TWITCH -> host.contains("twitch.tv")
        PlatformFeed.PINTEREST -> host.contains("pinterest.com")
        PlatformFeed.SNAPCHAT -> host.contains("snapchat.com")
        PlatformFeed.DISCORD -> host.contains("discord.com") || host.contains("discord.gg")
        PlatformFeed.LINKEDIN -> host.contains("linkedin.com")
        PlatformFeed.SPOTIFY -> host.contains("spotify.com")
        PlatformFeed.GITHUB -> host.contains("github.com")
        PlatformFeed.GOOGLE_SEARCH -> host.contains("trends.google.com")
        PlatformFeed.TECH -> host.contains("ycombinator.com")
        PlatformFeed.MUSIC -> host.contains("spotify.com") || host.contains("youtube.com")
    }
}

data class CrossPlatformMatch(
    val platform: PlatformFeed,
    val items: List<TrendItem>
)

data class CrossPlatformTopicReport(
    val query: String,
    val countryCode: String,
    val matches: List<CrossPlatformMatch>,
    val earliestObserved: TrendItem?,
    val sharedPlatformCount: Int
)

enum class SortFilter(val label: String) {
    LATEST("Latest"),
    MOST_POPULAR("Most Popular"),
    FASTEST_GROWING("Fastest Growing")
}

enum class TimeWindowFilter(val label: String, val maxAgeMs: Long) {
    HOURS_24("Last 24h", 24L * 3_600_000L),
    DAYS_7("Last 7d", 7L * 24L * 3_600_000L),
    DAYS_30("Last 30d", 30L * 24L * 3_600_000L)
}

enum class TrendCategory(
    val label: String,
    val shortLabel: String,
    val verification: DataVerification,
    val sourceNote: String
) {
    WORLDWIDE("Worldwide Trends", "Global", DataVerification.VERIFIED_DIRECT, "Google Trends RSS + Hacker News + Global News"),
    INSTAGRAM("Instagram Trends", "Instagram", DataVerification.INFERRED_NEWS, "No public unauthenticated Instagram API; inferred from live news"),
    TIKTOK("TikTok Trends", "TikTok", DataVerification.INFERRED_NEWS, "No public unauthenticated TikTok API; inferred from live news"),
    YOUTUBE("YouTube Trends", "YouTube", DataVerification.INFERRED_NEWS, "Add YOUTUBE_API_KEY in AI Studio Secrets for direct API"),
    REDDIT("Reddit Discussions", "Reddit", DataVerification.PUBLIC_OBSERVED, "Reddit public JSON feed"),
    MEMES("Internet Memes", "Memes", DataVerification.PUBLIC_OBSERVED, "Reddit r/memes + live meme culture news"),
    SLANG("Internet Slang", "Slang", DataVerification.INFERRED_NEWS, "Live internet slang coverage from public news"),
    CHALLENGES("Viral Challenges", "Challenges", DataVerification.INFERRED_NEWS, "Live public news coverage of viral challenges"),
    MUSIC("Music & Sounds", "Music", DataVerification.INFERRED_NEWS, "Live trending music & viral audio news"),
    GAMING("Gaming Trends", "Gaming", DataVerification.PUBLIC_OBSERVED, "Reddit r/gaming + Google News Gaming feed"),
    TECH("Technology Trends", "Tech", DataVerification.PUBLIC_OBSERVED, "Hacker News API + Google News Technology feed"),
    CELEBRITY("Celebrity Trends", "Celebrity", DataVerification.INFERRED_NEWS, "Google News Entertainment & Celebrity headlines")
}

enum class NewsSection(val label: String, val query: String) {
    BREAKING("Breaking", "breaking news world"),
    GLOBAL("Global Events", "major global events international"),
    TECH("Technology", "technology discovery AI science"),
    SPORTS("Sports", "sports highlights championship"),
    ENTERTAINMENT("Entertainment", "entertainment movies music culture"),
    VIRAL("Viral Incidents", "viral internet incident trending"),
    PERSONALITIES("Public Figures", "celebrity influencer public figure news"),
    DEVELOPMENTS("Developments", "policy economy climate major development")
}

enum class ClaimClassification(val label: String, val note: String) {
    CONFIRMED_REPORT("Confirmed Report", "Headline from an established news outlet feed."),
    ANALYSIS_OPINION("Opinion / Analysis", "Editorial, commentary, or analysis piece — not a standalone confirmed fact."),
    UNCONFIRMED_CLAIM("Allegation / Rumour", "Contains speculative, alleged, or unconfirmed wording — verify independently.")
}

data class CountryOption(
    val code: String,
    val name: String,
    val flag: String,
    val googleGeo: String,
    val localSubreddit: String,
    val mapX: Float,
    val mapY: Float,
    val featuredOnMap: Boolean = true
) {
    companion object {
        val WORLDWIDE = CountryOption("WW", "Worldwide", "🌍", "US", "popular", 0.5f, 0.5f, featuredOnMap = false)

        val ALL = listOf(
            WORLDWIDE,
            CountryOption("US", "USA", "🇺🇸", "US", "AskReddit", 0.22f, 0.43f),
            CountryOption("IN", "India", "🇮🇳", "IN", "india", 0.68f, 0.52f),
            CountryOption("AE", "UAE", "🇦🇪", "AE", "dubai", 0.62f, 0.49f),
            CountryOption("GB", "UK", "🇬🇧", "GB", "unitedkingdom", 0.46f, 0.30f),
            CountryOption("JP", "Japan", "🇯🇵", "JP", "japan", 0.83f, 0.42f),
            CountryOption("KR", "South Korea", "🇰🇷", "KR", "korea", 0.79f, 0.43f),
            CountryOption("BR", "Brazil", "🇧🇷", "BR", "brasil", 0.35f, 0.69f),
            CountryOption("DE", "Germany", "🇩🇪", "DE", "de", 0.50f, 0.32f),
            CountryOption("FR", "France", "🇫🇷", "FR", "france", 0.48f, 0.37f),
            CountryOption("CA", "Canada", "🇨🇦", "CA", "canada", 0.22f, 0.30f, featuredOnMap = false),
            CountryOption("AU", "Australia", "🇦🇺", "AU", "australia", 0.83f, 0.76f, featuredOnMap = false),
            CountryOption("SG", "Singapore", "🇸🇬", "SG", "singapore", 0.75f, 0.61f, featuredOnMap = false)
        )

        val MAP_COUNTRIES = ALL.filter { it.featuredOnMap }

        fun byCode(code: String): CountryOption =
            ALL.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CountryOption("US", "USA", "🇺🇸", "US", "AskReddit", 0.22f, 0.43f)
    }
}

data class TrendItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val source: String,
    val platform: String,
    val country: String,
    val url: String,
    val publishedAtMillis: Long,
    val trafficHint: String = "",
    val trafficScore: Int = 0,
    val isEstimatedPopularity: Boolean = true,
    val subcategory: String = "All",
    val category: TrendCategory = TrendCategory.WORLDWIDE,
    val platformFeed: PlatformFeed? = null,
    val verification: DataVerification = DataVerification.VERIFIED_DIRECT,
    val imageUrl: String = "",
    val relatedHeadline: String = ""
)

data class NewsStory(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val url: String,
    val publishedAtMillis: Long,
    val section: NewsSection,
    val classification: ClaimClassification,
    val country: String,
    val imageUrl: String = ""
)

data class PersonProfile(
    val title: String,
    val description: String,
    val extract: String,
    val wikipediaUrl: String,
    val thumbnailUrl: String,
    val knownFor: String,
    val relatedNews: List<NewsStory>,
    val sourceName: String = "Wikipedia REST API",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class SourceHealth(
    val name: String,
    val endpointType: String,
    val status: String, // "LIVE", "DEGRADED", "API_KEY_NEEDED", "ERROR", "IDLE"
    val httpCode: Int = 0,
    val latencyMs: Long = 0L,
    val itemCount: Int = 0,
    val detail: String = "",
    val lastCheckedMillis: Long = 0L
)

enum class AiPromptTemplate(val label: String, val template: String) {
    MEME("What does this meme mean?", "What does this meme mean:"),
    PERSON("Why is this person trending?", "Why is this person trending:"),
    SLANG("What does this slang mean?", "What does this slang mean:"),
    EVERYONE_TALKING("Why everyone talking?", "Why is everyone talking about:"),
    VIRAL_INCIDENT("What happened?", "What happened in this viral incident:"),
    EXPLAIN_SIMPLE("Explain simply", "Explain this trend simply:")
}

data class AiSourceRef(
    val title: String,
    val source: String,
    val url: String,
    val snippet: String
)

data class DailyBriefingData(
    val generatedAtMillis: Long,
    val selectedCountry: CountryOption,
    val worldwideTop: List<TrendItem>,
    val countryTop: List<TrendItem>,
    val instagramTop: List<TrendItem>,
    val tiktokTop: List<TrendItem>,
    val youtubeTop: List<TrendItem>,
    val redditTop: List<TrendItem>,
    val importantNews: List<NewsStory>,
    val viralPersonalities: List<NewsStory>,
    val internetSlang: List<TrendItem>,
    val majorDevelopments: List<NewsStory>
)

@Keep
@IgnoreExtraProperties
data class SavedItemRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "TREND",
    val title: String = "",
    val subtitle: String = "",
    val source: String = "",
    val platform: String = "",
    val country: String = "US",
    val url: String = "",
    val content: String = "",
    val dataFreshness: String = "",
    val verifiedSource: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val category: String = "ALL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferencesRecord(
    val userId: String = "",
    val themeMode: String = "OLED_BLACK",
    val selectedCountry: String = "US",
    val compareCountry: String = "IN",
    val notifyViral: Boolean = true,
    val notifyBreaking: Boolean = true,
    val notifyRegional: Boolean = true,
    val notifyPersonalities: Boolean = false,
    val notifySaved: Boolean = true,
    val notifyBriefing: Boolean = true,
    val briefingHour: Int = 8,
    val briefingMinute: Int = 0,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val frequency: String = "DAILY",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlertLogRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val notifType: String = "BREAKING",
    val title: String = "",
    val body: String = "",
    val source: String = "",
    val country: String = "US",
    val url: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeedbackReportRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportType: String = "FEEDBACK",
    val subject: String = "",
    val message: String = "",
    val appVersion: String = "1.0",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomApiRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val url: String = "",
    val format: String = "AUTO",
    val authHeaderName: String = "",
    val authHeaderPrefix: String = "",
    val requiresKey: Boolean = false,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun formatRelativeTime(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "Timestamp unavailable"
    val diffMs = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> "${days / 7L}w ago"
    }
}
