package com.northfield.vectorquote.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_quotes")
data class SavedQuoteEntity(
    @PrimaryKey val id: String,
    val partName: String,
    val format: String,
    val widthMm: Double,
    val heightMm: Double,
    val cutLengthMm: Double,
    val pierceCount: Int,
    val openLoopCount: Int,
    val machineName: String,
    val materialName: String,
    val quantity: Int,
    val machineMinutes: Double,
    val unitPrice: Double,
    val batchTotalPrice: Double,
    val marginPercent: Double,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val rawVectorContent: String,
    val syncedToCloud: Boolean = false,
)

@Entity(tableName = "custom_machines")
data class CustomMachineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val cutFeedMmPerMin: Double,
    val engraveFeedMmPerMin: Double,
    val rapidRateMmPerMin: Double,
    val accelerationMmPerSec2: Double,
    val pierceDelaySeconds: Double,
    val drillCycleSeconds: Double,
    val kerfWidthMm: Double,
    val shopHourlyRate: Double,
    val gasPowerPerHour: Double,
    val pierceConsumableCost: Double,
    val bitWearPerMeter: Double,
)

@Dao
interface QuoteDao {
    @Query("SELECT * FROM saved_quotes ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<SavedQuoteEntity>>

    @Query("SELECT * FROM saved_quotes ORDER BY updatedAtEpochMs DESC")
    suspend fun getAll(): List<SavedQuoteEntity>

    @Query("SELECT * FROM saved_quotes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedQuoteEntity?

    @Upsert
    suspend fun upsert(quote: SavedQuoteEntity)

    @Query("DELETE FROM saved_quotes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MachineDao {
    @Query("SELECT * FROM custom_machines ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomMachineEntity>>

    @Query("SELECT * FROM custom_machines ORDER BY name ASC")
    suspend fun getAll(): List<CustomMachineEntity>

    @Upsert
    suspend fun upsert(machine: CustomMachineEntity)

    @Query("DELETE FROM custom_machines WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [SavedQuoteEntity::class, CustomMachineEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class VectorQuoteDatabase : RoomDatabase() {
    abstract fun quoteDao(): QuoteDao
    abstract fun machineDao(): MachineDao

    companion object {
        @Volatile
        private var instance: VectorQuoteDatabase? = null

        fun getInstance(context: Context): VectorQuoteDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VectorQuoteDatabase::class.java,
                    "vector_quote.db",
                ).build().also { instance = it }
            }
        }
    }
}
