package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MacroCategory
import com.example.data.MacroDriver
import com.example.data.LiveNewsItem
import com.example.data.NewsLocalizer
import com.example.ui.TradingUiState
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.MonoTextStyles
import java.util.Locale
import kotlin.math.abs

@Composable
fun FundamentalHeatmapCard(
    state: TradingUiState,
    onSelectDriver: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val composite = state.compositeMacroBias
    val compositeLabel = when {
        composite >= 0.25f -> "BULLISH TAILWIND"
        composite <= -0.25f -> "BEARISH HEADWIND"
        else -> "MIXED MACRO"
    }
    val compositeColor = when {
        composite >= 0.25f -> colors.bullBright
        composite <= -0.25f -> colors.bearBright
        else -> colors.goldBright
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.cardTranslucent,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.heatmap_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.heatmap_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(compositeColor.copy(alpha = 0.14f))
                        .border(1.dp, compositeColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = compositeLabel,
                        style = MonoTextStyles.MicroBadge,
                        color = compositeColor
                    )
                }
            }

            // Composite Bias Gradient Bar
            MacroBiasGauge(score = composite)

            // 2 x 3 Glowing Heatmap Tile Grid
            val rows = state.macroDrivers.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowDrivers ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowDrivers.forEach { driver ->
                            HeatmapTile(
                                driver = driver,
                                selected = driver.id == state.selectedDriverId,
                                onClick = { onSelectDriver(driver.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowDrivers.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }


            // Live news impacting gold
            if (state.liveNews.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.live_news_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.liveNews.take(6).forEach { item ->
                        LiveNewsRow(item = item, preferPersian = state.preferPersian)
                    }
                }
            }

            // Expanded Intelligence Detail Card for Selected Driver
            val selected = state.selectedDriver
            if (selected != null) {
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "macro_detail"
                ) { driver ->
                    val accent = driverAccentColor(driver.impactScore)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.13f),
                                        colors.elevatedBg.copy(alpha = 0.90f)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(400f, 300f)
                                )
                            )
                            .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = categoryIcon(driver.category),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = driver.category.fullLabel.uppercase(Locale.US),
                                    style = MonoTextStyles.MicroBadge,
                                    color = accent
                                )
                            }
                            Text(
                                text = driver.updatedAgo,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                        Text(
                            text = driver.headline,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.cyanBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "[Sample Preview] ${driver.aiCommentary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = colors.gold.copy(alpha = 0.8f),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.ai_notice_short),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.gold.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroBiasGauge(score: Float) {
    val colors = AurumTokens.colors
    val indicatorFrac = ((score + 1f) / 2f).coerceIn(0.04f, 0.96f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.bearish_scale), style = MaterialTheme.typography.labelSmall, color = colors.bearBright.copy(alpha = 0.8f))
            Text(
                text = "NET ${String.format(Locale.US, "%+.2f", score)}",
                style = MonoTextStyles.MicroBadge,
                color = colors.goldBright
            )
            Text(stringResource(R.string.bullish_scale), style = MaterialTheme.typography.labelSmall, color = colors.bullBright.copy(alpha = 0.8f))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            colors.bear,
                            colors.bear.copy(alpha = 0.45f),
                            colors.gold.copy(alpha = 0.55f),
                            colors.cyan.copy(alpha = 0.70f),
                            colors.bullBright
                        )
                    )
                )
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.weight(indicatorFrac))
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(0.5.dp, colors.voidBg, CircleShape)
                )
                Spacer(modifier = Modifier.weight((1f - indicatorFrac).coerceAtLeast(0.01f)))
            }
        }
    }
}

@Composable
private fun HeatmapTile(
    driver: MacroDriver,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val baseAccent = driverAccentColor(driver.impactScore)
    val intensity = abs(driver.impactScore).coerceIn(0.22f, 1.0f)

    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        baseAccent.copy(alpha = 0.14f + intensity * 0.28f),
                        colors.elevatedBg.copy(alpha = 0.78f),
                        colors.voidBg.copy(alpha = 0.92f)
                    ),
                    center = Offset(40f, 30f),
                    radius = 280f
                )
            )
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) baseAccent else baseAccent.copy(alpha = 0.30f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(10.dp)
            .testTag("heatmap_tile_${driver.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = categoryIcon(driver.category),
                        contentDescription = driver.category.fullLabel,
                        tint = baseAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = driver.category.shortLabel,
                        style = MonoTextStyles.MicroBadge,
                        color = colors.textPrimary
                    )
                }
                Text(
                    text = String.format(Locale.US, "%+.2f", driver.impactScore),
                    style = MonoTextStyles.MicroBadge,
                    color = baseAccent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = driver.category.fullLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = driver.metricValue,
                style = MonoTextStyles.MetricSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(5.dp))
            // Impact weight glow bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.voidBg.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(driver.volatilityWeight.coerceIn(0.1f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(baseAccent.copy(alpha = 0.55f), baseAccent)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun driverAccentColor(score: Float): Color {
    val colors = AurumTokens.colors
    return when {
        score >= 0.65f -> colors.cyanBright
        score >= 0.20f -> colors.bullBright
        score <= -0.45f -> colors.bearBright
        score < -0.15f -> colors.bear
        else -> colors.goldBright
    }
}

private fun categoryIcon(category: MacroCategory): ImageVector = when (category) {
    MacroCategory.INTEREST_RATES -> Icons.Rounded.AccountBalance
    MacroCategory.INFLATION -> Icons.Rounded.LocalFireDepartment
    MacroCategory.GEOPOLITICS -> Icons.Rounded.Public
    MacroCategory.CENTRAL_BANKS -> Icons.Rounded.AccountBalance
    MacroCategory.USD_INDEX -> Icons.Rounded.AttachMoney
    MacroCategory.REAL_YIELDS -> Icons.Rounded.TrendingUp
}

@Composable
private fun LiveNewsRow(item: LiveNewsItem, preferPersian: Boolean) {
    val colors = AurumTokens.colors
    val accent = when {
        item.impactScore >= 0.25f -> colors.bullBright
        item.impactScore <= -0.25f -> colors.bearBright
        else -> colors.goldBright
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevatedBg.copy(alpha = 0.9f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = NewsLocalizer.displayTitle(item, preferPersian),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = NewsLocalizer.displayMeta(item, preferPersian),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
    }
}
