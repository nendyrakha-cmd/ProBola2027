package com.example.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_matches")
data class SavedMatchEntity(
    @PrimaryKey val eventId: String,
    val leagueSlug: String,
    val leagueName: String,
    val homeName: String,
    val homeShort: String,
    val homeLogo: String?,
    val awayName: String,
    val awayShort: String,
    val awayLogo: String?,
    val kickoffTimeDisplay: String,
    val dateDisplay: String,
    val statusLabel: String,
    val homeXg: Double,
    val awayXg: Double,
    val ouPick: String,
    val ahPick: String,
    val cornerPick: String,
    val cardPick: String,
    val medicalEntries: Double,
    val savedAtMs: Long
)

@Dao
interface SavedMatchDao {
    @Query("SELECT * FROM saved_matches ORDER BY savedAtMs DESC")
    fun observeAll(): Flow<List<SavedMatchEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM saved_matches WHERE eventId = :eventId)")
    fun observeIsSaved(eventId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedMatchEntity)

    @Query("DELETE FROM saved_matches WHERE eventId = :eventId")
    suspend fun deleteById(eventId: String)
}

@Database(entities = [SavedMatchEntity::class], version = 1, exportSchema = false)
abstract class PitchIqDatabase : RoomDatabase() {
    abstract fun savedMatchDao(): SavedMatchDao

    companion object {
        @Volatile
        private var INSTANCE: PitchIqDatabase? = null

        fun getInstance(context: Context): PitchIqDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PitchIqDatabase::class.java,
                    "pitchiq_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
