package com.example.domain.repository

import com.example.domain.model.AudioAsset
import com.example.domain.model.CreatorDocument
import com.example.domain.model.EngineSettings
import com.example.domain.model.SubtitleProject
import kotlinx.coroutines.flow.Flow

/**
 * Local-first repository contract. Implementations can later attach a
 * [ProjectSyncDataSource] (e.g., Firebase Firestore + Google Sign-In)
 * without changing ViewModels or Compose screens.
 */
interface StudioRepository {
    val creatorDocuments: Flow<List<CreatorDocument>>
    val audioAssets: Flow<List<AudioAsset>>
    val subtitleProjects: Flow<List<SubtitleProject>>
    val engineSettings: Flow<EngineSettings>

    suspend fun saveCreatorDocument(document: CreatorDocument)
    suspend fun deleteCreatorDocument(id: String)

    suspend fun saveAudioAsset(asset: AudioAsset)
    suspend fun updateAudioAssetMeta(id: String, title: String, collectionTag: String)
    suspend fun deleteAudioAsset(id: String)

    suspend fun saveSubtitleProject(project: SubtitleProject)
    suspend fun deleteSubtitleProject(id: String)

    suspend fun updateEngineSettings(settings: EngineSettings)
}

/**
 * Future cloud-sync extension point (e.g., Firestore backend adapter).
 * Currently unbound while FORGE CREATIVE operates in local-first mode.
 */
interface ProjectSyncDataSource {
    val isAvailable: Boolean
    suspend fun pushCreatorDocument(document: CreatorDocument): Result<Unit>
    suspend fun pushAudioMetadata(asset: AudioAsset): Result<Unit>
    suspend fun pushSubtitleProject(project: SubtitleProject): Result<Unit>
}
