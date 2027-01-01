package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TradeRecord
import com.example.data.TradeSide
import com.example.ui.TradingUiState
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.MonoTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuickOrderExecutionBar(
    state: TradingUiState,
    onAdjustLot: (Double) -> Unit,
    onSetLot: (Double) -> Unit,
    onToggleSlTp: () -> Unit,
    onExecuteOrder: (TradeSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val lotPresets = remember { listOf(0.05, 0.10, 0.25, 0.50, 1.00) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.cardTranslucent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(colors.bear.copy(alpha = 0.28f), colors.gold.copy(alpha = 0.30f), colors.bull.copy(alpha = 0.32f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top balance + lot stepper row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.paper_equity),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = PriceFormat.usd(state.equity),
                            style = MonoTextStyles.MetricValue,
                            color = colors.goldBright
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val pnlColor = if (state.unrealizedPnl >= 0) colors.bullBright else colors.bearBright
                        Text(
                            text = PriceFormat.signedUsd(state.unrealizedPnl),
                            style = MonoTextStyles.MicroBadge,
                            color = pnlColor
                        )
                    }
                }

                // Lot Stepper (>= 48dp touch targets)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.elevatedBg)
                        .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                ) {
                    IconButton(
                        onClick = { onAdjustLot(-0.05) },
                        modifier = Modifier.testTag("lot_decrease_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_lot),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.lots),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                        Text(
                            text = PriceFormat.lot(state.orderLotSize),
                            style = MonoTextStyles.MetricSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { onAdjustLot(0.05) },
                        modifier = Modifier.testTag("lot_increase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_increase_lot),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Preset lots & SL/TP guard toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                lotPresets.forEach { preset ->
                    val active = kotlin.math.abs(state.orderLotSize - preset) < 0.001
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) colors.goldMutedBg else colors.elevatedBg.copy(alpha = 0.5f))
                            .border(
                                1.dp,
                                if (active) colors.gold.copy(alpha = 0.65f) else colors.border,
                                RoundedCornerShape(7.dp)
                            )
                            .clickable { onSetLot(preset) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = PriceFormat.lot(preset),
                            style = MonoTextStyles.MicroBadge,
                            color = if (active) colors.goldBright else colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (state.useSlTp) colors.cyanMutedBg else colors.elevatedBg.copy(alpha = 0.5f))
                        .border(
                            1.dp,
                            if (state.useSlTp) colors.cyan.copy(alpha = 0.55f) else colors.border,
                            RoundedCornerShape(7.dp)
                        )
                        .clickable { onToggleSlTp() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (state.useSlTp) colors.cyanBright else colors.textMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.useSlTp) "SL -$${state.stopLossOffset.toInt()} / TP +$${state.takeProfitOffset.toInt()}" else "SL/TP OFF",
                        style = MonoTextStyles.MicroBadge,
                        color = if (state.useSlTp) colors.cyanBright else colors.textMuted
                    )
                }
            }

            // Dual BUY LONG / SELL SHORT execution buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OrderActionButton(
                    title = stringResource(R.string.sell_short),
                    priceLabel = PriceFormat.spot(state.bidPrice),
                    isBuy = false,
                    onClick = { onExecuteOrder(TradeSide.SHORT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sell_short_button")
                )
                OrderActionButton(
                    title = stringResource(R.string.buy_long),
                    priceLabel = PriceFormat.spot(state.askPrice),
                    isBuy = true,
                    onClick = { onExecuteOrder(TradeSide.LONG) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("buy_long_button")
                )
            }
        }
    }
}

@Composable
private fun OrderActionButton(
    title: String,
    priceLabel: String,
    isBuy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val gradient = if (isBuy) {
        Brush.horizontalGradient(listOf(colors.bull, colors.cyanDeep))
    } else {
        Brush.horizontalGradient(listOf(colors.bear, Color(0xFFBE123C)))
    }
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(gradient)
            .border(
                1.dp,
                if (isBuy) colors.cyanBright.copy(alpha = 0.5f) else colors.bearBright.copy(alpha = 0.5f),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isBuy) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = title,
                    style = MonoTextStyles.MicroBadge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = priceLabel,
                    style = MonoTextStyles.MetricSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }
    }
}

@Composable
fun VirtualTradingConsoleCard(
    state: TradingUiState,
    onAdjustLot: (Double) -> Unit,
    onSetLot: (Double) -> Unit,
    onToggleSlTp: () -> Unit,
    onExecuteOrder: (TradeSide) -> Unit,
    onClosePosition: (Long) -> Unit,
    onResetAccount: () -> Unit,
    onToggleGridRobot: () -> Unit = {},
    showTicket: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    var confirmReset by remember { mutableStateOf(false) }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = colors.cardBg,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text(stringResource(R.string.reset_dialog_title), style = MaterialTheme.typography.titleMedium) },
            text = { Text(stringResource(R.string.reset_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.gold, contentColor = colors.voidBg)
                ) {
                    Text(stringResource(R.string.reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textSecondary)
                }
            }
        )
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
                        text = stringResource(R.string.console_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Paper-money simulation · 1:${state.leverage} margin",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                IconButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier.testTag("reset_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_account),
                        tint = colors.goldBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // KPI Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricBox("BALANCE", PriceFormat.usd(state.cashBalance), colors.textPrimary, Modifier.weight(1f))
                KpiMetricBox("EQUITY", PriceFormat.usd(state.equity), colors.goldBright, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pnlColor = if (state.unrealizedPnl >= 0) colors.bullBright else colors.bearBright
                KpiMetricBox("OPEN P&L", PriceFormat.signedUsd(state.unrealizedPnl), pnlColor, Modifier.weight(1f))
                KpiMetricBox("FREE MARGIN", PriceFormat.usd(state.freeMargin), colors.cyanBright, Modifier.weight(1f))
                KpiMetricBox("WIN RATE", "${state.winRatePct}%", colors.gold, Modifier.weight(0.85f))
            }

            if (showTicket) {
                QuickOrderExecutionBar(
                    state = state,
                    onAdjustLot = onAdjustLot,
                    onSetLot = onSetLot,
                    onToggleSlTp = onToggleSlTp,
                    onExecuteOrder = onExecuteOrder
                )
            }

            // Open Positions Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OPEN POSITIONS (${state.openPositions.size})",
                    style = MonoTextStyles.MicroBadge,
                    color = colors.cyanBright
                )
                Text(
                    text = "Est. margin ${PriceFormat.usd(state.orderMarginRequired)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            if (state.openPositions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.elevatedBg.copy(alpha = 0.4f))
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No open positions. Tap BUY LONG or SELL SHORT to place a simulated trade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.openPositions.forEach { pos ->
                        OpenPositionRow(
                            position = pos,
                            bidPrice = state.bidPrice,
                            askPrice = state.askPrice,
                            onClose = { onClosePosition(pos.id) }
                        )
                    }
                }
            }

            // Recent Execution History
            if (state.closedTrades.isNotEmpty()) {
                HorizontalDivider(color = colors.border.copy(alpha = 0.7f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "EXECUTION HISTORY (${state.closedTrades.size})",
                        style = MonoTextStyles.MicroBadge,
                        color = colors.textSecondary
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.closedTrades.take(6).forEach { trade ->
                        ClosedTradeRow(trade = trade)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(colors.elevatedBg.copy(alpha = 0.65f))
            .border(1.dp, colors.border, RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MonoTextStyles.MetricSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OpenPositionRow(
    position: TradeRecord,
    bidPrice: Double,
    askPrice: Double,
    onClose: () -> Unit
) {
    val colors = AurumTokens.colors
    val isLong = position.side == TradeSide.LONG
    val pnl = position.unrealizedPnl(bidPrice, askPrice)
    val pnlColor = if (pnl >= 0) colors.bullBright else colors.bearBright
    val sideColor = if (isLong) colors.bullBright else colors.bearBright

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.elevatedBg.copy(alpha = 0.72f))
            .border(1.dp, sideColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(sideColor.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isLong) "BUY" else "SELL",
                        style = MonoTextStyles.MicroBadge,
                        color = sideColor
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${PriceFormat.lot(position.lotSize)} XAU/USD",
                    style = MonoTextStyles.MetricSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Text(
                text = "Entry ${PriceFormat.spot(position.entryPrice)}" +
                    (position.takeProfit?.let { " · TP ${PriceFormat.spot(it)}" } ?: "") +
                    (position.stopLoss?.let { " · SL ${PriceFormat.spot(it)}" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = PriceFormat.signedUsd(pnl),
                style = MonoTextStyles.MetricSmall.copy(fontWeight = FontWeight.Bold),
                color = pnlColor
            )
            Text(
                text = if (isLong) "vs ${PriceFormat.spot(bidPrice)}" else "vs ${PriceFormat.spot(askPrice)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("close_position_${position.id}")
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.bearMutedBg)
                    .border(1.dp, colors.bear.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close_position),
                    tint = colors.bearBright,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ClosedTradeRow(trade: TradeRecord) {
    val colors = AurumTokens.colors
    val pnl = trade.realizedPnl ?: 0.0
    val pnlColor = if (pnl >= 0) colors.bullBright else colors.bearBright
    val timeLabel = remember(trade.closedAtMillis) {
        SimpleDateFormat("HH:mm", Locale.US).format(Date(trade.closedAtMillis ?: trade.openedAtMillis))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.voidBg.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${trade.side.name} ${PriceFormat.lot(trade.lotSize)} · ${PriceFormat.spot(trade.entryPrice)} → ${trade.exitPrice?.let { PriceFormat.spot(it) } ?: "—"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Closed $timeLabel",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted
            )
        }
        Text(
            text = PriceFormat.signedUsd(pnl),
            style = MonoTextStyles.MetricSmall.copy(fontWeight = FontWeight.SemiBold),
            color = pnlColor
        )
    }
}
