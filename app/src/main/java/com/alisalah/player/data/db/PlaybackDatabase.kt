package com.alisalah.player.data.db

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

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey
    val uri: String,
    val displayName: String,
    val folderPath: String,
    val positionMs: Long,
    val durationMs: Long,
    val watched: Boolean,
    val lastPlayedAt: Long,
    val subtitleUri: String? = null,
    val audioLanguage: String? = null,
    val playbackSpeed: Float = 1.0f,
    val isAudio: Boolean = false
)

@Dao
interface PlaybackHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PlaybackHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<PlaybackHistoryEntity>)

    @Query("SELECT * FROM playback_history WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): PlaybackHistoryEntity?

    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAt DESC")
    suspend fun getAll(): List<PlaybackHistoryEntity>

    @Query("SELECT * FROM playback_history ORDER BY lastPlayedAt DESC")
    fun observeAll(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE positionMs > 3000 AND watched = 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun observeContinueWatching(limit: Int = 20): Flow<List<PlaybackHistoryEntity>>

    @Query("UPDATE playback_history SET watched = :watched, positionMs = CASE WHEN :watched THEN 0 ELSE positionMs END WHERE uri = :uri")
    suspend fun setWatched(uri: String, watched: Boolean)

    @Query("UPDATE playback_history SET audioLanguage = :language WHERE uri = :uri")
    suspend fun updateAudioLanguage(uri: String, language: String?)

    @Query("DELETE FROM playback_history WHERE uri = :uri")
    suspend fun deleteByUri(uri: String)

    @Query("DELETE FROM playback_history WHERE uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)

    @Query("DELETE FROM playback_history")
    suspend fun clearAll()
}

@Database(
    entities = [PlaybackHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PlaybackDatabase : RoomDatabase() {
    abstract fun historyDao(): PlaybackHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: PlaybackDatabase? = null

        fun getInstance(context: Context): PlaybackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlaybackDatabase::class.java,
                    "alisalah_player.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
