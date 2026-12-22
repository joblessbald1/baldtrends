package com.example.data.remote

import android.util.Log
import com.example.data.model.CrossPlatformMatch
import com.example.data.model.CrossPlatformTopicReport
import com.example.data.model.DailyBriefingData
import com.example.data.model.NewsStory
import com.example.data.model.PersonProfile
import com.example.data.model.SavedItemRecord
import com.example.data.model.TrendItem
import com.example.ui.HomeFeedData
import com.example.ui.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "LiveTranslator"
private const val BATCH_SIZE = 12
private const val MAX_CONCURRENT_BATCHES = 3
private const val TRANSLATE_TIMEOUT_MS = 28_000L
private val METRIC_ONLY_REGEX = Regex("^[\\d.,+\\-–—/KMBkmb%\\s]+$")

/**
 * Translates live feed text (trends, headlines, news sources, discussions, briefings, saved items)
 * into the user's selected [AppLanguage] using Firebase AI Logic (`gemini-3.5-flash-lite`
 * with `ThinkingLevel.MINIMAL`). Detects any foreign script (including Indic combining marks,
 * mixed-language headlines, and accented Latin) and supports force-checking feeds from
 * foreign-language countries so text never leaks in the wrong language.
 */
object LiveTranslator {
    private val cache = ConcurrentHashMap<String, String>()
    private val concurrencyLimit = Semaphore(MAX_CONCURRENT_BATCHES)

    private val batchSchema = Schema.obj(
        properties = mapOf(
            "translations" to Schema.array(
                items = Schema.string(description = "Translated string at the exact same index"),
                description = "List of translated strings matching the input order and length"
            )
        )
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    fun clearCache() {
        cache.clear()
    }

    private fun cacheKey(target: AppLanguage, text: String): String = "${target.code}\u0000$text"

    private fun isIndicOrNonLatinChar(c: Char): Boolean {
        val code = c.code
        return code in 0x0370..0x05FF || // Greek, Cyrillic, Armenian, Hebrew
            code in 0x0600..0x06FF ||    // Arabic
            code in 0x0900..0x0DFF ||    // Devanagari, Bengali, Gurmukhi, Gujarati, Oriya, Tamil, Telugu, Kannada, Malayalam
            code in 0x0E00..0x0EFF ||    // Thai, Lao
            code in 0x0F00..0x109F ||    // Tibetan, Myanmar
            code in 0x1100..0x11FF ||    // Hangul Jamo
            code in 0x3040..0x30FF ||    // Hiragana, Katakana
            code in 0x3400..0x9FFF ||    // CJK Unified Ideographs
            code in 0xAC00..0xD7AF       // Hangul Syllables
    }

    private fun isAccentedLatinLetter(c: Char): Boolean {
        val code = c.code
        return code in 0x00C0..0x024F || code in 0x1E00..0x1EFF
    }

    private fun isTargetScriptChar(c: Char, target: AppLanguage): Boolean {
        val code = c.code
        return when (target) {
            AppLanguage.HI -> code in 0x0900..0x097F
            AppLanguage.TA -> code in 0x0B80..0x0BFF
            AppLanguage.ML -> code in 0x0D00..0x0D7F
            AppLanguage.AR -> code in 0x0600..0x06FF
            AppLanguage.ZH -> code in 0x3400..0x9FFF
            AppLanguage.JA -> code in 0x3040..0x30FF || code in 0x3400..0x9FFF
            AppLanguage.EN, AppLanguage.ES, AppLanguage.FR, AppLanguage.PT -> code in 0x0041..0x007A || isAccentedLatinLetter(c)
        }
    }

    private fun isTranslatableChar(c: Char): Boolean =
        c.isLetter() || isIndicOrNonLatinChar(c) || isAccentedLatinLetter(c)

    /**
     * Checks whether [text] contains any non-target script characters that must never leak through.
     */
    fun containsForeignScript(text: String, target: AppLanguage): Boolean {
        return when (target) {
            AppLanguage.EN -> text.any { isIndicOrNonLatinChar(it) || isAccentedLatinLetter(it) }
            AppLanguage.HI, AppLanguage.ML, AppLanguage.TA, AppLanguage.AR, AppLanguage.ZH, AppLanguage.JA ->
                text.any { isIndicOrNonLatinChar(it) && !isTargetScriptChar(it, target) }
            AppLanguage.ES, AppLanguage.FR, AppLanguage.PT -> text.any { isIndicOrNonLatinChar(it) }
        }
    }

    /**
     * Strict check for whether [text] needs translation into [target].
     * When [forceCheck] is true (e.g. feeds fetched from foreign-language countries like India,
     * Brazil, France, Germany, Japan, Korea, UAE), any string containing letters is sent through
     * translation so even unaccented foreign text (like Romanized Hindi/Spanish/German/French)
     * is translated cleanly.
     */
    fun needsTranslation(text: String, target: AppLanguage, forceCheck: Boolean = false): Boolean {
        val clean = text.trim()
        if (clean.length < 2) return false
        if (clean.startsWith("http://") || clean.startsWith("https://")) return false
        if (clean.startsWith("r/") && !clean.contains(" ")) return false
        if (METRIC_ONLY_REGEX.matches(clean)) return false

        val scriptChars = clean.filter(::isTranslatableChar)
        if (scriptChars.isEmpty()) return false

        if (containsForeignScript(clean, target)) return true
        if (forceCheck) return true

        return when (target) {
            AppLanguage.EN -> false
            AppLanguage.HI, AppLanguage.ML, AppLanguage.TA, AppLanguage.AR -> {
                val targetCount = scriptChars.count { isTargetScriptChar(it, target) }
                targetCount.toDouble() / scriptChars.length < 0.80
            }
            AppLanguage.ZH, AppLanguage.JA -> {
                val targetCount = scriptChars.count { isTargetScriptChar(it, target) }
                targetCount.toDouble() / scriptChars.length < 0.60
            }
            // Latin-script languages (ES, FR, PT) cannot be distinguished reliably from EN by Unicode range alone.
            AppLanguage.ES, AppLanguage.FR, AppLanguage.PT -> true
        }
    }

    private fun shouldTranslateHint(hint: String): Boolean {
        val clean = hint.trim()
        if (clean.length <= 2) return false
        if (METRIC_ONLY_REGEX.matches(clean)) return false
        return clean.any(::isTranslatableChar)
    }

    private fun shouldTranslateSource(source: String): Boolean {
        val clean = source.trim()
        if (clean.length < 2) return false
        if (clean.startsWith("r/") && !clean.contains(" ")) return false
        return clean.any(::isTranslatableChar)
    }

    private suspend fun translateChunkWithRetry(
        chunk: List<String>,
        target: AppLanguage,
        depth: Int = 0,
        strictForeignPass: Boolean = false
    ) {
        if (chunk.isEmpty()) return
        currentCoroutineContext().ensureActive()
        val extraRule = if (strictForeignPass) {
            "\n- CRITICAL: Some items still contained foreign script words. Rewrite EVERY word in ${target.englishName} script with zero foreign characters left."
        } else {
            ""
        }
        val ok = try {
            concurrencyLimit.withPermit {
                val inputJson = JSONArray(chunk).toString()
                val prompt = """
                    Translate every string in the JSON array below into ${target.aiInstructionName}.
                    Rules:
                    - Every output string MUST be written strictly in ${target.englishName}.
                    - Translate ALL foreign languages (Hindi, Malayalam, Tamil, Telugu, Bengali, Marathi, Gujarati, Arabic, Spanish, French, Portuguese, German, Japanese, Korean, Chinese, Romanized Hindi/Hinglish, etc.) completely into ${target.englishName}.
                    - Never leave mixed-language headlines (e.g. half-Hindi / half-English) untranslated.
                    - Translate labels like "Inferred", "News", "Verified Ref", "Trending", "upvotes", "comments", "points", "pts", "ups".
                    - If a news outlet name is in a foreign script, transliterate or translate it naturally into ${target.englishName} script.
                    - Keep global brand names (YouTube, Reddit, TikTok, Instagram, GitHub, Spotify, X, Hacker News, BALDTRENDS, Wikipedia), URLs, r/subreddit names, numbers, and emojis intact.
                    - Preserve the exact array length (${chunk.size}) and exact index order.
                    - Only if an item is already 100% pure ${target.englishName}, return it unchanged.$extraRule
                    Input JSON array:
                    $inputJson
                """.trimIndent()

                val jsonString = withTimeout(TRANSLATE_TIMEOUT_MS) {
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { part ->
                        buffer.append(part.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    false
                } else {
                    val arr = JSONObject(jsonString).optJSONArray("translations")
                    if (arr == null || arr.length() == 0) {
                        false
                    } else {
                        val limit = minOf(chunk.size, arr.length())
                        var stored = 0
                        for (i in 0 until limit) {
                            val translated = arr.optString(i).trim()
                            if (translated.isNotEmpty()) {
                                cache[cacheKey(target, chunk[i])] = translated
                                stored++
                            }
                        }
                        stored == chunk.size
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Translation batch timed out (size=${chunk.size}, lang=${target.code}, depth=$depth)")
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Translation batch failed (size=${chunk.size}, lang=${target.code}, depth=$depth): ${e.message}", e)
            false
        }

        if (!ok && depth < 2) {
            currentCoroutineContext().ensureActive()
            if (chunk.size >= 2) {
                val missing = chunk.filter {
                    val cached = cache[cacheKey(target, it)]
                    cached == null || (strictForeignPass && containsForeignScript(cached, target))
                }
                if (missing.isEmpty()) return
                val mid = (missing.size + 1) / 2
                coroutineScope {
                    val left = async { translateChunkWithRetry(missing.subList(0, mid), target, depth + 1, strictForeignPass) }
                    val right = if (mid < missing.size) {
                        async { translateChunkWithRetry(missing.subList(mid, missing.size), target, depth + 1, strictForeignPass) }
                    } else null
                    left.await()
                    right?.await()
                }
            } else {
                translateChunkWithRetry(chunk, target, depth + 1, strictForeignPass)
            }
        }
    }

    /**
     * Batch-translates [texts] into [target], reusing cached values and preserving exact order.
     * Runs small chunks concurrently with half-split retry plus a single strict follow-up pass if
     * any translated item still contains foreign script characters.
     */
    suspend fun translateBatch(
        texts: List<String>,
        target: AppLanguage,
        forceCheck: Boolean = false
    ): List<String> {
        if (texts.isEmpty()) return texts
        val toFetch = linkedSetOf<String>()

        texts.forEach { raw ->
            if (raw.isBlank()) return@forEach
            val cached = cache[cacheKey(target, raw)]
            if (cached == null || containsForeignScript(cached, target)) {
                if (needsTranslation(raw, target, forceCheck)) {
                    toFetch.add(raw)
                }
            }
        }

        if (toFetch.isNotEmpty()) {
            val chunks = toFetch.toList().chunked(BATCH_SIZE)
            coroutineScope {
                chunks.map { chunk ->
                    async { translateChunkWithRetry(chunk, target) }
                }.awaitAll()
            }
            // Single strict follow-up pass for any item that still contains foreign script characters.
            val stubborn = toFetch.filter { raw ->
                val translated = cache[cacheKey(target, raw)] ?: raw
                containsForeignScript(translated, target)
            }
            if (stubborn.isNotEmpty()) {
                coroutineScope {
                    stubborn.chunked(8).map { chunk ->
                        async { translateChunkWithRetry(chunk, target, depth = 1, strictForeignPass = true) }
                    }.awaitAll()
                }
            }
        }

        return texts.map { raw ->
            if (raw.isBlank()) raw else cache[cacheKey(target, raw)] ?: raw
        }
    }

    suspend fun translateText(text: String, target: AppLanguage, forceCheck: Boolean = false): String =
        translateBatch(listOf(text), target, forceCheck).firstOrNull() ?: text

    private fun collectTrendStrings(pool: MutableSet<String>, item: TrendItem) {
        if (item.title.isNotBlank()) pool.add(item.title)
        if (item.subtitle.isNotBlank()) pool.add(item.subtitle)
        if (item.relatedHeadline.isNotBlank()) pool.add(item.relatedHeadline)
        if (item.platform.isNotBlank()) pool.add(item.platform)
        if (shouldTranslateSource(item.source)) pool.add(item.source)
        if (shouldTranslateHint(item.trafficHint)) pool.add(item.trafficHint)
    }

    private fun mapTrend(t: TrendItem, map: Map<String, String>) = t.copy(
        title = map[t.title] ?: t.title,
        subtitle = map[t.subtitle] ?: t.subtitle,
        relatedHeadline = map[t.relatedHeadline] ?: t.relatedHeadline,
        platform = map[t.platform] ?: t.platform,
        source = map[t.source] ?: t.source,
        trafficHint = map[t.trafficHint] ?: t.trafficHint
    )

    suspend fun translateTrends(
        items: List<TrendItem>,
        target: AppLanguage,
        forceCheck: Boolean = false
    ): List<TrendItem> {
        if (items.isEmpty()) return items
        val pool = linkedSetOf<String>()
        items.forEach { collectTrendStrings(pool, it) }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck)
        val map = list.zip(translated).toMap()
        return items.map { mapTrend(it, map) }
    }

    suspend fun translateNews(
        stories: List<NewsStory>,
        target: AppLanguage,
        forceCheck: Boolean = false
    ): List<NewsStory> {
        if (stories.isEmpty()) return stories
        val pool = linkedSetOf<String>()
        stories.forEach { s ->
            if (s.title.isNotBlank()) pool.add(s.title)
            if (s.summary.isNotBlank()) pool.add(s.summary)
            if (shouldTranslateSource(s.source)) pool.add(s.source)
        }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck)
        val map = list.zip(translated).toMap()
        return stories.map { s ->
            s.copy(
                title = map[s.title] ?: s.title,
                summary = map[s.summary] ?: s.summary,
                source = map[s.source] ?: s.source
            )
        }
    }

    suspend fun translatePerson(
        profile: PersonProfile,
        target: AppLanguage,
        forceCheck: Boolean = false
    ): PersonProfile {
        val pool = linkedSetOf<String>()
        if (profile.description.isNotBlank()) pool.add(profile.description)
        if (profile.extract.isNotBlank()) pool.add(profile.extract)
        if (profile.knownFor.isNotBlank()) pool.add(profile.knownFor)
        profile.relatedNews.forEach { s ->
            if (s.title.isNotBlank()) pool.add(s.title)
            if (s.summary.isNotBlank()) pool.add(s.summary)
            if (shouldTranslateSource(s.source)) pool.add(s.source)
        }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck)
        val map = list.zip(translated).toMap()
        return profile.copy(
            description = map[profile.description] ?: profile.description,
            extract = map[profile.extract] ?: profile.extract,
            knownFor = map[profile.knownFor] ?: profile.knownFor,
            relatedNews = profile.relatedNews.map { s ->
                s.copy(
                    title = map[s.title] ?: s.title,
                    summary = map[s.summary] ?: s.summary,
                    source = map[s.source] ?: s.source
                )
            }
        )
    }

    suspend fun translateHomeFeed(feed: HomeFeedData, target: AppLanguage): HomeFeedData {
        val allTrends = feed.worldwideTrends + feed.countryTrends + feed.fastestGrowing +
            feed.viralMemes + feed.popularDiscussions + feed.techHighlights
        val allNews = feed.trendingPersonalities + feed.latestNews

        val pool = linkedSetOf<String>()
        allTrends.forEach { collectTrendStrings(pool, it) }
        allNews.forEach { s ->
            if (s.title.isNotBlank()) pool.add(s.title)
            if (s.summary.isNotBlank()) pool.add(s.summary)
            if (shouldTranslateSource(s.source)) pool.add(s.source)
        }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck = true)
        val map = list.zip(translated).toMap()

        fun mapNews(s: NewsStory) = s.copy(
            title = map[s.title] ?: s.title,
            summary = map[s.summary] ?: s.summary,
            source = map[s.source] ?: s.source
        )

        return feed.copy(
            worldwideTrends = feed.worldwideTrends.map { mapTrend(it, map) },
            countryTrends = feed.countryTrends.map { mapTrend(it, map) },
            fastestGrowing = feed.fastestGrowing.map { mapTrend(it, map) },
            viralMemes = feed.viralMemes.map { mapTrend(it, map) },
            popularDiscussions = feed.popularDiscussions.map { mapTrend(it, map) },
            trendingPersonalities = feed.trendingPersonalities.map(::mapNews),
            latestNews = feed.latestNews.map(::mapNews),
            techHighlights = feed.techHighlights.map { mapTrend(it, map) }
        )
    }

    suspend fun translateBriefing(data: DailyBriefingData, target: AppLanguage): DailyBriefingData {
        val allTrends = data.worldwideTop + data.countryTop + data.instagramTop +
            data.tiktokTop + data.youtubeTop + data.redditTop + data.internetSlang
        val allNews = data.importantNews + data.viralPersonalities + data.majorDevelopments

        val pool = linkedSetOf<String>()
        allTrends.forEach { collectTrendStrings(pool, it) }
        allNews.forEach { s ->
            if (s.title.isNotBlank()) pool.add(s.title)
            if (s.summary.isNotBlank()) pool.add(s.summary)
            if (shouldTranslateSource(s.source)) pool.add(s.source)
        }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck = true)
        val map = list.zip(translated).toMap()

        fun mapNews(s: NewsStory) = s.copy(
            title = map[s.title] ?: s.title,
            summary = map[s.summary] ?: s.summary,
            source = map[s.source] ?: s.source
        )

        return data.copy(
            worldwideTop = data.worldwideTop.map { mapTrend(it, map) },
            countryTop = data.countryTop.map { mapTrend(it, map) },
            instagramTop = data.instagramTop.map { mapTrend(it, map) },
            tiktokTop = data.tiktokTop.map { mapTrend(it, map) },
            youtubeTop = data.youtubeTop.map { mapTrend(it, map) },
            redditTop = data.redditTop.map { mapTrend(it, map) },
            importantNews = data.importantNews.map(::mapNews),
            viralPersonalities = data.viralPersonalities.map(::mapNews),
            internetSlang = data.internetSlang.map { mapTrend(it, map) },
            majorDevelopments = data.majorDevelopments.map(::mapNews)
        )
    }

    suspend fun translateCrossPlatformReport(
        report: CrossPlatformTopicReport,
        target: AppLanguage
    ): CrossPlatformTopicReport {
        val pool = linkedSetOf<String>()
        report.matches.forEach { m ->
            m.items.forEach { collectTrendStrings(pool, it) }
        }
        report.earliestObserved?.let { collectTrendStrings(pool, it) }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck = true)
        val map = list.zip(translated).toMap()

        return report.copy(
            matches = report.matches.map { m ->
                CrossPlatformMatch(platform = m.platform, items = m.items.map { mapTrend(it, map) })
            },
            earliestObserved = report.earliestObserved?.let { mapTrend(it, map) }
        )
    }

    suspend fun translateSavedItems(items: List<SavedItemRecord>, target: AppLanguage): List<SavedItemRecord> {
        if (items.isEmpty()) return items
        val pool = linkedSetOf<String>()
        items.forEach { item ->
            if (item.title.isNotBlank()) pool.add(item.title)
            if (item.subtitle.isNotBlank()) pool.add(item.subtitle)
            if (item.platform.isNotBlank()) pool.add(item.platform)
            if (shouldTranslateSource(item.source)) pool.add(item.source)
            if (item.content.isNotBlank()) pool.add(item.content.take(450))
        }
        val list = pool.toList()
        val translated = translateBatch(list, target, forceCheck = true)
        val map = list.zip(translated).toMap()
        return items.map { item ->
            val shortContent = item.content.take(450)
            item.copy(
                title = map[item.title] ?: item.title,
                subtitle = map[item.subtitle] ?: item.subtitle,
                platform = map[item.platform] ?: item.platform,
                source = map[item.source] ?: item.source,
                content = map[shortContent] ?: item.content
            )
        }
    }
}
