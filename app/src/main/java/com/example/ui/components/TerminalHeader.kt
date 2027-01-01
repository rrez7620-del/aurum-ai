package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.TradingUiState
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.MonoTextStyles

@Composable
fun TerminalHeader(
    state: TradingUiState,
    isWideLayout: Boolean,
    onTogglePause: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val isUp = state.changeAbs >= 0.0
    val deltaColor by animateColorAsState(
        targetValue = if (isUp) colors.bullBright else colors.bearBright,
        animationSpec = tween(220),
        label = "delta_color"
    )
    val deltaBg = if (isUp) colors.bullMutedBg else colors.bearMutedBg

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.aurum_app_icon_1798720367312)
    } else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.cardTranslucent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    colors.gold.copy(alpha = 0.35f),
                    colors.border,
                    colors.cyan.copy(alpha = 0.28f)
                )
            )
        )
    ) {
        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BrandTitleCluster(previewPainter = previewPainter, state = state, pulseAlpha = pulseAlpha)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    SpotPriceCluster(
                        state = state,
                        isUp = isUp,
                        deltaColor = deltaColor,
                        deltaBg = deltaBg,
                        compact = true
                    )
                    BidAskCluster(state = state)
                    LanguageToggleButton(preferPersian = state.preferPersian, onToggle = onToggleLanguage)
                    FeedToggleButton(isPaused = state.isFeedPaused, onTogglePause = onTogglePause)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BrandTitleCluster(previewPainter = previewPainter, state = state, pulseAlpha = pulseAlpha)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LanguageToggleButton(preferPersian = state.preferPersian, onToggle = onToggleLanguage)
                        FeedToggleButton(isPaused = state.isFeedPaused, onTogglePause = onTogglePause)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SpotPriceCluster(
                        state = state,
                        isUp = isUp,
                        deltaColor = deltaColor,
                        deltaBg = deltaBg,
                        compact = false
                    )
                    BidAskCluster(state = state)
                }
            }
        }
    }
}

@Composable
private fun BrandTitleCluster(
    previewPainter: androidx.compose.ui.graphics.painter.Painter?,
    state: TradingUiState,
    pulseAlpha: Float
) {
    val colors = AurumTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = R.drawable.aurum_app_icon_1798720367312,
            contentDescription = stringResource(R.string.app_name),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.dp, colors.gold.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.brand_pair),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                state.isFeedPaused -> colors.neutralMutedBg
                                state.isLiveFeed -> colors.cyanMutedBg
                                else -> colors.neutralMutedBg
                            }
                        )
                        .border(
                            0.5.dp,
                            when {
                                state.isFeedPaused -> colors.neutral
                                state.isLiveFeed -> colors.cyan
                                else -> colors.gold
                            }.copy(alpha = 0.5f),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .alpha(if (state.isFeedPaused) 0.8f else pulseAlpha)
                            .clip(CircleShape)
                            .background(
                                when {
                                    state.isFeedPaused -> colors.neutral
                                    state.isLiveFeed -> colors.cyanBright
                                    else -> colors.gold
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when {
                            state.isFeedPaused -> stringResource(R.string.paused_badge)
                            state.isLiveFeed -> stringResource(R.string.live_feed_badge)
                            else -> stringResource(R.string.sim_feed_badge)
                        },
                        style = MonoTextStyles.MicroBadge,
                        color = when {
                            state.isFeedPaused -> colors.neutral
                            state.isLiveFeed -> colors.cyanBright
                            else -> colors.gold
                        }
                    )
                }
            }
            Text(
                text = stringResource(R.string.brand_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = colors.gold.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun SpotPriceCluster(
    state: TradingUiState,
    isUp: Boolean,
    deltaColor: androidx.compose.ui.graphics.Color,
    deltaBg: androidx.compose.ui.graphics.Color,
    compact: Boolean
) {
    val colors = AurumTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$${PriceFormat.spot(state.currentSpotPrice)}",
            style = if (compact) MonoTextStyles.PriceHeroCompact else MonoTextStyles.PriceHero,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(deltaBg)
                .padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isUp) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                contentDescription = null,
                tint = deltaColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = PriceFormat.signedPct(state.changePct),
                style = MonoTextStyles.MicroBadge,
                color = deltaColor
            )
        }
    }
}

@Composable
private fun BidAskCluster(state: TradingUiState) {
    val colors = AurumTokens.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "BID",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            Text(
                text = PriceFormat.spot(state.bidPrice),
                style = MonoTextStyles.MetricSmall,
                color = colors.bearBright
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(colors.elevatedBg)
                .padding(horizontal = 5.dp, vertical = 3.dp)
        ) {
            Text(
                text = String.format(java.util.Locale.US, "%.2f", state.spread),
                style = MonoTextStyles.MicroBadge,
                color = colors.goldBright
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "ASK",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
            Text(
                text = PriceFormat.spot(state.askPrice),
                style = MonoTextStyles.MetricSmall,
                color = colors.bullBright
            )
        }
    }
}

@Composable
private fun LanguageToggleButton(
    preferPersian: Boolean,
    onToggle: () -> Unit
) {
    val colors = AurumTokens.colors
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(10.dp),
        color = colors.elevatedBg,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.testTag("toggle_language_button")
    ) {
        Text(
            text = if (preferPersian) "EN" else "فا",
            style = MonoTextStyles.MicroBadge.copy(fontWeight = FontWeight.Bold),
            color = colors.goldBright,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun FeedToggleButton(

    isPaused: Boolean,
    onTogglePause: () -> Unit
) {
    val colors = AurumTokens.colors
    IconButton(
        onClick = onTogglePause,
        modifier = Modifier.testTag("toggle_feed_pause_button")
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.elevatedBg)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.cd_toggle_pause),
                tint = if (isPaused) colors.gold else colors.cyanBright,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
