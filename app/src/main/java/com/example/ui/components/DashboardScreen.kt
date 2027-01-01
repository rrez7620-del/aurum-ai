package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnalysisCard
import com.example.data.DashboardAnalytics
import com.example.data.DashboardSnapshot
import com.example.data.StrategyCard
import com.example.ui.TradingUiState
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.MonoTextStyles

@Composable
fun DashboardScreen(
    state: TradingUiState,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val ai = (state.aiState as? com.example.data.AiAnalysisState.Ready)?.intelligence
    val snap: DashboardSnapshot = remember(
        state.candles,
        state.macroDrivers,
        state.sp2lSetups,
        state.preferPersian,
        ai
    ) {
        DashboardAnalytics.build(
            candles = state.candles,
            macroDrivers = state.macroDrivers,
            sp2l = state.sp2lSetups,
            ai = ai,
            preferPersian = state.preferPersian
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.dashboard_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary
        )
        Text(
            text = stringResource(R.string.dashboard_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )

        // Market overview widget
        Surface(
            color = colors.cardTranslucent,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Public, null, tint = colors.goldBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.market_overview),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (state.isLiveFeed) stringResource(R.string.live_feed_badge) else stringResource(R.string.sim_feed_badge),
                        style = MonoTextStyles.MicroBadge,
                        color = if (state.isLiveFeed) colors.cyanBright else colors.gold
                    )
                }
                Text(
                    text = PriceFormat.usd(state.currentSpotPrice),
                    style = MonoTextStyles.MetricValue,
                    color = colors.goldBright
                )
                Text(snap.marketPulse, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Text(snap.sessionBias, style = MonoTextStyles.MicroBadge, color = colors.cyanBright)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat(stringResource(R.string.unrealized_pnl), PriceFormat.signedUsd(state.unrealizedPnl))
                    MiniStat(stringResource(R.string.win_rate), "${state.winRatePct}%")
                    MiniStat("SP2L", "${state.sp2lSetups.size}")
                }
            }
        }

        // AI forecast highlight
        AnalysisCardView(snap.aiForecast, Icons.Rounded.AutoAwesome, colors.cyanBright)

        // Four analysis options
        AnalysisCardView(snap.technical, Icons.Rounded.ShowChart, colors.goldBright)
        AnalysisCardView(snap.fundamental, Icons.Rounded.Public, colors.bullBright)
        AnalysisCardView(snap.hourly, Icons.Rounded.CandlestickChart, colors.cyanBright)
        AnalysisCardView(snap.buySell, Icons.Rounded.TrendingUp, colors.gold)

        Text(
            text = stringResource(R.string.strategies_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )
        snap.strategies.forEach { StrategyRow(it) }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    val colors = AurumTokens.colors
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevatedBg)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Text(value, style = MonoTextStyles.MetricSmall, color = colors.textPrimary)
    }
}

@Composable
private fun AnalysisCardView(card: AnalysisCard, icon: ImageVector, accent: Color) {
    val colors = AurumTokens.colors
    Surface(
        color = colors.cardTranslucent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    card.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(card.bias, style = MonoTextStyles.MicroBadge, color = accent)
            }
            LinearProgressIndicator(
                progress = { card.score / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = colors.elevatedBg
            )
            Text(card.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            card.bullets.forEach { b ->
                Text("· $b", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
            }
        }
    }
}

@Composable
private fun StrategyRow(card: StrategyCard) {
    val colors = AurumTokens.colors
    val accent = when {
        card.signal.contains("BUY", true) || card.signal.contains("خرید") -> colors.bullBright
        card.signal.contains("SELL", true) || card.signal.contains("فروش") -> colors.bearBright
        else -> colors.goldBright
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.elevatedBg.copy(alpha = 0.92f))
            .border(1.dp, if (card.active) accent.copy(alpha = 0.5f) else colors.border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (card.active) accent else colors.neutral)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(card.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(card.detail, style = MaterialTheme.typography.labelSmall, color = colors.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(card.signal, style = MonoTextStyles.MicroBadge, color = accent)
            Text(card.status, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        }
    }
}
