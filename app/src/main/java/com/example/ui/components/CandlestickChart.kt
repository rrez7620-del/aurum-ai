package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AiAnalysisState
import com.example.data.Candle
import com.example.data.ExecutionMarker
import com.example.data.PriceZone
import com.example.data.Sp2lSetup
import com.example.data.Sp2lSide
import com.example.data.Timeframe
import com.example.data.TrendLine
import com.example.data.TrendSlopeType
import com.example.ui.TradingUiState
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoTextStyles
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CandlestickChartCard(
    state: TradingUiState,
    chartHeight: Dp,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleTrendLines: () -> Unit,
    onToggleZones: () -> Unit,
    onToggleTradeMarkers: () -> Unit,
    onToggleSp2l: () -> Unit = {},
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onPanChart: (Int) -> Unit = {},
    onResetChartPan: () -> Unit = {},
    onRefreshAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    var selectedCandleOffset by remember { mutableStateOf<Int?>(null) }

    val visibleCandles = remember(state.candles, state.visibleCandleCount, state.chartPanOffset) {
        val n = state.visibleCandleCount
        if (state.candles.size <= n) state.candles
        else {
            val maxStart = state.candles.size - n
            val start = (maxStart - state.chartPanOffset).coerceIn(0, maxStart)
            state.candles.subList(start, start + n).toList()
        }
    }
    val startSliceOffset = remember(state.candles, state.visibleCandleCount, state.chartPanOffset) {
        val n = state.visibleCandleCount
        if (state.candles.size <= n) 0
        else {
            val maxStart = state.candles.size - n
            (maxStart - state.chartPanOffset).coerceIn(0, maxStart)
        }
    }

    val readyIntel = (state.aiState as? AiAnalysisState.Ready)?.intelligence
    val inspectedCandle = selectedCandleOffset?.let { visibleCandles.getOrNull(it) } ?: visibleCandles.lastOrNull()

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.cardTranslucent,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top bar: Timeframe chips + zoom controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Timeframe.entries.forEach { tf ->
                        val active = tf == state.timeframe
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.goldMutedBg else Color.Transparent)
                                .border(
                                    width = if (active) 1.dp else 0.dp,
                                    color = if (active) colors.gold.copy(alpha = 0.7f) else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { onSelectTimeframe(tf) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("timeframe_${tf.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tf.label,
                                style = MonoTextStyles.MicroBadge,
                                color = if (active) colors.goldBright else colors.textSecondary
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onZoomIn,
                        modifier = Modifier.testTag("chart_zoom_in")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = stringResource(R.string.cd_zoom_in),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onZoomOut,
                        modifier = Modifier.testTag("chart_zoom_out")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomOut,
                            contentDescription = stringResource(R.string.cd_zoom_out),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // OHLC Inspection Readout Bar
            if (inspectedCandle != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = inspectedCandle.label,
                        style = MonoTextStyles.MicroBadge,
                        color = if (selectedCandleOffset != null) colors.cyanBright else colors.textMuted
                    )
                    OhlcToken("O", PriceFormat.spot(inspectedCandle.open), colors.textSecondary)
                    OhlcToken("H", PriceFormat.spot(inspectedCandle.high), colors.bullBright)
                    OhlcToken("L", PriceFormat.spot(inspectedCandle.low), colors.bearBright)
                    OhlcToken(
                        "C",
                        PriceFormat.spot(inspectedCandle.close),
                        if (inspectedCandle.isBullish) colors.bullBright else colors.bearBright
                    )
                }
            }

            // Interactive High-Precision Candlestick Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .pointerInput(state.visibleCandleCount) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom > 1.05f) onZoomIn()
                            else if (zoom < 0.95f) onZoomOut()
                            val dx = pan.x
                            if (kotlin.math.abs(dx) > 6f) {
                                // drag right -> older candles (increase pan offset)
                                val steps = (-dx / 28f).toInt().coerceIn(-4, 4)
                                if (steps != 0) onPanChart(steps)
                            }
                        }
                    }
            ) {
                GoldCandlestickCanvas(
                    visibleCandles = visibleCandles,
                    sliceOffset = startSliceOffset,
                    trendLines = if (state.showTrendLines) readyIntel?.trendLines.orEmpty() else emptyList(),
                    zones = if (state.showZones) readyIntel?.zones.orEmpty() else emptyList(),
                    markers = if (state.showTradeMarkers) state.executionMarkers else emptyList(),
                    sp2lSetups = if (state.showSp2l) state.sp2lSetups else emptyList(),
                    currentPrice = state.currentSpotPrice,
                    selectedOffset = selectedCandleOffset,
                    onSelectOffset = { selectedCandleOffset = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("candlestick_chart_canvas")
                )

                // Loading shimmer chip if AI recomputes
                if (state.aiState is AiAnalysisState.Loading) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.elevatedBg.copy(alpha = 0.92f))
                            .border(1.dp, colors.cyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.6.dp,
                            color = colors.cyanBright
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Scanning structure…",
                            style = MonoTextStyles.MicroBadge,
                            color = colors.cyanBright
                        )
                    }
                }
            }

            // Overlay toggles + Analyze trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OverlayTogglePill(
                        label = stringResource(R.string.overlay_trend),
                        active = state.showTrendLines,
                        accent = colors.cyanBright,
                        onClick = onToggleTrendLines,
                        tag = "toggle_ai_trend"
                    )
                    OverlayTogglePill(
                        label = stringResource(R.string.overlay_sr),
                        active = state.showZones,
                        accent = colors.goldBright,
                        onClick = onToggleZones,
                        tag = "toggle_sr_zones"
                    )
                    OverlayTogglePill(
                        label = stringResource(R.string.overlay_trades),
                        active = state.showTradeMarkers,
                        accent = colors.bullBright,
                        onClick = onToggleTradeMarkers,
                        tag = "toggle_trade_markers"
                    )
                    OverlayTogglePill(
                        label = if (state.sp2lSetups.isEmpty()) "SP2L" else "SP2L ${state.sp2lSetups.size}",
                        active = state.showSp2l,
                        accent = colors.goldBright,
                        onClick = onToggleSp2l,
                        tag = "toggle_sp2l"
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(colors.cyanMutedBg, colors.goldMutedBg)
                            )
                        )
                        .border(1.dp, colors.cyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable { onRefreshAi() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("refresh_ai_analysis_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_refresh_ai),
                        tint = colors.cyanBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.refresh_ai),
                        style = MonoTextStyles.MicroBadge,
                        color = colors.textPrimary
                    )
                }
            }

            // AI Intelligence Summary Strip + Required Firebase Preview Notice
            if (readyIntel != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.elevatedBg.copy(alpha = 0.65f))
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.cyanBright)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${readyIntel.bias} · ${readyIntel.confidencePercent}%",
                                style = MonoTextStyles.MicroBadge,
                                color = colors.cyanBright
                            )
                        }
                        Text(
                            text = "${readyIntel.supportLabel}  ·  ${readyIntel.resistanceLabel}",
                            style = MonoTextStyles.MicroBadge,
                            color = colors.goldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = readyIntel.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.gold.copy(alpha = 0.85f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.ai_notice_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.gold.copy(alpha = 0.85f)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun OhlcToken(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label ",
            style = MonoTextStyles.MicroBadge,
            color = AurumTokens.colors.textMuted
        )
        Text(
            text = value,
            style = MonoTextStyles.MicroBadge,
            color = color
        )
    }
}

@Composable
private fun OverlayTogglePill(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    val colors = AurumTokens.colors
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) accent.copy(alpha = 0.14f) else colors.elevatedBg.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = if (active) accent.copy(alpha = 0.55f) else colors.border,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (label.contains("S/R")) Icons.Rounded.Layers else Icons.Rounded.ShowChart,
            contentDescription = null,
            tint = if (active) accent else colors.textMuted,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MonoTextStyles.MicroBadge,
            color = if (active) colors.textPrimary else colors.textMuted
        )
    }
}

@Composable
private fun GoldCandlestickCanvas(
    visibleCandles: List<Candle>,
    sliceOffset: Int,
    trendLines: List<TrendLine>,
    zones: List<PriceZone>,
    markers: List<ExecutionMarker>,
    sp2lSetups: List<Sp2lSetup> = emptyList(),
    currentPrice: Double,
    selectedOffset: Int?,
    onSelectOffset: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AurumTokens.colors
    val textMeasurer = rememberTextMeasurer()

    val axisStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF7B8DA6),
            fontFeatureSettings = "tnum"
        )
    }
    val tagStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF8FAFC),
            fontFeatureSettings = "tnum"
        )
    }

    Canvas(
        modifier = modifier
            .pointerInput(visibleCandles.size) {
                detectTapGestures(
                    onTap = { offset ->
                        val plotWidth = (size.width - 74.dp.toPx()).coerceAtLeast(1f)
                        if (visibleCandles.isNotEmpty() && offset.x in 0f..plotWidth) {
                            val idx = ((offset.x / plotWidth) * visibleCandles.size).toInt()
                                .coerceIn(0, visibleCandles.lastIndex)
                            onSelectOffset(if (selectedOffset == idx) null else idx)
                        } else {
                            onSelectOffset(null)
                        }
                    }
                )
            }
            .pointerInput(visibleCandles.size) {
                detectHorizontalDragGestures(
                    onDragEnd = { },
                    onDragCancel = { onSelectOffset(null) },
                    onHorizontalDrag = { change, _ ->
                        val plotWidth = (size.width - 74.dp.toPx()).coerceAtLeast(1f)
                        if (visibleCandles.isNotEmpty()) {
                            val idx = ((change.position.x / plotWidth) * visibleCandles.size).toInt()
                                .coerceIn(0, visibleCandles.lastIndex)
                            onSelectOffset(idx)
                        }
                    }
                )
            }
    ) {
        if (visibleCandles.isEmpty()) return@Canvas

        val rightAxisWidth = 70.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val plotLeft = 6.dp.toPx()
        val plotRight = (size.width - rightAxisWidth).coerceAtLeast(plotLeft + 40f)
        val plotWidth = plotRight - plotLeft
        val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(60f)
        val plotBottom = topPad + plotHeight

        val minCandleLow = visibleCandles.minOf { it.low }
        val maxCandleHigh = visibleCandles.maxOf { it.high }
        val zoneLow = zones.minOfOrNull { it.bottomPrice } ?: minCandleLow
        val zoneHigh = zones.maxOfOrNull { it.topPrice } ?: maxCandleHigh
        val sp2lPrices = sp2lSetups.flatMap {
            listOfNotNull(it.entryPrice, it.stopLoss, it.takeProfit1, it.takeProfit2, it.pGapTop, it.pGapBottom)
        }
        val rawMin = min(minCandleLow, min(zoneLow, sp2lPrices.minOrNull() ?: zoneLow))
        val rawMax = max(maxCandleHigh, max(zoneHigh, sp2lPrices.maxOrNull() ?: zoneHigh))
        val pad = ((rawMax - rawMin) * 0.14).coerceAtLeast(2.2)
        val priceMin = rawMin - pad
        val priceMax = rawMax + pad
        val priceRange = (priceMax - priceMin).coerceAtLeast(0.01)

        fun yForPrice(price: Double): Float {
            val normalized = ((price - priceMin) / priceRange).toFloat()
            return (plotBottom - normalized * plotHeight).coerceIn(topPad, plotBottom)
        }

        val slotWidth = plotWidth / visibleCandles.size.coerceAtLeast(1)
        fun xForOffset(offset: Int): Float = plotLeft + (offset + 0.5f) * slotWidth

        // Subtle horizontal dashed gridlines + right axis labels
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
        val gridSteps = 5
        for (i in 0..gridSteps) {
            val frac = i.toFloat() / gridSteps
            val y = topPad + frac * plotHeight
            val p = priceMax - frac * priceRange
            drawLine(
                color = colors.gridLine.copy(alpha = 0.85f),
                start = Offset(plotLeft, y),
                end = Offset(plotRight, y),
                strokeWidth = 1f,
                pathEffect = gridDash
            )
            val labelText = textMeasurer.measure(
                text = PriceFormat.spot(p),
                style = axisStyle
            )
            drawText(
                textLayoutResult = labelText,
                topLeft = Offset(plotRight + 8.dp.toPx(), y - labelText.size.height / 2f)
            )
        }

        // Automated Support & Resistance Zones
        zones.forEach { zone ->
            val topY = yForPrice(zone.topPrice)
            val botY = yForPrice(zone.bottomPrice)
            val zoneHeight = (botY - topY).coerceAtLeast(10f)
            val baseColor = if (zone.isSupport) colors.cyan else colors.gold
            val brush = Brush.horizontalGradient(
                colors = listOf(
                    baseColor.copy(alpha = 0.06f),
                    baseColor.copy(alpha = 0.17f),
                    baseColor.copy(alpha = 0.09f)
                ),
                startX = plotLeft,
                endX = plotRight
            )
            drawRect(
                brush = brush,
                topLeft = Offset(plotLeft, topY),
                size = Size(plotWidth, zoneHeight)
            )
            drawLine(
                color = baseColor.copy(alpha = 0.55f),
                start = Offset(plotLeft, if (zone.isSupport) topY else botY),
                end = Offset(plotRight, if (zone.isSupport) topY else botY),
                strokeWidth = 1.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
            )
            val measuredZone = textMeasurer.measure(
                text = zone.label,
                style = tagStyle.copy(color = if (zone.isSupport) colors.cyanBright else colors.goldBright)
            )
            val pillTop = if (zone.isSupport) (botY - measuredZone.size.height - 4.dp.toPx()) else (topY + 2.dp.toPx())
            drawRoundRect(
                color = colors.voidBg.copy(alpha = 0.72f),
                topLeft = Offset(plotLeft + 6.dp.toPx(), pillTop),
                size = Size(measuredZone.size.width + 10.dp.toPx(), measuredZone.size.height + 4.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawText(
                textLayoutResult = measuredZone,
                topLeft = Offset(plotLeft + 11.dp.toPx(), pillTop + 2.dp.toPx())
            )
        }

        // SP2L strategy overlays (P-Gap + entry/SL/TP)
        sp2lSetups.forEach { setup ->
            val gapTopY = yForPrice(setup.pGapTop)
            val gapBotY = yForPrice(setup.pGapBottom)
            val gapH = (gapBotY - gapTopY).coerceAtLeast(4f)
            val gapColor = if (setup.side == Sp2lSide.LONG) colors.cyan else colors.bear
            drawRect(
                color = gapColor.copy(alpha = 0.18f),
                topLeft = Offset(plotLeft, gapTopY),
                size = Size(plotWidth, gapH)
            )
            // Spike highlight index relative to visible window
            val spikeVis = setup.spikeIndex - sliceOffset
            if (spikeVis in visibleCandles.indices) {
                val sx = xForOffset(spikeVis)
                drawRoundRect(
                    color = colors.gold.copy(alpha = 0.22f),
                    topLeft = Offset(sx - slotWidth * 0.55f, yForPrice(setup.spikeHigh) - 4f),
                    size = Size(slotWidth * 1.1f, (yForPrice(setup.spikeLow) - yForPrice(setup.spikeHigh)).coerceAtLeast(8f) + 8f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
            fun levelLine(price: Double?, color: Color, label: String) {
                if (price == null) return
                val y = yForPrice(price)
                drawLine(
                    color = color.copy(alpha = 0.85f),
                    start = Offset(plotLeft, y),
                    end = Offset(plotRight, y),
                    strokeWidth = 1.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 7f), 0f)
                )
                val m = textMeasurer.measure(text = label, style = tagStyle.copy(color = color))
                drawRoundRect(
                    color = colors.voidBg.copy(alpha = 0.75f),
                    topLeft = Offset(plotRight - m.size.width - 14.dp.toPx(), y - m.size.height / 2f - 2.dp.toPx()),
                    size = Size(m.size.width + 10.dp.toPx(), m.size.height + 4.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawText(textLayoutResult = m, topLeft = Offset(plotRight - m.size.width - 9.dp.toPx(), y - m.size.height / 2f))
            }
            levelLine(setup.entryPrice, colors.goldBright, "SP2L ENTRY")
            levelLine(setup.stopLoss, colors.bearBright, "SP2L SL")
            levelLine(setup.takeProfit1, colors.bullBright, "SP2L TP1")
            levelLine(setup.takeProfit2, colors.cyanBright, "SP2L TP2")
        }

        // Volume Histogram (bottom 15% of chart)
        val maxVol = visibleCandles.maxOf { it.volume }.coerceAtLeast(1.0)
        val volMaxH = plotHeight * 0.14f
        visibleCandles.forEachIndexed { idx, candle ->
            val x = xForOffset(idx)
            val barH = ((candle.volume / maxVol).toFloat() * volMaxH).coerceAtLeast(2f)
            val volColor = if (candle.isBullish) colors.bull.copy(alpha = 0.22f) else colors.bear.copy(alpha = 0.22f)
            drawRect(
                color = volColor,
                topLeft = Offset(x - slotWidth * 0.28f, plotBottom - barH),
                size = Size(slotWidth * 0.56f, barH)
            )
        }

        // Subtle glowing area curve beneath close prices
        val closePath = Path()
        visibleCandles.forEachIndexed { idx, candle ->
            val x = xForOffset(idx)
            val y = yForPrice(candle.close)
            if (idx == 0) closePath.moveTo(x, y) else closePath.lineTo(x, y)
        }
        val fillPath = Path().apply {
            addPath(closePath)
            lineTo(xForOffset(visibleCandles.lastIndex), plotBottom)
            lineTo(xForOffset(0), plotBottom)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(colors.cyan.copy(alpha = 0.08f), Color.Transparent),
                startY = topPad,
                endY = plotBottom
            )
        )

        // Candlesticks
        val bodyWidth = (slotWidth * 0.62f).coerceIn(3f, 14f)
        visibleCandles.forEachIndexed { idx, candle ->
            val cx = xForOffset(idx)
            val highY = yForPrice(candle.high)
            val lowY = yForPrice(candle.low)
            val openY = yForPrice(candle.open)
            val closeY = yForPrice(candle.close)
            val bull = candle.isBullish
            val bodyColor = if (bull) colors.bull else colors.bear
            val wickColor = if (bull) colors.bullBright.copy(alpha = 0.85f) else colors.bearBright.copy(alpha = 0.85f)

            // Wick
            drawLine(
                color = wickColor,
                start = Offset(cx, highY),
                end = Offset(cx, lowY),
                strokeWidth = 1.4.dp.toPx().coerceAtLeast(1.4f),
                cap = StrokeCap.Round
            )

            val topBody = min(openY, closeY)
            val bodyHeight = abs(closeY - openY).coerceAtLeast(2.2f)

            // Soft glow on the active last candle
            if (idx == visibleCandles.lastIndex) {
                drawRoundRect(
                    color = bodyColor.copy(alpha = 0.30f),
                    topLeft = Offset(cx - bodyWidth * 0.85f, topBody - 3f),
                    size = Size(bodyWidth * 1.7f, bodyHeight + 6f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(cx - bodyWidth / 2f, topBody),
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }

        // AI-Generated Trend Lines
        trendLines.forEach { line ->
            val localStart = (line.startIndex - sliceOffset).coerceIn(0, visibleCandles.lastIndex)
            val localEnd = (line.endIndex - sliceOffset).coerceIn(0, visibleCandles.lastIndex)
            val pStart = Offset(xForOffset(localStart), yForPrice(line.startPrice))
            val pEnd = Offset(plotRight, yForPrice(line.endPrice))
            val isSupportLine = line.slopeType == TrendSlopeType.ASCENDING_SUPPORT
            val strokeColor = if (isSupportLine) colors.cyanBright else colors.goldBright
            val effect = if (isSupportLine) null else PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)

            // Outer volumetric glow halo
            drawLine(
                color = strokeColor.copy(alpha = 0.25f),
                start = pStart,
                end = pEnd,
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = effect
            )
            // Razor-sharp core line
            drawLine(
                color = strokeColor,
                start = pStart,
                end = pEnd,
                strokeWidth = 1.9.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = effect
            )
            // Anchor nodes
            drawCircle(color = strokeColor, radius = 4.dp.toPx(), center = pStart)
            drawCircle(color = colors.voidBg, radius = 1.8.dp.toPx(), center = pStart)
            if (localEnd > localStart) {
                drawCircle(color = strokeColor, radius = 3.5.dp.toPx(), center = pEnd)
            }
        }

        // Simulated Trade Execution Points
        markers.forEach { marker ->
            val localIdx = (marker.candleIndex - sliceOffset)
            if (localIdx in 0..visibleCandles.lastIndex) {
                val mx = xForOffset(localIdx)
                val my = yForPrice(marker.price)
                val mColor = if (marker.isBuy) colors.bullBright else colors.bearBright

                // Entry price guide hairline across to right edge
                drawLine(
                    color = mColor.copy(alpha = 0.45f),
                    start = Offset(mx, my),
                    end = Offset(plotRight, my),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
                )

                // Triangular execution badge
                val triSize = 6.dp.toPx()
                val triPath = Path().apply {
                    if (marker.isBuy) {
                        moveTo(mx, my - triSize)
                        lineTo(mx - triSize, my + triSize * 0.8f)
                        lineTo(mx + triSize, my + triSize * 0.8f)
                    } else {
                        moveTo(mx, my + triSize)
                        lineTo(mx - triSize, my - triSize * 0.8f)
                        lineTo(mx + triSize, my - triSize * 0.8f)
                    }
                    close()
                }
                drawPath(path = triPath, color = mColor)
                drawPath(path = triPath, color = colors.voidBg, style = Stroke(width = 1.2f))

                // Compact execution pill tag for active labels
                if (marker.label.contains("·")) {
                    val measured = textMeasurer.measure(
                        text = marker.label,
                        style = tagStyle.copy(color = colors.voidBg)
                    )
                    val bx = (mx + 8.dp.toPx()).coerceAtMost(plotRight - measured.size.width - 10.dp.toPx())
                    val by = (my - measured.size.height - 6.dp.toPx()).coerceAtLeast(topPad)
                    drawRoundRect(
                        color = mColor,
                        topLeft = Offset(bx, by),
                        size = Size(measured.size.width + 8.dp.toPx(), measured.size.height + 3.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(bx + 4.dp.toPx(), by + 1.5.dp.toPx())
                    )
                }
            }
        }

        // Live current price dashed line + right-axis pill
        val liveY = yForPrice(currentPrice)
        val liveBull = visibleCandles.last().isBullish
        val liveAccent = if (liveBull) colors.bullBright else colors.bearBright
        drawLine(
            color = liveAccent.copy(alpha = 0.78f),
            start = Offset(plotLeft, liveY),
            end = Offset(plotRight, liveY),
            strokeWidth = 1.1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        )
        val liveLabel = textMeasurer.measure(
            text = PriceFormat.spot(currentPrice),
            style = tagStyle.copy(color = colors.voidBg)
        )
        val pillH = liveLabel.size.height + 6.dp.toPx()
        val pillY = (liveY - pillH / 2f).coerceIn(topPad - 4f, plotBottom - pillH + 4f)
        drawRoundRect(
            color = liveAccent,
            topLeft = Offset(plotRight + 2.dp.toPx(), pillY),
            size = Size(rightAxisWidth - 4.dp.toPx(), pillH),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )
        drawText(
            textLayoutResult = liveLabel,
            topLeft = Offset(plotRight + 8.dp.toPx(), pillY + 3.dp.toPx())
        )

        // Interactive crosshair when user taps/drags
        if (selectedOffset != null && selectedOffset in visibleCandles.indices) {
            val c = visibleCandles[selectedOffset]
            val cx = xForOffset(selectedOffset)
            val cy = yForPrice(c.close)
            drawLine(
                color = colors.cyanBright.copy(alpha = 0.65f),
                start = Offset(cx, topPad),
                end = Offset(cx, plotBottom),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )
            drawLine(
                color = colors.cyanBright.copy(alpha = 0.65f),
                start = Offset(plotLeft, cy),
                end = Offset(plotRight, cy),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )
            drawCircle(color = colors.cyanBright, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
        }

        // Bottom X-axis time stamps
        val labelStep = max(1, (visibleCandles.size / 5.0).roundToInt())
        var idx = 0
        while (idx < visibleCandles.size) {
            val x = xForOffset(idx)
            val timeLayout = textMeasurer.measure(
                text = visibleCandles[idx].label,
                style = axisStyle
            )
            drawText(
                textLayoutResult = timeLayout,
                topLeft = Offset((x - timeLayout.size.width / 2f).coerceIn(plotLeft, plotRight - timeLayout.size.width), plotBottom + 5.dp.toPx())
            )
            idx += labelStep
        }
    }
}
