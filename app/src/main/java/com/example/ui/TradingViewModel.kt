package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAnalysisState
import com.example.data.AiRepository
import com.example.data.Candle
import com.example.data.ExecutionMarker
import com.example.data.MacroDriver
import com.example.data.MarketEngine
import com.example.data.PlaceholderAiRepository
import com.example.data.remote.GeminiAiRepository
import com.example.data.remote.MacroNewsRepository
import com.example.data.remote.LiveNewsRepository
import com.example.data.LiveNewsItem
import com.example.data.Sp2lSetup
import com.example.data.Sp2lDetector
import com.example.data.Timeframe
import com.example.data.TradeRecord
import com.example.data.TradeSide
import com.example.data.TradingDatabase
import com.example.data.TradingRepository
import com.example.data.remote.LiveMarketRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class WorkstationTab(val label: String) {
    COMMAND("Command"),
    DASHBOARD("Dashboard"),
    TERMINAL("Terminal"),
    HEATMAP("Heatmap"),
    CONSOLE("Console")
}

@Immutable
data class TradingUiState(
    val selectedTab: WorkstationTab = WorkstationTab.TERMINAL,
    val timeframe: Timeframe = Timeframe.H1,
    val candles: List<Candle> = emptyList(),
    val visibleCandleCount: Int = 48,
    val chartPanOffset: Int = 0,
    val isFeedPaused: Boolean = false,
    val showTrendLines: Boolean = true,
    val showZones: Boolean = true,
    val showTradeMarkers: Boolean = true,
    val macroDrivers: List<MacroDriver> = emptyList(),
    val selectedDriverId: String = "geopolitics",
    val aiState: AiAnalysisState = AiAnalysisState.Idle,
    val cashBalance: Double = TradingRepository.DEFAULT_STARTING_BALANCE,
    val startingBalance: Double = TradingRepository.DEFAULT_STARTING_BALANCE,
    val leverage: Int = TradingRepository.DEFAULT_LEVERAGE,
    val allTrades: List<TradeRecord> = emptyList(),
    val orderLotSize: Double = 0.25,
    val stopLossOffset: Double = 8.0,
    val takeProfitOffset: Double = 18.0,
    val useSlTp: Boolean = true,
    val lastMessage: String? = null,
    val tickPulse: Int = 0,
    val isLiveFeed: Boolean = false,
    val feedSource: String = "SIM FEED",
    val isRefreshingFeed: Boolean = false,
    val preferPersian: Boolean = false,
    val sp2lSetups: List<Sp2lSetup> = emptyList(),
    val showSp2l: Boolean = true,
    val liveNews: List<LiveNewsItem> = emptyList(),
    // Mobile grid robot (paper) — educational, high risk style like viral MT demos
    val gridRobotEnabled: Boolean = false,
    val gridBaseLot: Double = 0.10,
    val gridLotMult: Double = 1.5,
    val gridMaxLayers: Int = 6,
    val gridStepUsd: Double = 3.0,
    val gridTakeProfitUsd: Double = 50.0,
    val gridMaxLossUsd: Double = 400.0,
    val gridLastEntryPrice: Double = 0.0,
    val gridLayerCount: Int = 0
) {
    val currentSpotPrice: Double get() = candles.lastOrNull()?.close ?: 2742.50
    val spread: Double get() = 0.24
    val bidPrice: Double get() = currentSpotPrice - spread / 2.0
    val askPrice: Double get() = currentSpotPrice + spread / 2.0
    val referenceOpenPrice: Double get() = candles.firstOrNull()?.open ?: 2718.50
    val changeAbs: Double get() = currentSpotPrice - referenceOpenPrice
    val changePct: Double get() = if (referenceOpenPrice > 0) (changeAbs / referenceOpenPrice) * 100.0 else 0.0
    val highPrice: Double get() = candles.maxOfOrNull { it.high } ?: (currentSpotPrice + 12.0)
    val lowPrice: Double get() = candles.minOfOrNull { it.low } ?: (currentSpotPrice - 12.0)

    val openPositions: List<TradeRecord> get() = allTrades.filter { it.isOpen }
    val closedTrades: List<TradeRecord> get() = allTrades.filter { !it.isOpen }

    val unrealizedPnl: Double
        get() = openPositions.sumOf { it.unrealizedPnl(bidPrice, askPrice) }

    val totalRealizedPnl: Double
        get() = closedTrades.sumOf { it.realizedPnl ?: 0.0 }

    val equity: Double get() = cashBalance + unrealizedPnl

    val usedMargin: Double
        get() = openPositions.sumOf {
            TradingRepository.calculateMarginRequired(it.lotSize, it.entryPrice, leverage)
        }

    val freeMargin: Double get() = (equity - usedMargin).coerceAtLeast(0.0)

    val orderMarginRequired: Double
        get() = TradingRepository.calculateMarginRequired(orderLotSize, currentSpotPrice, leverage)

    val winRatePct: Int
        get() {
            if (closedTrades.isEmpty()) return 0
            val wins = closedTrades.count { (it.realizedPnl ?: 0.0) > 0.0 }
            return ((wins.toDouble() / closedTrades.size) * 100.0).toInt()
        }

    val compositeMacroBias: Float
        get() {
            if (macroDrivers.isEmpty()) return 0f
            val totalWeight = macroDrivers.sumOf { it.volatilityWeight.toDouble() }.toFloat().coerceAtLeast(0.01f)
            return (macroDrivers.sumOf { (it.impactScore * it.volatilityWeight).toDouble() }.toFloat() / totalWeight)
                .coerceIn(-1f, 1f)
        }

    val selectedDriver: MacroDriver?
        get() = macroDrivers.firstOrNull { it.id == selectedDriverId } ?: macroDrivers.firstOrNull()

    val executionMarkers: List<ExecutionMarker>
        get() {
            if (candles.isEmpty()) return emptyList()
            val maxIdx = candles.lastIndex
            return allTrades.take(10).map { trade ->
                val clampedIdx = trade.openCandleIndex.coerceIn(2, maxIdx)
                ExecutionMarker(
                    id = trade.id,
                    candleIndex = clampedIdx,
                    price = trade.entryPrice,
                    isBuy = trade.side == TradeSide.LONG,
                    label = if (trade.isOpen) {
                        val pnl = trade.unrealizedPnl(bidPrice, askPrice)
                        val sign = if (pnl >= 0) "+" else "-"
                        "${if (trade.side == TradeSide.LONG) "BUY" else "SELL"} ${trade.lotSize} · $sign$${String.format(Locale.US, "%.0f", kotlin.math.abs(pnl))}"
                    } else {
                        "${if (trade.side == TradeSide.LONG) "B" else "S"} ${trade.lotSize}"
                    },
                    lotSize = trade.lotSize
                )
            }
        }
}

class TradingViewModel(application: Application) : AndroidViewModel(application) {

    private val marketEngine = MarketEngine()
    private val liveMarket = LiveMarketRepository()
    private val macroNews = MacroNewsRepository()
    private val liveNewsRepo = LiveNewsRepository()
    private val aiRepository: AiRepository = GeminiAiRepository()
    private val repository: TradingRepository = TradingRepository(
        TradingDatabase.getInstance(application).tradeDao()
    )

    private val initialCandles = marketEngine.generateSeries(Timeframe.H1, count = 56)
    private val initialDrivers = marketEngine.seedMacroDrivers()

    private val _uiState = MutableStateFlow(
        TradingUiState(
            candles = initialCandles,
            macroDrivers = initialDrivers,
            selectedDriverId = initialDrivers.firstOrNull { it.id == "geopolitics" }?.id
                ?: initialDrivers.first().id,
            isLiveFeed = false,
            feedSource = "SIM FEED"
        )
    )
    val uiState: StateFlow<TradingUiState> = _uiState.asStateFlow()

    private var gridOrderInFlight = false
    private var tickCounter = 0

    init {
        viewModelScope.launch {
            repository.ensureInitialized(initialCandles.last().close)
            combine(repository.accountFlow, repository.tradesFlow) { account, trades ->
                account to trades
            }.collect { (account, trades) ->
                _uiState.update { state ->
                    state.copy(
                        cashBalance = account?.cashBalance ?: TradingRepository.DEFAULT_STARTING_BALANCE,
                        startingBalance = account?.startingBalance ?: TradingRepository.DEFAULT_STARTING_BALANCE,
                        leverage = account?.leverage ?: TradingRepository.DEFAULT_LEVERAGE,
                        allTrades = trades
                    )
                }
            }
        }

        // First attempt to pull real market data, then keep a light simulation layer on top
        refreshLiveFeed(force = true)
        refreshAiAnalysis()
        refreshLiveNews()
        startLiveSimulation()
        startPeriodicLiveRefresh()
    }

    /** Pull real XAU/USD (Gold) candles from Yahoo Finance. Falls back to simulation on failure. */
    fun refreshLiveFeed(force: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingFeed = true) }
            val tf = _uiState.value.timeframe
            val result = liveMarket.fetchCandles(tf, desiredCount = 56)
            result.onSuccess { live ->
                val sessionOpen = live.candles.firstOrNull()?.open ?: live.lastPrice
                val drivers = runCatching {
                    macroNews.fetchMacroDrivers(live.lastPrice, sessionOpen)
                }.getOrDefault(_uiState.value.macroDrivers)
                val sp2l = recomputeSp2l(live.candles, _uiState.value.preferPersian)
                _uiState.update { state ->
                    state.copy(
                        candles = live.candles,
                        macroDrivers = drivers.ifEmpty { state.macroDrivers },
                        isLiveFeed = true,
                        feedSource = live.source,
                        isRefreshingFeed = false,
                        sp2lSetups = sp2l,
                        lastMessage = "Live feed connected · ${live.source}"
                    )
                }
                refreshLiveNews()
                // Re-seed paper account reference price once we have a real spot
                repository.ensureInitialized(live.lastPrice)
                refreshAiAnalysis(silent = true)
            }.onFailure { err ->
                // Keep existing (sim) candles; just mark feed status
                _uiState.update { state ->
                    state.copy(
                        isLiveFeed = false,
                        feedSource = "SIM FEED",
                        isRefreshingFeed = false,
                        lastMessage = if (force) {
                            "Live feed unavailable · using simulation (${err.message?.take(60) ?: "network error"})"
                        } else state.lastMessage
                    )
                }
            }
        }
    }

    private fun startPeriodicLiveRefresh() {
        viewModelScope.launch {
            while (true) {
                delay(60_000L) // refresh full series every 60s
                if (!_uiState.value.isFeedPaused) {
                    refreshLiveFeed(force = false)
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(180_000L)
                if (!_uiState.value.isFeedPaused) {
                    refreshLiveNews()
                }
            }
        }
    }

    private fun startLiveSimulation() {
        viewModelScope.launch {
            while (true) {
                delay(950L)
                if (!_uiState.value.isFeedPaused) {
                    tickCounter++
                    _uiState.update { state ->
                        // When live feed is active we still apply a very light tick so the
                        // last candle breathes; otherwise full simulation path is used.
                        val nextCandles = marketEngine.applyLiveTick(
                            candles = state.candles,
                            timeframe = state.timeframe,
                            tickCount = tickCounter
                        )
                        val nextDrivers = if (tickCounter % 5 == 0) {
                            marketEngine.jitterMacroDrivers(state.macroDrivers)
                        } else {
                            state.macroDrivers
                        }
                        val sp2l = if (tickCounter % 3 == 0) recomputeSp2l(nextCandles, state.preferPersian) else state.sp2lSetups
                        state.copy(
                            candles = nextCandles,
                            macroDrivers = nextDrivers,
                            tickPulse = state.tickPulse + 1,
                            sp2lSetups = sp2l
                        )
                    }
                    processGridRobot()
                    if (tickCounter % 14 == 0) {
                        refreshAiAnalysis(silent = true)
                    }
                }
            }
        }
    }

    fun selectTab(tab: WorkstationTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectTimeframe(timeframe: Timeframe) {
        if (_uiState.value.timeframe == timeframe) return
        // Switch to sim series immediately for responsiveness, then pull live data
        val newSeries = marketEngine.generateSeries(timeframe, count = 56)
        _uiState.update {
            it.copy(
                timeframe = timeframe,
                candles = newSeries,
                isLiveFeed = false,
                feedSource = "SIM FEED"
            )
        }
        refreshAiAnalysis()
        refreshLiveFeed(force = true)
    }

    fun toggleFeedPaused() {
        _uiState.update { it.copy(isFeedPaused = !it.isFeedPaused) }
    }

    fun toggleTrendLines() {
        _uiState.update { it.copy(showTrendLines = !it.showTrendLines) }
    }

    fun toggleZones() {
        _uiState.update { it.copy(showZones = !it.showZones) }
    }

    fun toggleTradeMarkers() {
        _uiState.update { it.copy(showTradeMarkers = !it.showTradeMarkers) }
    }

    fun zoomIn() {
        _uiState.update { it.copy(visibleCandleCount = (it.visibleCandleCount - 6).coerceAtLeast(16)) }
    }

    fun panChart(deltaCandles: Int) {
        _uiState.update { state ->
            val maxPan = (state.candles.size - state.visibleCandleCount).coerceAtLeast(0)
            val next = (state.chartPanOffset + deltaCandles).coerceIn(0, maxPan)
            state.copy(chartPanOffset = next)
        }
    }

    fun resetChartPan() {
        _uiState.update { it.copy(chartPanOffset = 0) }
    }

    fun zoomOut() {

        _uiState.update { it.copy(visibleCandleCount = (it.visibleCandleCount + 6).coerceAtMost(120)) }
    }

    fun selectMacroDriver(driverId: String) {
        _uiState.update { it.copy(selectedDriverId = driverId) }
    }

    fun adjustLotSize(delta: Double) {
        _uiState.update { state ->
            val next = ((state.orderLotSize + delta) * 100.0).toInt() / 100.0
            state.copy(orderLotSize = next.coerceIn(0.01, 5.0))
        }
    }

    fun setLotSize(lots: Double) {
        _uiState.update { it.copy(orderLotSize = lots.coerceIn(0.01, 5.0)) }
    }

    fun toggleSlTp() {
        _uiState.update { it.copy(useSlTp = !it.useSlTp) }
    }

    fun setStopLossOffset(value: Double) {
        _uiState.update { it.copy(stopLossOffset = value.coerceIn(2.0, 40.0)) }
    }

    fun setTakeProfitOffset(value: Double) {
        _uiState.update { it.copy(takeProfitOffset = value.coerceIn(4.0, 80.0)) }
    }

    
    private fun recomputeSp2l(candles: List<Candle>, preferPersian: Boolean): List<Sp2lSetup> {
        return Sp2lDetector.detect(candles, preferPersian)
    }

    fun toggleSp2l() {
        _uiState.update { it.copy(showSp2l = !it.showSp2l) }
    }

    fun refreshLiveNews() {
        viewModelScope.launch {
            val newsResult = liveNewsRepo.fetchGoldNews()
            newsResult.onSuccess { news ->
                _uiState.update { state ->
                    val drivers = liveNewsRepo.toMacroDrivers(news, state.macroDrivers)
                    state.copy(liveNews = news, macroDrivers = drivers)
                }
            }
        }
    }

    fun setPreferPersian(enabled: Boolean) {
        if (_uiState.value.preferPersian == enabled) return
        _uiState.update { it.copy(preferPersian = enabled) }
        refreshAiAnalysis()
    }

    fun refreshAiAnalysis(silent: Boolean = false) {

        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(aiState = AiAnalysisState.Loading) }
            }
            try {
                val snapshot = _uiState.value
                val result = aiRepository.analyzeChart(
                    candles = snapshot.candles,
                    timeframe = snapshot.timeframe,
                    macroDrivers = snapshot.macroDrivers,
                    preferPersian = snapshot.preferPersian
                )
                _uiState.update { it.copy(aiState = AiAnalysisState.Ready(result)) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(aiState = AiAnalysisState.Error(e.localizedMessage ?: "Analysis failed"))
                }
            }
        }
    }

    fun executeOrder(side: TradeSide) {
        val state = _uiState.value
        val fillPrice = if (side == TradeSide.LONG) state.askPrice else state.bidPrice
        val candleIdx = (state.candles.lastIndex).coerceAtLeast(0)
        viewModelScope.launch {
            val result = repository.openMarketOrder(
                side = side,
                lotSize = state.orderLotSize,
                entryPrice = fillPrice,
                stopLossOffset = if (state.useSlTp) state.stopLossOffset else null,
                takeProfitOffset = if (state.useSlTp) state.takeProfitOffset else null,
                candleIndex = candleIdx
            )
            result.onSuccess {
                val sideLabel = if (side == TradeSide.LONG) "BUY LONG" else "SELL SHORT"
                _uiState.update {
                    it.copy(
                        lastMessage = "$sideLabel ${String.format(Locale.US, "%.2f", state.orderLotSize)} XAU/USD @ ${String.format(Locale.US, "$%,.2f", fillPrice)}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(lastMessage = err.localizedMessage ?: "Unable to execute order")
                }
            }
        }
    }

    fun closePosition(tradeId: Long) {
        val state = _uiState.value
        viewModelScope.launch {
            val result = repository.closePosition(tradeId, state.bidPrice, state.askPrice)
            result.onSuccess { pnl ->
                val sign = if (pnl >= 0) "+" else "-"
                _uiState.update {
                    it.copy(lastMessage = "Closed position · P&L $sign$${String.format(Locale.US, "%,.2f", kotlin.math.abs(pnl))}")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(lastMessage = err.localizedMessage ?: "Unable to close position") }
            }
        }
    }

    fun resetAccount() {
        viewModelScope.launch {
            repository.resetAccount()
            _uiState.update { it.copy(lastMessage = "Virtual account reset to $100,000.00") }
        }
    }


    fun toggleGridRobot() {
        _uiState.update { state ->
            val on = !state.gridRobotEnabled
            state.copy(
                gridRobotEnabled = on,
                lastMessage = if (on) {
                    if (state.preferPersian) "ربات گرید موبایل روشن شد (حساب مجازی)"
                    else "Mobile grid robot ON (paper account)"
                } else {
                    if (state.preferPersian) "ربات گرید خاموش شد"
                    else "Mobile grid robot OFF"
                }
            )
        }
        if (_uiState.value.gridRobotEnabled) {
            processGridRobot(forceOpen = true)
        }
    }

    fun setGridParams(
        baseLot: Double? = null,
        mult: Double? = null,
        maxLayers: Int? = null,
        stepUsd: Double? = null,
        tpUsd: Double? = null,
        maxLossUsd: Double? = null
    ) {
        _uiState.update { s ->
            s.copy(
                gridBaseLot = baseLot?.coerceIn(0.01, 5.0) ?: s.gridBaseLot,
                gridLotMult = mult?.coerceIn(1.1, 3.0) ?: s.gridLotMult,
                gridMaxLayers = maxLayers?.coerceIn(1, 12) ?: s.gridMaxLayers,
                gridStepUsd = stepUsd?.coerceIn(0.5, 30.0) ?: s.gridStepUsd,
                gridTakeProfitUsd = tpUsd?.coerceIn(5.0, 5000.0) ?: s.gridTakeProfitUsd,
                gridMaxLossUsd = maxLossUsd?.coerceIn(20.0, 20000.0) ?: s.gridMaxLossUsd
            )
        }
    }

    /**
     * Paper-trading grid/averaging robot mirroring viral MT mobile demos.
     * Does NOT connect to real MetaTrader mobile (EAs cannot run there).
     */
    private fun processGridRobot(forceOpen: Boolean = false) {
        val state = _uiState.value
        if (!state.gridRobotEnabled) return
        val longs = state.openPositions.filter { it.side == TradeSide.LONG }
        val floatPnl = longs.sumOf { it.unrealizedPnl(state.bidPrice, state.askPrice) }

        // Basket exits
        if (longs.isNotEmpty() && floatPnl >= state.gridTakeProfitUsd) {
            viewModelScope.launch {
                longs.forEach { repository.closePosition(it.id, state.bidPrice, state.askPrice) }
                _uiState.update {
                    it.copy(
                        gridLayerCount = 0,
                        gridLastEntryPrice = 0.0,
                        lastMessage = if (it.preferPersian)
                            "ربات: سبد با سود $${String.format(Locale.US, "%.2f", floatPnl)} بسته شد"
                        else
                            "Robot: basket closed +$${String.format(Locale.US, "%.2f", floatPnl)}"
                    )
                }
            }
            return
        }
        if (longs.isNotEmpty() && floatPnl <= -kotlin.math.abs(state.gridMaxLossUsd)) {
            viewModelScope.launch {
                longs.forEach { repository.closePosition(it.id, state.bidPrice, state.askPrice) }
                _uiState.update {
                    it.copy(
                        gridRobotEnabled = false,
                        gridLayerCount = 0,
                        gridLastEntryPrice = 0.0,
                        lastMessage = if (it.preferPersian)
                            "ربات: حد ضرر سبد — ربات متوقف شد"
                        else
                            "Robot: max basket loss — stopped"
                    )
                }
            }
            return
        }

        val layers = longs.size
        if (layers >= state.gridMaxLayers) return

        val ask = state.askPrice
        if (gridOrderInFlight) return
        val shouldOpen = when {
            layers == 0 -> true
            else -> {
                val last = longs.maxByOrNull { it.openedAtMillis }?.entryPrice ?: state.gridLastEntryPrice
                last > 0.0 && ask <= last - state.gridStepUsd
            }
        }
        if (!shouldOpen) return

        val lot = (state.gridBaseLot * Math.pow(state.gridLotMult, layers.toDouble()))
            .let { ((it * 100.0).toInt() / 100.0).coerceIn(0.01, 20.0) }

        gridOrderInFlight = true
        viewModelScope.launch {
            try {
            val result = repository.openMarketOrder(
                side = TradeSide.LONG,
                lotSize = lot,
                entryPrice = ask,
                stopLossOffset = null,
                takeProfitOffset = null,
                candleIndex = state.candles.lastIndex.coerceAtLeast(0)
            )
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        gridLayerCount = layers + 1,
                        gridLastEntryPrice = ask,
                        lastMessage = if (it.preferPersian)
                            "ربات گرید: BUY ${String.format(Locale.US, "%.2f", lot)} @ ${String.format(Locale.US, "$%,.2f", ask)} · لایه ${layers + 1}"
                        else
                            "Grid robot: BUY ${String.format(Locale.US, "%.2f", lot)} @ ${String.format(Locale.US, "$%,.2f", ask)} · layer ${layers + 1}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(lastMessage = err.localizedMessage ?: "Grid robot order failed")
                }
            }
            } finally {
                gridOrderInFlight = false
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(lastMessage = null) }
    }
}
