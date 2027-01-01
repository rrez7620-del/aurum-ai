package com.example.data

import java.util.Locale

object NewsLocalizer {
    fun displayTitle(item: LiveNewsItem, preferPersian: Boolean): String {
        if (!preferPersian) return item.title
        return translateHeadline(item.title, item.category, item.impactScore)
    }

    fun displayMeta(item: LiveNewsItem, preferPersian: Boolean): String {
        val ago = if (preferPersian) item.publishedAgo
            .replace("m ago", " دقیقه پیش")
            .replace("h ago", " ساعت پیش")
            .replace("d ago", " روز پیش")
            .replace("now", "اکنون")
        else item.publishedAgo
        return if (preferPersian) "${item.source} · $ago" else "${item.source} · $ago"
    }

    private fun translateHeadline(title: String, category: MacroCategory, impact: Float): String {
        val t = title.lowercase(Locale.US)
        val catFa = when (category) {
            MacroCategory.INTEREST_RATES -> "نرخ بهره"
            MacroCategory.INFLATION -> "تورم"
            MacroCategory.GEOPOLITICS -> "ژئوپولیتیک"
            MacroCategory.CENTRAL_BANKS -> "بانک‌های مرکزی"
            MacroCategory.USD_INDEX -> "شاخص دلار"
            MacroCategory.REAL_YIELDS -> "بازده واقعی"
        }
        val direction = when {
            impact >= 0.35f -> "حمایت از طلا"
            impact <= -0.35f -> "فشار روی طلا"
            else -> "تأثیر مختلط"
        }
        // Keep recognizable keywords in Persian framing
        val topic = when {
            "fed" in t || "federal reserve" in t -> "فدرال رزرو"
            "ecb" in t -> "بانک مرکزی اروپا"
            "inflation" in t || "cpi" in t -> "تورم"
            "rate cut" in t -> "کاهش نرخ بهره"
            "rate hike" in t -> "افزایش نرخ بهره"
            "gold" in t || "bullion" in t -> "بازار طلا"
            "dollar" in t || "usd" in t -> "دلار آمریکا"
            "war" in t || "attack" in t || "geopolit" in t -> "تنش ژئوپولیتیک"
            "yield" in t || "treasury" in t -> "بازده اوراق"
            else -> catFa
        }
        return "$topic: $direction — ${title.take(72)}"
    }
}
