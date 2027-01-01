package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiAnalysisState
import com.example.data.TradeSide
import com.example.ui.TradingUiState
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoTextStyles
import com.example.ui.theme.VazirFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Astra-inspired command center: dense ops dashboard for Aurum gold desk.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandCenterScreen(
    state: TradingUiState,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val fa = state.preferPersian
    val ai = (state.aiState as? AiAnalysisState.Ready)?.intelligence
    val open = state.openPositions
    val wins = state.closedTrades.count { (it.realizedPnl ?: 0.0) > 0 }
    val losses = state.closedTrades.count { (it.realizedPnl ?: 0.0) < 0 }
    val clock = remember {
        SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ——— Top command bar ———
        Surface(
            color = Color(0xFF0A0E14),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF2A2110))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(Color(0xFFF2C14E), Color(0xFF6B4E12)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF110D03), modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "AURUM  Command",
                        fontFamily = VazirFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = colors.goldBright
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (state.isLiveFeed) colors.bullBright else colors.neutral)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.isLiveFeed) "running · $clock" else "sim · $clock",
                            style = MonoTextStyles.MicroBadge,
                            color = colors.textMuted
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        PriceFormat.usd(state.equity),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colors.goldBright
                    )
                    Text(
                        if (fa) "اکوئیتی مجازی" else "PAPER EQUITY",
                        style = MonoTextStyles.MicroBadge,
                        color = colors.textMuted
                    )
                }
            }
        }

        // Stats strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                StatChip(if (fa) "معاملات" else "TRADES", "${state.closedTrades.size}", colors.cyanBright)
            }
            Box(Modifier.weight(1f)) {
                StatChip(if (fa) "برد" else "WINS", "$wins", colors.bullBright)
            }
            Box(Modifier.weight(1f)) {
                StatChip(if (fa) "باخت" else "LOSS", "$losses", colors.bearBright)
            }
            Box(Modifier.weight(1f)) {
                StatChip("SP2L", "${state.sp2lSetups.size}", colors.goldBright)
            }
        }

        // Agent modules
        Text(
            if (fa) "عامل‌های فعال" else "AGENTS · ONLINE",
            style = MaterialTheme.typography.labelMedium,
            color = colors.gold,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AgentCard(
                Icons.Rounded.Speed,
                if (fa) "اسکنر" else "SCANNER",
                if (fa) "ستاپ‌های SP2L" else "SP2L setups",
                "${state.sp2lSetups.size} live",
                state.sp2lSetups.isNotEmpty()
            )
            AgentCard(
                Icons.Rounded.Shield,
                if (fa) "ماکرو" else "MACRO",
                if (fa) "اخبار اثرگذار" else "impact news",
                "${state.liveNews.size} items",
                state.liveNews.isNotEmpty()
            )
            AgentCard(
                Icons.Rounded.Bolt,
                if (fa) "سایزر" else "SIZER",
                if (fa) "لات سفارش" else "order lot",
                String.format(Locale.US, "%.2f", state.orderLotSize),
                true
            )
            AgentCard(
                Icons.Rounded.SmartToy,
                if (fa) "ربات" else "ROBOT",
                if (fa) "گرید مجازی" else "paper grid",
                if (state.gridRobotEnabled) "ON L${state.gridLayerCount}" else "OFF",
                state.gridRobotEnabled
            )
            AgentCard(
                Icons.Rounded.Timeline,
                if (fa) "اکوئیتی" else "EQUITY",
                if (fa) "سود شناور" else "floating",
                PriceFormat.signedUsd(state.unrealizedPnl),
                true
            )
            AgentCard(
                Icons.Rounded.CandlestickChart,
                if (fa) "اجرا" else "EXEC",
                if (fa) "پوزیشن باز" else "open pos",
                "${open.size}",
                open.isNotEmpty()
            )
        }

        // Live flow constellation
        Surface(
            color = Color(0xFF070A10),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF1E2A3C))
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.goldBright)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (fa) "جریان زنده · لینک‌های بازار" else "LIVE FLOW · MARKET LINKS",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (state.isLiveFeed) state.feedSource else "SIM",
                        style = MonoTextStyles.MicroBadge,
                        color = colors.cyanBright
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF05070C))
                ) {
                    FlowConstellation(
                        nodes = listOf(
                            "XAU" to state.currentSpotPrice,
                            "SP2L" to state.sp2lSetups.size.toDouble(),
                            "AI" to (ai?.confidencePercent ?: 50).toDouble(),
                            "NEWS" to state.liveNews.size.toDouble(),
                            "GRID" to state.gridLayerCount.toDouble(),
                            "POS" to open.size.toDouble()
                        ),
                        gold = colors.goldBright,
                        cyan = colors.cyanBright
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        MiniMetric(if (fa) "مسدود" else "BLOCKED", "0", colors.bearBright)
                    }
                    Box(Modifier.weight(1f)) {
                        MiniMetric(if (fa) "تخصیص" else "ALLOC", "${(state.usedMargin / state.equity.coerceAtLeast(1.0) * 100).toInt().coerceIn(0, 99)}%", colors.gold)
                    }
                    Box(Modifier.weight(1f)) {
                        MiniMetric("P&L", PriceFormat.signedUsd(state.unrealizedPnl + state.totalRealizedPnl), colors.bullBright)
                    }
                }
            }
        }

        // Mini price path + OHLC strip
        Surface(
            color = Color(0xFF070A10),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF1E2A3C))
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "XAU/USD",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.goldBright,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(state.timeframe.name, style = MonoTextStyles.MicroBadge, color = colors.textMuted)
                    Spacer(Modifier.weight(1f))
                    Text(
                        PriceFormat.usd(state.currentSpotPrice),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (state.changeAbs >= 0) colors.bullBright else colors.bearBright,
                        fontSize = 14.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
                Sparkline(state.candles.takeLast(40).map { it.close }, colors.goldBright, colors.bull, colors.bear)
                Spacer(Modifier.height(6.dp))
                Text(
                    ai?.summary?.take(120)
                        ?: if (fa) "موتور AI در حال پایش ساختار بازار است." else "AI engine monitoring market structure.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Trade log
        Surface(
            color = Color(0xFF070A10),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF1E2A3C))
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (fa) "لاگ معاملات" else "TRADE LOG",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.goldBright,
                    fontWeight = FontWeight.Bold
                )
                val log = (state.openPositions + state.closedTrades.takeLast(8).reversed()).take(8)
                if (log.isEmpty()) {
                    Text(
                        if (fa) "هنوز معامله‌ای ثبت نشده." else "No trades yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                } else {
                    log.forEach { tr ->
                        val side = if (tr.side == TradeSide.LONG) "BUY" else "SELL"
                        val status = if (tr.isOpen) (if (fa) "باز" else "OPEN") else (if (fa) "بسته" else "CLOSED")
                        val pnl = if (tr.isOpen) tr.unrealizedPnl(state.bidPrice, state.askPrice) else (tr.realizedPnl ?: 0.0)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF0E1420))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                side,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (tr.side == TradeSide.LONG) colors.bullBright else colors.bearBright,
                                modifier = Modifier.width(40.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "XAU · ${String.format(Locale.US, "%.2f", tr.lotSize)} · $status",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary
                                )
                                Text(
                                    PriceFormat.usd(tr.entryPrice),
                                    style = MonoTextStyles.MicroBadge,
                                    color = colors.textMuted
                                )
                            }
                            Text(
                                PriceFormat.signedUsd(pnl),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (pnl >= 0) colors.bullBright else colors.bearBright
                            )
                        }
                    }
                }
            }
        }

        // Session result
        Surface(
            color = Color(0xFF0C1018),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.35f))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (fa) "نتیجه سشن" else "SESSION RESULT",
                        style = MonoTextStyles.MicroBadge,
                        color = colors.textMuted
                    )
                    Text(
                        PriceFormat.signedUsd(state.totalRealizedPnl),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = if (state.totalRealizedPnl >= 0) colors.bullBright else colors.bearBright
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (fa) "نرخ برد ${state.winRatePct}%" else "Win rate ${state.winRatePct}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Text(
                        if (state.gridRobotEnabled) (if (fa) "ربات فعال" else "ROBOT ACTIVE")
                        else (if (fa) "دستی" else "MANUAL"),
                        style = MonoTextStyles.MicroBadge,
                        color = colors.goldBright
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatChip(label: String, value: String, accent: Color) {
    val colors = AurumTokens.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0C111A))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MonoTextStyles.MicroBadge, color = colors.textMuted)
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = accent)
    }
}

@Composable
private fun AgentCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: String,
    active: Boolean
) {
    val colors = AurumTokens.colors
    Row(
        Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0B1018))
            .border(1.dp, if (active) colors.gold.copy(alpha = 0.45f) else Color(0xFF1A2333), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (active) colors.goldBright else colors.textMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, fontFamily = VazirFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = colors.textPrimary)
            Text(subtitle, style = MonoTextStyles.MicroBadge, color = colors.textMuted, maxLines = 1)
            Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = if (active) colors.goldBright else colors.textSecondary)
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, accent: Color) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0C121C))
            .padding(8.dp)
    ) {
        Text(label, style = MonoTextStyles.MicroBadge, color = AurumTokens.colors.textMuted)
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = accent)
    }
}

@Composable
private fun Sparkline(closes: List<Double>, gold: Color, bull: Color, bear: Color) {
    if (closes.size < 2) {
        Spacer(Modifier.height(72.dp))
        return
    }
    val up = closes.last() >= closes.first()
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        val min = closes.minOrNull() ?: 0.0
        val max = closes.maxOrNull() ?: 1.0
        val range = (max - min).coerceAtLeast(1e-6)
        val path = Path()
        closes.forEachIndexed { i, v ->
            val x = size.width * i / (closes.size - 1).coerceAtLeast(1)
            val y = size.height - ((v - min) / range * size.height).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = if (up) bull else bear, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        // last point glow
        val lx = size.width
        val ly = size.height - ((closes.last() - min) / range * size.height).toFloat()
        drawCircle(gold.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = Offset(lx, ly))
        drawCircle(gold, radius = 3.dp.toPx(), center = Offset(lx, ly))
    }
}

@Composable
private fun FlowConstellation(
    nodes: List<Pair<String, Double>>,
    gold: Color,
    cyan: Color
) {
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.32f
        val n = nodes.size.coerceAtLeast(1)
        val pts = nodes.mapIndexed { i, pair ->
            val a = (i.toFloat() / n) * (Math.PI * 2).toFloat() - (Math.PI / 2).toFloat()
            Offset(cx + cos(a) * r, cy + sin(a) * r) to pair
        }
        // links
        for (i in pts.indices) {
            val a = pts[i].first
            val b = pts[(i + 1) % pts.size].first
            drawLine(gold.copy(alpha = 0.25f), a, b, strokeWidth = 1.5.dp.toPx())
            drawLine(cyan.copy(alpha = 0.12f), a, Offset(cx, cy), strokeWidth = 1.dp.toPx())
        }
        // center
        drawCircle(gold.copy(alpha = 0.15f), radius = 22.dp.toPx(), center = Offset(cx, cy))
        drawCircle(gold, radius = 4.dp.toPx(), center = Offset(cx, cy))
        pts.forEachIndexed { idx, (pos, pair) ->
            val accent = if (idx % 2 == 0) gold else cyan
            drawCircle(accent.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = pos)
            drawCircle(accent, radius = 5.dp.toPx(), center = pos)
        }
    }
}
