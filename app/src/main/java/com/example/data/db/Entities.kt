package com.example.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalPath: String,
    val editedPath: String,
    val filterId: String = "original",
    val filterIntensity: Float = 0.85f,
    val frameStyleId: String = "classic_polaroid",
    val caption: String = "",
    val note: String = "",
    val dateLabel: String = "",
    val locationLabel: String = "",
    val aspectRatio: String = "3:4",
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val adjustmentsJson: String = "{}",
    val exifSummary: String = "",
    val isChallengeEntry: Boolean = false,
    val mediaType: String = "photo" // "photo", "collage", "contact_sheet", "scrapbook"
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val coverPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memory_album_cross_ref",
    primaryKeys = ["memoryId", "albumId"],
    foreignKeys = [
        ForeignKey(
            entity = MemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("albumId")]
)
data class MemoryAlbumCrossRef(
    val memoryId: Long,
    val albumId: Long
)

data class AlbumWithMemories(
    @Embedded val album: AlbumEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = MemoryAlbumCrossRef::class,
            parentColumn = "albumId",
            entityColumn = "memoryId"
        )
    )
    val memories: List<MemoryEntity>
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val filterId: String,
    val filterIntensity: Float,
    val frameStyleId: String,
    val adjustmentsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "challenge_logs")
data class ChallengeLogEntity(
    @PrimaryKey val dayKey: String, // YYYY-MM-DD
    val promptTitle: String,
    val memoryId: Long,
    val completedAt: Long = System.currentTimeMillis()
)
