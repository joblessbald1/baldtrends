package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.local.CustomApiFormat
import com.example.data.local.CustomApiSource
import com.example.data.model.DataVerification
import com.example.data.model.TrendCategory
import com.example.data.model.TrendItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private const val TAG = "CustomApiFetcher"
private const val USER_AGENT = "android:com.aistudio.baldtrends.kqzmvp:v1.0 (custom-feed)"

data class CustomApiFetchResult(
    val success: Boolean,
    val items: List<TrendItem>,
    val httpCode: Int = 0,
    val latencyMs: Long = 0L,
    val message: String
)

/**
 * Validates and fetches user-added HTTPS RSS/Atom feeds and JSON APIs.
 * Enforces HTTPS-only and blocks loopback, link-local, metadata, and private IP ranges.
 */
object CustomApiFetcher {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /**
     * Returns an error message string if the URL is unsafe or invalid, or null if acceptable.
     */
    fun validatePublicHttpsUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return "Enter a website feed link starting with https://."
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return "That URL is not formatted properly."
        }
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "https") return "Only HTTPS (https://) URLs are allowed for security."
        val host = uri.host?.lowercase(Locale.US)?.trim()
        if (host.isNullOrBlank()) return "URL must include a valid domain name."
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return "Local or internal network addresses are not allowed."
        }
        if (isDisallowedIpLiteral(host)) {
            return "Private, loopback, or metadata IP addresses are not allowed."
        }
        return null
    }

    private fun isDisallowedIpLiteral(host: String): Boolean {
        val stripped = host.removePrefix("[").removeSuffix("]")
        val isIpLike = stripped.matches(Regex("^[0-9.]+$")) || stripped.contains(":")
        if (!isIpLike) return false
        return try {
            val addr = InetAddress.getByName(stripped)
            isPrivateOrReserved(addr)
        } catch (_: Exception) {
            true
        }
    }

    private fun isPrivateOrReserved(addr: InetAddress): Boolean {
        if (addr.isLoopbackAddress || addr.isAnyLocalAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isMulticastAddress) {
            return true
        }
        if (addr is Inet4Address) {
            val b = addr.address
            val first = b[0].toInt() and 0xFF
            val second = b[1].toInt() and 0xFF
            // 100.64.0.0/10 carrier-grade NAT, 169.254.0.0/16 metadata/link-local
            if (first == 100 && second in 64..127) return true
            if (first == 169 && second == 254) return true
            if (first == 0) return true
        }
        if (addr is Inet6Address) {
            val b = addr.address
            val first = b[0].toInt() and 0xFF
            if (first and 0xFE == 0xFC) return true // Unique local fc00::/7
        }
        return false
    }

    private fun checkResolvedHostIsPublic(url: String): String? {
        val host = try { URI(url.trim()).host } catch (_: Exception) { null }
        if (host.isNullOrBlank()) return "URL must include a valid domain name."
        return try {
            val resolved = InetAddress.getAllByName(host)
            if (resolved.any { isPrivateOrReserved(it) }) {
                "Blocked: endpoint resolves to a private or local network address."
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetch(source: CustomApiSource, apiKey: String?): CustomApiFetchResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            var currentUrl = source.url.trim()
            val originalHost = try { URI(currentUrl).host?.lowercase(Locale.US) } catch (_: Exception) { null }
            val maxRedirects = 3

            try {
                for (hop in 0..maxRedirects) {
                    val validationError = validatePublicHttpsUrl(currentUrl)
                    if (validationError != null) {
                        return@withContext CustomApiFetchResult(
                            success = false,
                            items = emptyList(),
                            message = validationError
                        )
                    }
                    val dnsError = checkResolvedHostIsPublic(currentUrl)
                    if (dnsError != null) {
                        return@withContext CustomApiFetchResult(
                            success = false,
                            items = emptyList(),
                            message = dnsError
                        )
                    }

                    val reqBuilder = Request.Builder()
                        .url(currentUrl)
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json, application/rss+xml, application/atom+xml, application/xml, text/xml, */*")

                    // Only send user API key to the original configured host, never across third-party redirects
                    val currentHost = try { URI(currentUrl).host?.lowercase(Locale.US) } catch (_: Exception) { null }
                    if (currentHost == originalHost && !apiKey.isNullOrBlank() && source.authHeaderName.isNotBlank()) {
                        val headerName = source.authHeaderName.trim()
                        val value = source.authHeaderPrefix + apiKey.trim()
                        if (headerName.matches(Regex("^[A-Za-z0-9-]+$"))) {
                            reqBuilder.header(headerName, value)
                        }
                    }

                    client.newCall(reqBuilder.build()).execute().use { response ->
                        val latency = System.currentTimeMillis() - start
                        val code = response.code
                        if (code in setOf(301, 302, 303, 307, 308)) {
                            val loc = response.header("Location").orEmpty()
                            if (loc.isBlank() || hop == maxRedirects) {
                                return@withContext CustomApiFetchResult(
                                    success = false,
                                    items = emptyList(),
                                    httpCode = code,
                                    latencyMs = latency,
                                    message = "Too many redirects or missing redirect target."
                                )
                            }
                            currentUrl = try {
                                URI(currentUrl).resolve(loc).toString()
                            } catch (_: Exception) {
                                return@withContext CustomApiFetchResult(
                                    success = false,
                                    items = emptyList(),
                                    httpCode = code,
                                    latencyMs = latency,
                                    message = "Endpoint redirected to an invalid URL."
                                )
                            }
                            return@use
                        }
                        if (!response.isSuccessful) {
                            val hint = when (code) {
                                401, 403 -> "Authentication required or key rejected (HTTP $code)."
                                404 -> "Endpoint not found (HTTP 404)."
                                429 -> "Rate limited by provider (HTTP 429)."
                                else -> "Endpoint returned HTTP $code."
                            }
                            return@withContext CustomApiFetchResult(
                                success = false,
                                items = emptyList(),
                                httpCode = code,
                                latencyMs = latency,
                                message = hint
                            )
                        }
                        val body = response.body?.string().orEmpty()
                        if (body.isBlank()) {
                            return@withContext CustomApiFetchResult(
                                success = false,
                                items = emptyList(),
                                httpCode = code,
                                latencyMs = latency,
                                message = "Endpoint returned an empty response."
                            )
                        }

                    val contentType = response.header("Content-Type").orEmpty().lowercase(Locale.US)
                    val trimmed = body.trimStart()
                    val parseAsXml = when (source.format) {
                        CustomApiFormat.RSS -> true
                        CustomApiFormat.JSON -> false
                        CustomApiFormat.AUTO -> {
                            contentType.contains("xml") || contentType.contains("rss") ||
                                contentType.contains("atom") || trimmed.startsWith("<")
                        }
                    }

                    val items = if (parseAsXml) {
                        parseRssOrAtom(body, source)
                    } else {
                        parseGenericJson(body, source)
                    }.take(18)

                    if (items.isEmpty()) {
                        return@withContext CustomApiFetchResult(
                            success = true,
                            items = emptyList(),
                            httpCode = code,
                            latencyMs = latency,
                            message = "Connected (HTTP $code), but no recognizable items were found."
                        )
                    } else {
                        return@withContext CustomApiFetchResult(
                            success = true,
                            items = items,
                            httpCode = code,
                            latencyMs = latency,
                            message = "Connected · ${items.size} live items (${latency}ms)"
                        )
                    }
                    }
                }
                CustomApiFetchResult(
                    success = false,
                    items = emptyList(),
                    latencyMs = System.currentTimeMillis() - start,
                    message = "Too many redirects."
                )
            } catch (e: Exception) {
                Log.w(TAG, "Custom API request failed for ${source.name}")
                CustomApiFetchResult(
                    success = false,
                    items = emptyList(),
                    latencyMs = System.currentTimeMillis() - start,
                    message = e.localizedMessage ?: "Connection failed."
                )
            }
        }

    private fun safeItemUrl(raw: String): String {
        val t = raw.trim()
        return if (t.startsWith("https://", ignoreCase = true) || t.startsWith("http://", ignoreCase = true)) {
            t
        } else ""
    }

    private fun stripHtml(input: String): String =
        input.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun parseRssOrAtom(xml: String, source: CustomApiSource): List<TrendItem> {
        val results = mutableListOf<TrendItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideItem = false
            var title = ""
            var link = ""
            var desc = ""
            var pubDate = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                val tag = parser.name?.lowercase(Locale.US).orEmpty()
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                            title = ""
                            link = ""
                            desc = ""
                            pubDate = ""
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = runCatching { parser.nextText() }.getOrDefault("")
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = if (!href.isNullOrBlank()) href else runCatching { parser.nextText() }.getOrDefault("")
                                }
                                "description", "summary", "content" -> {
                                    if (desc.isBlank()) {
                                        desc = runCatching { parser.nextText() }.getOrDefault("")
                                    }
                                }
                                "pubdate", "published", "updated" -> {
                                    if (pubDate.isBlank()) {
                                        pubDate = runCatching { parser.nextText() }.getOrDefault("")
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if ((tag == "item" || tag == "entry") && insideItem) {
                            insideItem = false
                            val cleanTitle = stripHtml(title)
                            if (cleanTitle.isNotBlank()) {
                                results.add(
                                    TrendItem(
                                        id = "custom_${source.id}_${results.size}",
                                        title = cleanTitle,
                                        subtitle = stripHtml(desc).take(200),
                                        source = source.name,
                                        platform = source.name,
                                        country = "CUSTOM",
                                        url = safeItemUrl(link),
                                        publishedAtMillis = parseDateMillis(pubDate),
                                        trafficHint = "Custom RSS",
                                        trafficScore = 50,
                                        isEstimatedPopularity = true,
                                        category = TrendCategory.WORLDWIDE,
                                        verification = DataVerification.PUBLIC_OBSERVED
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.w(TAG, "XML parse error for ${source.name}")
        }
        return results
    }

    private fun parseGenericJson(raw: String, source: CustomApiSource): List<TrendItem> {
        val array = try {
            val t = raw.trimStart()
            if (t.startsWith("[")) {
                JSONArray(t)
            } else {
                val obj = JSONObject(t)
                val candidates = listOf("items", "articles", "data", "results", "entries", "stories", "posts", "trends", "top")
                var found: JSONArray? = null
                for (key in candidates) {
                    val arr = obj.optJSONArray(key)
                    if (arr != null && arr.length() > 0) {
                        found = arr
                        break
                    }
                }
                found ?: JSONArray()
            }
        } catch (_: Exception) {
            return emptyList()
        }

        val items = mutableListOf<TrendItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = firstNonBlank(obj, "title", "headline", "full_name", "name", "query")
            if (title.isBlank()) continue
            val desc = firstNonBlank(obj, "description", "summary", "excerpt", "selftext", "body")
            val link = firstNonBlank(obj, "url", "html_url", "link", "permalink", "canonical_url")
            val dateStr = firstNonBlank(obj, "publishedAt", "published_at", "created_at", "updated_at", "pubDate", "date")
            val stars = obj.optInt("stargazers_count", obj.optInt("positive_reactions_count", obj.optInt("score", 0)))
            val trafficHint = when {
                stars > 0 -> "$stars engagement"
                else -> "Custom API"
            }

            items.add(
                TrendItem(
                    id = "custom_${source.id}_$i",
                    title = stripHtml(title).take(160),
                    subtitle = stripHtml(desc).take(220),
                    source = source.name,
                    platform = source.name,
                    country = "CUSTOM",
                    url = safeItemUrl(link),
                    publishedAtMillis = parseDateMillis(dateStr),
                    trafficHint = trafficHint,
                    trafficScore = if (stars > 0) stars.coerceAtMost(9999) else 40,
                    isEstimatedPopularity = true,
                    category = TrendCategory.WORLDWIDE,
                    verification = DataVerification.PUBLIC_OBSERVED
                )
            )
        }
        return items
    }

    private fun firstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = obj.optString(k, "").trim()
            if (v.isNotBlank() && v != "null") return v
        }
        return ""
    }

    private fun parseDateMillis(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val parsed = sdf.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }
}
