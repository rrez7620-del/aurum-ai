package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "paper_account")
data class PaperAccountEntity(
    @PrimaryKey val id: Int = 1,
    val cashBalance: Double,
    val startingBalance: Double,
    val leverage: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "trade_positions")
data class TradePositionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val side: String,
    val lotSize: Double,
    val entryPrice: Double,
    val stopLoss: Double?,
    val takeProfit: Double?,
    val openedAtMillis: Long,
    val openCandleIndex: Int,
    val isOpen: Boolean,
    val exitPrice: Double?,
    val realizedPnl: Double?,
    val closedAtMillis: Long?
)

@Dao
interface TradeDao {
    @Query("SELECT * FROM paper_account WHERE id = 1")
    fun observeAccount(): Flow<PaperAccountEntity?>

    @Query("SELECT * FROM paper_account WHERE id = 1")
    suspend fun getAccountOnce(): PaperAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: PaperAccountEntity)

    @Query("SELECT * FROM trade_positions ORDER BY openedAtMillis DESC")
    fun observeAllTrades(): Flow<List<TradePositionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: TradePositionEntity): Long

    @Query("SELECT * FROM trade_positions WHERE id = :id")
    suspend fun getTradeById(id: Long): TradePositionEntity?

    @Update
    suspend fun updateTrade(trade: TradePositionEntity)

    @Query("DELETE FROM trade_positions")
    suspend fun deleteAllTrades()

    @Query("SELECT COUNT(*) FROM trade_positions")
    suspend fun countTrades(): Int
}

@Database(
    entities = [PaperAccountEntity::class, TradePositionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TradingDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao

    companion object {
        @Volatile
        private var instance: TradingDatabase? = null

        fun getInstance(context: Context): TradingDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TradingDatabase::class.java,
                    "aurum_ai_trading.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
