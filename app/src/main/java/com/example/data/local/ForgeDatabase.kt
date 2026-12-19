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

@Entity(tableName = "creator_documents")
data class CreatorDocumentEntity(
    @PrimaryKey val id: String,
    val title: String,
    val mode: String,
    val language: String,
    val platform: String,
    val prompt: String,
    val content: String,
    val modelUsed: String,
    val createdAtMs: Long,
)

@Entity(tableName = "audio_assets")
data class AudioAssetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val mimeType: String,
    val origin: String,
    val providerName: String,
    val voiceName: String?,
    val languageCode: String?,
    val collectionTag: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sampleRateHz: Int,
    val sourceText: String?,
    val createdAtMs: Long,
)

@Entity(tableName = "subtitle_projects")
data class SubtitleProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceFileName: String,
    val languageCode: String,
    val durationMs: Long,
    val cuesJson: String,
    val modelUsed: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Dao
interface CreatorDocumentDao {
    @Query("SELECT * FROM creator_documents ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<CreatorDocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CreatorDocumentEntity)

    @Query("DELETE FROM creator_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AudioAssetDao {
    @Query("SELECT * FROM audio_assets ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<AudioAssetEntity>>

    @Query("SELECT * FROM audio_assets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AudioAssetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AudioAssetEntity)

    @Query("UPDATE audio_assets SET title = :title, collectionTag = :collectionTag WHERE id = :id")
    suspend fun updateMetadata(id: String, title: String, collectionTag: String)

    @Query("DELETE FROM audio_assets WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SubtitleProjectDao {
    @Query("SELECT * FROM subtitle_projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<SubtitleProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubtitleProjectEntity)

    @Query("DELETE FROM subtitle_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [
        CreatorDocumentEntity::class,
        AudioAssetEntity::class,
        SubtitleProjectEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ForgeDatabase : RoomDatabase() {
    abstract fun creatorDocumentDao(): CreatorDocumentDao
    abstract fun audioAssetDao(): AudioAssetDao
    abstract fun subtitleProjectDao(): SubtitleProjectDao

    companion object {
        @Volatile
        private var instance: ForgeDatabase? = null

        fun getInstance(context: Context): ForgeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ForgeDatabase::class.java,
                    "forge_creative.db",
                ).build().also { instance = it }
            }
    }
}
