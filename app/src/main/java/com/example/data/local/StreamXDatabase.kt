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

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String,
    val url: String,
    val logo: String,
    val groupTitle: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "continue_watching")
data class ContinueWatchingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val logo: String,
    val groupTitle: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_playlists")
data class UserPlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val kind: String,
    val enabled: Boolean = true,
    val itemCount: Int = 0,
    val lastError: String = "",
)

@Entity(tableName = "hidden_channels")
data class HiddenChannelEntity(
    @PrimaryKey val channelId: String,
    val hiddenAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "maker_items")
data class MakerItemEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val title: String,
    val url: String,
    val logo: String,
    val groupTitle: String,
    val tvgId: String,
)

@Entity(tableName = "followed_teams")
data class FollowedTeamEntity(
    @PrimaryKey val teamName: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "error_logs")
data class ErrorLogEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val scope: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Dao
interface StreamXDao {
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteFavorite(id: String)

    @Query("DELETE FROM favorites")
    suspend fun clearFavorites()

    @Query("SELECT * FROM continue_watching ORDER BY updatedAt DESC LIMIT 30")
    fun observeContinueWatching(): Flow<List<ContinueWatchingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContinueWatching(entity: ContinueWatchingEntity)

    @Query("DELETE FROM continue_watching WHERE id = :id")
    suspend fun deleteContinueWatching(id: String)

    @Query("DELETE FROM continue_watching")
    suspend fun clearContinueWatching()

    @Query("SELECT * FROM user_playlists ORDER BY name ASC")
    fun observeUserPlaylists(): Flow<List<UserPlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserPlaylist(entity: UserPlaylistEntity)

    @Query("DELETE FROM user_playlists WHERE id = :id")
    suspend fun deleteUserPlaylist(id: String)

    @Query("SELECT channelId FROM hidden_channels")
    fun observeHiddenChannelIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHiddenChannel(entity: HiddenChannelEntity)

    @Query("DELETE FROM hidden_channels")
    suspend fun clearHiddenChannels()

    @Query("SELECT * FROM maker_items ORDER BY rowId ASC")
    fun observeMakerItems(): Flow<List<MakerItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMakerItem(entity: MakerItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMakerItems(entities: List<MakerItemEntity>)

    @Query("DELETE FROM maker_items WHERE rowId = :rowId")
    suspend fun deleteMakerItem(rowId: Long)

    @Query("DELETE FROM maker_items")
    suspend fun clearMakerItems()

    @Query("SELECT teamName FROM followed_teams ORDER BY teamName ASC")
    fun observeFollowedTeams(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowedTeam(entity: FollowedTeamEntity)

    @Query("DELETE FROM followed_teams WHERE teamName = :name")
    suspend fun deleteFollowedTeam(name: String)

    @Query("SELECT * FROM error_logs ORDER BY timestamp DESC LIMIT 25")
    fun observeErrorLogs(): Flow<List<ErrorLogEntity>>

    @Insert
    suspend fun insertErrorLog(entity: ErrorLogEntity)

    @Query("DELETE FROM error_logs")
    suspend fun clearErrorLogs()
}

@Database(
    entities = [
        FavoriteEntity::class,
        ContinueWatchingEntity::class,
        UserPlaylistEntity::class,
        HiddenChannelEntity::class,
        MakerItemEntity::class,
        FollowedTeamEntity::class,
        ErrorLogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class StreamXDatabase : RoomDatabase() {
    abstract fun dao(): StreamXDao

    companion object {
        @Volatile
        private var INSTANCE: StreamXDatabase? = null

        fun getInstance(context: Context): StreamXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StreamXDatabase::class.java,
                    "streamx.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
