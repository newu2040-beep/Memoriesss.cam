package com.example.data.repository

import android.net.Uri
import com.example.data.db.AlbumEntity
import com.example.data.db.AlbumWithMemories
import com.example.data.db.ChallengeLogEntity
import com.example.data.db.CustomPresetEntity
import com.example.data.db.MemoryAlbumCrossRef
import com.example.data.db.MemoryEntity
import com.example.data.db.MemoriesssDao
import com.example.data.media.MediaStorageManager
import com.example.data.model.AutoCleanupScope
import com.example.data.model.ExifMetadata
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.prefs.PreferencesManager
import com.example.data.prefs.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.io.File

class MemoriesssRepository(
    private val dao: MemoriesssDao,
    val mediaStorage: MediaStorageManager,
    val preferences: PreferencesManager
) {
    val allMemories: Flow<List<MemoryEntity>> = dao.observeAllMemories()
    val favoriteMemories: Flow<List<MemoryEntity>> = dao.observeFavoriteMemories()
    val albumsWithMemories: Flow<List<AlbumWithMemories>> = dao.observeAlbumsWithMemories()
    val customPresets: Flow<List<CustomPresetEntity>> = dao.observeCustomPresets()
    val challengeLogs: Flow<List<ChallengeLogEntity>> = dao.observeChallengeLogs()
    val userPreferences: Flow<UserPreferences> = preferences.preferencesFlow

    fun observeMemory(id: Long): Flow<MemoryEntity?> = dao.observeMemoryById(id)
    fun observeAlbumIdsForMemory(memoryId: Long): Flow<List<Long>> = dao.observeAlbumIdsForMemory(memoryId)

    suspend fun getMemory(id: Long): MemoryEntity? = dao.getMemoryById(id)

    suspend fun saveMemory(memory: MemoryEntity): Long = dao.insertMemory(memory)

    suspend fun updateMemory(memory: MemoryEntity) = dao.updateMemory(memory)

    suspend fun toggleFavorite(memory: MemoryEntity) = dao.setFavorite(memory.id, !memory.isFavorite)

    suspend fun deleteMemory(memory: MemoryEntity) {
        dao.deleteMemory(memory)
        val paths = listOfNotNull(memory.originalPath, memory.editedPath).distinct()
        mediaStorage.deletePrivateFiles(paths)
    }

    suspend fun deleteMemories(memories: List<MemoryEntity>) {
        val ids = memories.map { it.id }
        dao.deleteMemoriesByIds(ids)
        val paths = memories.flatMap { listOf(it.originalPath, it.editedPath) }.distinct()
        mediaStorage.deletePrivateFiles(paths)
    }

    suspend fun executeScheduledCleanup(
        scope: AutoCleanupScope,
        keepFavorites: Boolean
    ): Pair<Int, Long> {
        val all = dao.getAllMemoriesOnce()
        val targets = all.filter { mem ->
            if (keepFavorites && mem.isFavorite) return@filter false
            val isVideo = mem.mediaType.equals("video", ignoreCase = true) ||
                mem.originalPath.endsWith(".mp4", ignoreCase = true)
            when (scope) {
                AutoCleanupScope.PHOTOS_AND_VIDEOS -> true
                AutoCleanupScope.PHOTOS_ONLY -> !isVideo
                AutoCleanupScope.VIDEOS_ONLY -> isVideo
            }
        }
        val freedBytes = targets
            .flatMap { listOf(it.originalPath, it.editedPath) }
            .distinct()
            .sumOf { p -> runCatching { File(p).takeIf { it.exists() }?.length() ?: 0L }.getOrDefault(0L) }
        if (targets.isNotEmpty()) {
            deleteMemories(targets)
        }
        val cacheFreed = mediaStorage.clearExportCache()
        return targets.size to (freedBytes + cacheFreed)
    }

    suspend fun createAlbum(name: String, description: String): Long =
        dao.insertAlbum(AlbumEntity(name = name.trim(), description = description.trim()))

    suspend fun updateAlbum(album: AlbumEntity) = dao.updateAlbum(album)

    suspend fun deleteAlbum(album: AlbumEntity) = dao.deleteAlbum(album)

    suspend fun addMemoryToAlbum(memoryId: Long, albumId: Long) =
        dao.addMemoryToAlbum(MemoryAlbumCrossRef(memoryId, albumId))

    suspend fun removeMemoryFromAlbum(memoryId: Long, albumId: Long) =
        dao.removeMemoryFromAlbum(memoryId, albumId)

    suspend fun saveCustomPreset(preset: CustomPresetEntity): Long = dao.insertCustomPreset(preset)

    suspend fun updateCustomPreset(preset: CustomPresetEntity) = dao.updateCustomPreset(preset)

    suspend fun deleteCustomPreset(preset: CustomPresetEntity) = dao.deleteCustomPreset(preset)

    suspend fun logDailyChallenge(dayKey: String, promptTitle: String, memoryId: Long) =
        dao.logChallenge(ChallengeLogEntity(dayKey, promptTitle, memoryId))

    suspend fun exportToGallery(
        path: String,
        displayName: String,
        quality: ExportQuality,
        format: ExportFormat = if (quality == ExportQuality.LOSSLESS) ExportFormat.PNG else ExportFormat.JPEG,
        maxDimension: Int = quality.maxDimension
    ): Uri? = mediaStorage.exportToMediaStore(path, displayName, quality, format, maxDimension)

    fun readExif(path: String): ExifMetadata = mediaStorage.readExifMetadata(path)

    fun createCaptureFile(prefix: String = "orig"): File = mediaStorage.createCaptureOutputFile(prefix)
}
