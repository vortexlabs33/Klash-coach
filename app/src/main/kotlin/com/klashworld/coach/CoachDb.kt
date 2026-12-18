package com.klashworld.coach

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

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val canonicalName: String,
    val primaryPos: String = "UNK",
    val lastRating: Int? = null,
    val appearances: Int = 0
)

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val formationStart: String? = null,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0
)

@Entity(tableName = "recommendations_log")
data class RecommendationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val matchId: Long?,
    val category: String,
    val text: String,
    val outcome: String,
    val createdAtMs: Long
)

@Dao
interface CoachDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayer(player: PlayerEntity): Long

    @Query("SELECT * FROM players ORDER BY canonicalName ASC")
    suspend fun getAllPlayers(): List<PlayerEntity>

    @Insert
    suspend fun insertMatch(match: MatchEntity): Long

    @Insert
    suspend fun logRecommendation(entry: RecommendationLogEntity): Long
}

@Database(
    entities = [PlayerEntity::class, MatchEntity::class, RecommendationLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CoachDatabase : RoomDatabase() {
    abstract fun coachDao(): CoachDao

    companion object {
        @Volatile
        private var INSTANCE: CoachDatabase? = null

        fun get(context: Context): CoachDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoachDatabase::class.java,
                    "klash_coach.db"
                ).build().also { INSTANCE = it }
            }
    }
}
