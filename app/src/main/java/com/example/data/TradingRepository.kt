package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TradingRepository(private val dao: TradeDao) {

    val accountFlow: Flow<PaperAccountEntity?> = dao.observeAccount()

    val tradesFlow: Flow<List<TradeRecord>> = dao.observeAllTrades().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureInitialized(referencePrice: Double) {
        if (dao.getAccountOnce() == null) {
            val now = System.currentTimeMillis()
            dao.upsertAccount(
                PaperAccountEntity(
                    id = 1,
                    cashBalance = DEFAULT_STARTING_BALANCE,
                    startingBalance = DEFAULT_STARTING_BALANCE,
                    leverage = DEFAULT_LEVERAGE,
                    updatedAtMillis = now
                )
            )
            // Seed initial simulated trades so execution points & console history feel alive immediately
            if (dao.countTrades() == 0) {
                val longEntry = (referencePrice - 11.40)
                val shortEntry = (referencePrice - 3.60)
                dao.insertTrade(
                    TradePositionEntity(
                        symbol = "XAU/USD",
                        side = TradeSide.LONG.name,
                        lotSize = 0.25,
                        entryPrice = longEntry,
                        stopLoss = longEntry - 9.50,
                        takeProfit = longEntry + 24.00,
                        openedAtMillis = now - 3_600_000L * 4,
                        openCandleIndex = 34,
                        isOpen = true,
                        exitPrice = null,
                        realizedPnl = null,
                        closedAtMillis = null
                    )
                )
                dao.insertTrade(
                    TradePositionEntity(
                        symbol = "XAU/USD",
                        side = TradeSide.LONG.name,
                        lotSize = 0.15,
                        entryPrice = referencePrice - 22.80,
                        stopLoss = referencePrice - 30.00,
                        takeProfit = referencePrice - 8.00,
                        openedAtMillis = now - 3_600_000L * 19,
                        openCandleIndex = 18,
                        isOpen = false,
                        exitPrice = referencePrice - 13.10,
                        realizedPnl = (9.70) * (0.15 * 100.0),
                        closedAtMillis = now - 3_600_000L * 11
                    )
                )
                dao.insertTrade(
                    TradePositionEntity(
                        symbol = "XAU/USD",
                        side = TradeSide.SHORT.name,
                        lotSize = 0.10,
                        entryPrice = shortEntry,
                        stopLoss = shortEntry + 7.50,
                        takeProfit = shortEntry - 12.00,
                        openedAtMillis = now - 3_600_000L * 9,
                        openCandleIndex = 26,
                        isOpen = false,
                        exitPrice = shortEntry + 2.40,
                        realizedPnl = (-2.40) * (0.10 * 100.0),
                        closedAtMillis = now - 3_600_000L * 6
                    )
                )
                // Reflect closed P&L in initial cash balance
                val seededCash = DEFAULT_STARTING_BALANCE + (9.70 * 15.0) - (2.40 * 10.0)
                dao.upsertAccount(
                    PaperAccountEntity(
                        id = 1,
                        cashBalance = seededCash,
                        startingBalance = DEFAULT_STARTING_BALANCE,
                        leverage = DEFAULT_LEVERAGE,
                        updatedAtMillis = now
                    )
                )
            }
        }
    }

    suspend fun openMarketOrder(
        side: TradeSide,
        lotSize: Double,
        entryPrice: Double,
        stopLossOffset: Double?,
        takeProfitOffset: Double?,
        candleIndex: Int
    ): Result<TradeRecord> {
        val account = dao.getAccountOnce()
            ?: return Result.failure(IllegalStateException("Virtual account unavailable"))
        val requiredMargin = calculateMarginRequired(lotSize, entryPrice, account.leverage)
        if (requiredMargin > account.cashBalance) {
            return Result.failure(IllegalStateException("Insufficient free margin for $lotSize lot"))
        }

        val sl = stopLossOffset?.takeIf { it > 0 }?.let {
            if (side == TradeSide.LONG) entryPrice - it else entryPrice + it
        }
        val tp = takeProfitOffset?.takeIf { it > 0 }?.let {
            if (side == TradeSide.LONG) entryPrice + it else entryPrice - it
        }

        val entity = TradePositionEntity(
            symbol = "XAU/USD",
            side = side.name,
            lotSize = lotSize,
            entryPrice = entryPrice,
            stopLoss = sl,
            takeProfit = tp,
            openedAtMillis = System.currentTimeMillis(),
            openCandleIndex = candleIndex,
            isOpen = true,
            exitPrice = null,
            realizedPnl = null,
            closedAtMillis = null
        )
        val newId = dao.insertTrade(entity)
        return Result.success(entity.copy(id = newId).toDomain())
    }

    suspend fun closePosition(tradeId: Long, bidPrice: Double, askPrice: Double): Result<Double> {
        val entity = dao.getTradeById(tradeId)
            ?: return Result.failure(IllegalArgumentException("Position not found"))
        if (!entity.isOpen) {
            return Result.failure(IllegalStateException("Position is already closed"))
        }

        val side = runCatching { TradeSide.valueOf(entity.side) }.getOrDefault(TradeSide.LONG)
        val exitPrice = if (side == TradeSide.LONG) bidPrice else askPrice
        val contractOunces = entity.lotSize * 100.0
        val pnl = if (side == TradeSide.LONG) {
            (exitPrice - entity.entryPrice) * contractOunces
        } else {
            (entity.entryPrice - exitPrice) * contractOunces
        }

        val now = System.currentTimeMillis()
        dao.updateTrade(
            entity.copy(
                isOpen = false,
                exitPrice = exitPrice,
                realizedPnl = pnl,
                closedAtMillis = now
            )
        )

        val account = dao.getAccountOnce()
        if (account != null) {
            dao.upsertAccount(
                account.copy(
                    cashBalance = account.cashBalance + pnl,
                    updatedAtMillis = now
                )
            )
        }
        return Result.success(pnl)
    }

    suspend fun resetAccount() {
        val now = System.currentTimeMillis()
        dao.deleteAllTrades()
        dao.upsertAccount(
            PaperAccountEntity(
                id = 1,
                cashBalance = DEFAULT_STARTING_BALANCE,
                startingBalance = DEFAULT_STARTING_BALANCE,
                leverage = DEFAULT_LEVERAGE,
                updatedAtMillis = now
            )
        )
    }

    companion object {
        const val DEFAULT_STARTING_BALANCE = 100_000.0
        const val DEFAULT_LEVERAGE = 20

        fun calculateMarginRequired(lotSize: Double, price: Double, leverage: Int = DEFAULT_LEVERAGE): Double {
            val notional = lotSize * 100.0 * price
            return notional / leverage.coerceAtLeast(1)
        }
    }
}

private fun TradePositionEntity.toDomain(): TradeRecord = TradeRecord(
    id = id,
    symbol = symbol,
    side = runCatching { TradeSide.valueOf(side) }.getOrDefault(TradeSide.LONG),
    lotSize = lotSize,
    entryPrice = entryPrice,
    stopLoss = stopLoss,
    takeProfit = takeProfit,
    openedAtMillis = openedAtMillis,
    openCandleIndex = openCandleIndex,
    isOpen = isOpen,
    exitPrice = exitPrice,
    realizedPnl = realizedPnl,
    closedAtMillis = closedAtMillis
)
