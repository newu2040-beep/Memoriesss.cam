package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoriesssDao {
    // Memories
    @Query("SELECT * FROM memories ORDER BY timestamp DESC")
    fun observeAllMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories")
    suspend fun getAllMemoriesOnce(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun observeFavoriteMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    suspend fun getMemoryById(id: Long): MemoryEntity?

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    fun observeMemoryById(id: Long): Flow<MemoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Delete
    suspend fun deleteMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id IN (:ids)")
    suspend fun deleteMemoriesByIds(ids: List<Long>)

    @Query("UPDATE memories SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    // Albums
    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt DESC")
    fun observeAlbumsWithMemories(): Flow<List<AlbumWithMemories>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Update
    suspend fun updateAlbum(album: AlbumEntity)

    @Delete
    suspend fun deleteAlbum(album: AlbumEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addMemoryToAlbum(ref: MemoryAlbumCrossRef)

    @Query("DELETE FROM memory_album_cross_ref WHERE memoryId = :memoryId AND albumId = :albumId")
    suspend fun removeMemoryFromAlbum(memoryId: Long, albumId: Long)

    @Query("SELECT albumId FROM memory_album_cross_ref WHERE memoryId = :memoryId")
    fun observeAlbumIdsForMemory(memoryId: Long): Flow<List<Long>>

    // Custom Presets
    @Query("SELECT * FROM custom_presets ORDER BY createdAt DESC")
    fun observeCustomPresets(): Flow<List<CustomPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomPreset(preset: CustomPresetEntity): Long

    @Update
    suspend fun updateCustomPreset(preset: CustomPresetEntity)

    @Delete
    suspend fun deleteCustomPreset(preset: CustomPresetEntity)

    // Daily Challenges
    @Query("SELECT * FROM challenge_logs ORDER BY completedAt DESC")
    fun observeChallengeLogs(): Flow<List<ChallengeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun logChallenge(entry: ChallengeLogEntity)
}
