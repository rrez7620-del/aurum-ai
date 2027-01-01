package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.CandlestickChartCard
import com.example.ui.components.DashboardScreen
import com.example.ui.components.CommandCenterScreen
import com.example.ui.components.FundamentalHeatmapCard
import com.example.ui.components.QuickOrderExecutionBar
import com.example.ui.components.TerminalHeader
import com.example.ui.components.VirtualTradingConsoleCard
import com.example.ui.theme.AurumTokens
import com.example.ui.theme.MonoTextStyles

@Composable
fun MainWorkstationScreen(
    viewModel: TradingViewModel,
    onToggleLanguage: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AurumTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.lastMessage) {
        val msg = state.lastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            viewModel.clearMessage()
        }
    }

    val previewBgPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_obsidian_gold_bg_1798720382471)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.voidBg)
    ) {
        // Subtle 8K obsidian & brushed gold light backdrop
        AsyncImage(
            model = R.drawable.img_obsidian_gold_bg_1798720382471,
            contentDescription = stringResource(R.string.cd_ambient_bg),
            placeholder = previewBgPainter,
            error = previewBgPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.52f)
        )

        // Subtle vignette to maximize chart readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.voidBg.copy(alpha = 0.25f),
                            colors.voidBg.copy(alpha = 0.72f),
                            colors.voidBg.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideWorkstation = maxWidth >= 720.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = colors.elevatedBg,
                            contentColor = colors.goldBright,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                },
                bottomBar = {
                    if (!isWideWorkstation) {
                        WorkstationBottomNav(
                            selectedTab = state.selectedTab,
                            openPositionCount = state.openPositions.size,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                if (isWideWorkstation) {
                    WideWorkstationLayout(
                        state = state,
                        viewModel = viewModel,
                        onToggleLanguage = onToggleLanguage,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                } else {
                    if (state.selectedTab != WorkstationTab.TERMINAL) {
                        BackHandler { viewModel.selectTab(WorkstationTab.TERMINAL) }
                    }
                    CompactWorkstationLayout(
                        state = state,
                        viewModel = viewModel,
                        onToggleLanguage = onToggleLanguage,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun WideWorkstationLayout(
    state: TradingUiState,
    viewModel: TradingViewModel,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TerminalHeader(
            state = state,
            isWideLayout = true,
            onTogglePause = viewModel::toggleFeedPaused,
            onToggleLanguage = onToggleLanguage
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Central Focus: Live Candlestick Chart + Quick Trade Execution Strip
            Column(
                modifier = Modifier
                    .weight(1.70f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CandlestickChartCard(
                    state = state,
                    chartHeight = 320.dp,
                    onSelectTimeframe = viewModel::selectTimeframe,
                    onToggleTrendLines = viewModel::toggleTrendLines,
                    onToggleZones = viewModel::toggleZones,
                    onToggleTradeMarkers = viewModel::toggleTradeMarkers,
                    onToggleSp2l = viewModel::toggleSp2l,
                    onZoomIn = viewModel::zoomIn,
                    onZoomOut = viewModel::zoomOut,
                            onPanChart = viewModel::panChart,
                            onResetChartPan = viewModel::resetChartPan,
                    onRefreshAi = { viewModel.refreshAiAnalysis() }
                )
                QuickOrderExecutionBar(
                    state = state,
                    onAdjustLot = viewModel::adjustLotSize,
                    onSetLot = viewModel::setLotSize,
                    onToggleSlTp = viewModel::toggleSlTp,
                    onExecuteOrder = viewModel::executeOrder
                )
            }

            // Right Intelligence Rail: Fundamental Impact Heatmap + Virtual Trading Console
            Column(
                modifier = Modifier
                    .weight(1.08f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FundamentalHeatmapCard(
                    state = state,
                    onSelectDriver = viewModel::selectMacroDriver
                )
                VirtualTradingConsoleCard(
                    state = state,
                    onAdjustLot = viewModel::adjustLotSize,
                    onSetLot = viewModel::setLotSize,
                    onToggleSlTp = viewModel::toggleSlTp,
                    onExecuteOrder = viewModel::executeOrder,
                    onClosePosition = viewModel::closePosition,
                    onResetAccount = viewModel::resetAccount,
                    onToggleGridRobot = viewModel::toggleGridRobot,
                    showTicket = false
                )
            }
        }
    }
}

@Composable
private fun CompactWorkstationLayout(
    state: TradingUiState,
    viewModel: TradingViewModel,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TerminalHeader(
            state = state,
            isWideLayout = false,
            onTogglePause = viewModel::toggleFeedPaused,
            onToggleLanguage = onToggleLanguage
        )

        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
            label = "tab_content"
        ) { tab ->
            when (tab) {
                WorkstationTab.COMMAND -> {
                    CommandCenterScreen(state = state)
                }
                WorkstationTab.DASHBOARD -> {
                    DashboardScreen(state = state)
                }

                WorkstationTab.TERMINAL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CandlestickChartCard(
                            state = state,
                            chartHeight = 420.dp,
                            onSelectTimeframe = viewModel::selectTimeframe,
                            onToggleTrendLines = viewModel::toggleTrendLines,
                            onToggleZones = viewModel::toggleZones,
                            onToggleTradeMarkers = viewModel::toggleTradeMarkers,
                    onToggleSp2l = viewModel::toggleSp2l,
                            onZoomIn = viewModel::zoomIn,
                            onZoomOut = viewModel::zoomOut,
                            onPanChart = viewModel::panChart,
                            onResetChartPan = viewModel::resetChartPan,
                            onRefreshAi = { viewModel.refreshAiAnalysis() }
                        )
                        QuickOrderExecutionBar(
                            state = state,
                            onAdjustLot = viewModel::adjustLotSize,
                            onSetLot = viewModel::setLotSize,
                            onToggleSlTp = viewModel::toggleSlTp,
                            onExecuteOrder = viewModel::executeOrder
                        )
                    }
                }

                WorkstationTab.HEATMAP -> {
                    FundamentalHeatmapCard(
                        state = state,
                        onSelectDriver = viewModel::selectMacroDriver
                    )
                }

                WorkstationTab.CONSOLE -> {
                    VirtualTradingConsoleCard(
                        state = state,
                        onAdjustLot = viewModel::adjustLotSize,
                        onSetLot = viewModel::setLotSize,
                        onToggleSlTp = viewModel::toggleSlTp,
                        onExecuteOrder = viewModel::executeOrder,
                        onClosePosition = viewModel::closePosition,
                        onResetAccount = viewModel::resetAccount,
                    onToggleGridRobot = viewModel::toggleGridRobot,
                        showTicket = true
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun WorkstationBottomNav(
    selectedTab: WorkstationTab,
    openPositionCount: Int,
    onSelectTab: (WorkstationTab) -> Unit
) {
    val colors = AurumTokens.colors
    NavigationBar(
        containerColor = colors.voidBg.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        WorkstationTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                WorkstationTab.COMMAND -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                WorkstationTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                WorkstationTab.TERMINAL -> if (selected) Icons.Rounded.CandlestickChart else Icons.Outlined.CandlestickChart
                WorkstationTab.HEATMAP -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
                WorkstationTab.CONSOLE -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
            }
            val labelText = when (tab) {
                WorkstationTab.COMMAND -> stringResource(R.string.nav_command)
                WorkstationTab.DASHBOARD -> stringResource(R.string.nav_dashboard)
                WorkstationTab.TERMINAL -> stringResource(R.string.nav_terminal)
                WorkstationTab.HEATMAP -> stringResource(R.string.nav_heatmap)
                WorkstationTab.CONSOLE -> if (openPositionCount > 0) "${stringResource(R.string.nav_console)} ($openPositionCount)" else stringResource(R.string.nav_console)
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = labelText,
                        style = MonoTextStyles.MicroBadge
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.goldBright,
                    selectedTextColor = colors.goldBright,
                    indicatorColor = colors.goldMutedBg,
                    unselectedIconColor = colors.textMuted,
                    unselectedTextColor = colors.textMuted
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
            )
        }
    }
}
