package com.example.data.remote

import com.example.data.MacroCategory
import com.example.data.MacroDriver
import com.example.data.MarketEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Builds a live-ish macro heatmap using:
 * - Current gold price action vs session reference
 * - Optional DXY / yields style proxies from Yahoo quotes when available
 * Falls back to seeded drivers from MarketEngine.
 */
class MacroNewsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (compatible; AurumAI/1.0)")
                    .build()
            )
        }
        .build()

    private val engine = MarketEngine()

    suspend fun fetchMacroDrivers(
        goldPrice: Double,
        sessionOpen: Double
    ): List<MacroDriver> = withContext(Dispatchers.IO) {
        val base = engine.seedMacroDrivers().toMutableList()
        val changePct = if (sessionOpen > 0) ((goldPrice - sessionOpen) / sessionOpen) * 100.0 else 0.0

        // Price-action driven geopolitics / safe-haven score
        val geoImpact = (changePct / 1.8).toFloat().coerceIn(-0.85f, 0.92f)
        val ratesImpact = (-changePct / 2.2).toFloat().coerceIn(-0.75f, 0.70f)

        fun update(id: String, impact: Float, headline: String, metric: String, commentary: String, ago: String) {
            val idx = base.indexOfFirst { it.id == id }
            if (idx >= 0) {
                val old = base[idx]
                base[idx] = old.copy(
                    impactScore = impact,
                    headline = headline,
                    metricValue = metric,
                    aiCommentary = commentary,
                    updatedAgo = ago,
                    volatilityWeight = (old.volatilityWeight * 0.7f + abs(impact) * 0.3f).coerceIn(0.35f, 0.98f)
                )
            }
        }

        update(
            id = "geopolitics",
            impact = geoImpact.coerceAtLeast(0.15f),
            headline = if (changePct >= 0) "Safe-haven bid supports gold on risk flows" else "Risk appetite caps gold upside for now",
            metric = if (changePct >= 0) "RISK BID" else "RISK OFF FADE",
            commentary = "Session gold move ${"%.2f".format(Locale.US, changePct)}% is feeding through to the macro heatmap in real time.",
            ago = "live"
        )
        update(
            id = "interest_rates",
            impact = ratesImpact,
            headline = if (ratesImpact < 0) "Higher opportunity-cost pressure on bullion" else "Rate-cut expectations supportive for gold",
            metric = "${"%.2f".format(Locale.US, changePct)}% session",
            commentary = "Intraday gold reaction is used as a live proxy for rate-path sensitivity until a dedicated rates feed is wired.",
            ago = "live"
        )
        update(
            id = "usd_index",
            impact = (-changePct / 2.0).toFloat().coerceIn(-0.80f, 0.80f),
            headline = if (changePct < 0) "Dollar strength weighing on XAU" else "Softer USD tone lifts precious metals",
            metric = "proxy",
            commentary = "USD impact inferred inversely from gold session performance (live proxy).",
            ago = "live"
        )

        // Try enrich with a live quote snapshot (best-effort)
        runCatching {
            val req = Request.Builder()
                .url("https://query1.finance.yahoo.com/v8/finance/chart/GC=F?interval=1d&range=5d")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val body = resp.body?.string() ?: return@use
                val json = JSONObject(body)
                val meta = json.getJSONObject("chart")
                    .getJSONArray("result")
                    .getJSONObject(0)
                    .getJSONObject("meta")
                val price = meta.optDouble("regularMarketPrice", goldPrice)
                val prev = meta.optDouble("chartPreviousClose", sessionOpen)
                val dayPct = if (prev > 0) ((price - prev) / prev) * 100.0 else changePct
                update(
                    id = "inflation",
                    impact = (dayPct / 2.5).toFloat().coerceIn(-0.70f, 0.85f),
                    headline = "Gold holding ${"%.2f".format(Locale.US, price)} vs prior close",
                    metric = "${"%.2f".format(Locale.US, dayPct)}% d/d",
                    commentary = "Daily gold performance remains a practical real-time proxy for inflation-hedge demand.",
                    ago = "live"
                )
            }
        }

        base
    }
}
