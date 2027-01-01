package com.example.data.remote

import com.example.data.LiveNewsItem
import com.example.data.MacroCategory
import com.example.data.MacroDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Live gold-relevant headlines via Yahoo Finance search/news endpoints.
 * Scores impact for the heatmap and maps into MacroDriver tiles.
 */
class LiveNewsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (compatible; AurumAI/1.0)")
                    .build()
            )
        }
        .build()

    suspend fun fetchGoldNews(): Result<List<LiveNewsItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val urls = listOf(
                "https://query1.finance.yahoo.com/v1/finance/search?q=gold%20XAU&newsCount=12&quotesCount=0",
                "https://query2.finance.yahoo.com/v1/finance/search?q=Federal%20Reserve%20gold&newsCount=8&quotesCount=0"
            )
            val items = LinkedHashMap<String, LiveNewsItem>()
            for (url in urls) {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use
                    val body = resp.body?.string() ?: return@use
                    val json = JSONObject(body)
                    val news = json.optJSONArray("news") ?: return@use
                    for (i in 0 until news.length()) {
                        val n = news.getJSONObject(i)
                        val title = n.optString("title").ifBlank { continue }
                        val uuid = n.optString("uuid", title.hashCode().toString())
                        if (items.containsKey(uuid)) continue
                        val publisher = n.optJSONObject("publisher")?.optString("displayName")
                            ?: n.optString("publisher", "Yahoo Finance")
                        val ts = n.optLong("providerPublishTime", 0L)
                        val ago = if (ts > 0) relativeAgo(ts * 1000) else "recent"
                        val (cat, impact) = scoreHeadline(title)
                        items[uuid] = LiveNewsItem(
                            id = uuid,
                            title = title,
                            source = publisher,
                            publishedAgo = ago,
                            impactScore = impact,
                            category = cat,
                            summary = title
                        )
                    }
                }
            }
            items.values.sortedByDescending { abs(it.impactScore) }.take(12)
        }
    }

    fun toMacroDrivers(news: List<LiveNewsItem>, existing: List<MacroDriver>): List<MacroDriver> {
        if (news.isEmpty()) return existing
        val byCat = news.groupBy { it.category }
        return existing.map { driver ->
            val related = byCat[driver.category].orEmpty()
            if (related.isEmpty()) driver
            else {
                val top = related.maxBy { abs(it.impactScore) }
                val avgImpact = related.map { it.impactScore }.average().toFloat()
                driver.copy(
                    headline = top.title.take(96),
                    metricValue = top.publishedAgo,
                    impactScore = (avgImpact * 0.7f + driver.impactScore * 0.3f).coerceIn(-0.98f, 0.98f),
                    volatilityWeight = (0.55f + abs(avgImpact) * 0.4f).coerceIn(0.4f, 0.98f),
                    updatedAgo = top.publishedAgo,
                    aiCommentary = "${top.source}: ${top.title}"
                )
            }
        }
    }

    private fun scoreHeadline(title: String): Pair<MacroCategory, Float> {
        val t = title.lowercase(Locale.US)
        return when {
            listOf("rate cut", "dovish", "qe", "stimulus", "recession fear").any { it in t } ->
                MacroCategory.INTEREST_RATES to 0.72f
            listOf("rate hike", "hawkish", "tightening", "hot ppi", "hot cpi").any { it in t } ->
                MacroCategory.INTEREST_RATES to -0.68f
            listOf("inflation", "cpi", "ppi").any { it in t } ->
                MacroCategory.INFLATION to if ("cool" in t || "soft" in t) 0.55f else -0.35f
            listOf("war", "attack", "geopolit", "sanction", "conflict", "missile").any { it in t } ->
                MacroCategory.GEOPOLITICS to 0.82f
            listOf("central bank", "reserve", "imf", "ecb", "fed ").any { it in t } ->
                MacroCategory.CENTRAL_BANKS to 0.45f
            listOf("dollar", "dxy", "usd ").any { it in t } ->
                MacroCategory.USD_INDEX to if ("weak" in t || "fall" in t) 0.55f else -0.5f
            listOf("yield", "treasury", "bond").any { it in t } ->
                MacroCategory.REAL_YIELDS to if ("fall" in t || "drop" in t) 0.5f else -0.55f
            listOf("gold", "bullion", "xau").any { it in t } ->
                MacroCategory.GEOPOLITICS to if ("surge" in t || "rally" in t || "high" in t) 0.65f else 0.2f
            else -> MacroCategory.GEOPOLITICS to 0.15f
        }
    }

    private fun relativeAgo(epochMs: Long): String {
        val diff = System.currentTimeMillis() - epochMs
        val mins = diff / 60_000
        return when {
            mins < 1 -> "now"
            mins < 60 -> "${mins}m ago"
            mins < 60 * 24 -> "${mins / 60}h ago"
            else -> "${mins / (60 * 24)}d ago"
        }
    }
}
