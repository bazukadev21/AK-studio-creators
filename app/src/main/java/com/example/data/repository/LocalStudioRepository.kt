package com.example.data.repository

import com.example.data.local.AudioAssetEntity
import com.example.data.local.CreatorDocumentEntity
import com.example.data.local.ForgeDatabase
import com.example.data.local.LocalFileStorage
import com.example.data.local.SettingsDataStore
import com.example.data.local.SubtitleProjectEntity
import com.example.domain.model.AudioAsset
import com.example.domain.model.AudioOrigin
import com.example.domain.model.CreatorDocument
import com.example.domain.model.CreatorMode
import com.example.domain.model.EngineSettings
import com.example.domain.model.OutputLanguage
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleProject
import com.example.domain.model.TargetPlatform
import com.example.domain.repository.ProjectSyncDataSource
import com.example.domain.repository.StudioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class LocalStudioRepository(
    database: ForgeDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val fileStorage: LocalFileStorage,
    private val syncDataSource: ProjectSyncDataSource? = null,
) : StudioRepository {

    private val creatorDao = database.creatorDocumentDao()
    private val audioDao = database.audioAssetDao()
    private val subtitleDao = database.subtitleProjectDao()

    override val creatorDocuments: Flow<List<CreatorDocument>> =
        creatorDao.observeAll().map { list -> list.map { it.toDomain() } }

    override val audioAssets: Flow<List<AudioAsset>> =
        audioDao.observeAll().map { list -> list.map { it.toDomain() } }

    override val subtitleProjects: Flow<List<SubtitleProject>> =
        subtitleDao.observeAll().map { list -> list.map { it.toDomain() } }

    override val engineSettings: Flow<EngineSettings> = settingsDataStore.settingsFlow

    override suspend fun saveCreatorDocument(document: CreatorDocument) {
        creatorDao.upsert(document.toEntity())
        if (syncDataSource?.isAvailable == true) {
            syncDataSource.pushCreatorDocument(document)
        }
    }

    override suspend fun deleteCreatorDocument(id: String) {
        creatorDao.deleteById(id)
    }

    override suspend fun saveAudioAsset(asset: AudioAsset) {
        audioDao.upsert(asset.toEntity())
        if (syncDataSource?.isAvailable == true) {
            syncDataSource.pushAudioMetadata(asset)
        }
    }

    override suspend fun updateAudioAssetMeta(id: String, title: String, collectionTag: String) {
        audioDao.updateMetadata(id, title.trim(), collectionTag.trim())
    }

    override suspend fun deleteAudioAsset(id: String) {
        val existing = audioDao.getById(id)
        audioDao.deleteById(id)
        if (existing != null) {
            fileStorage.deleteFileQuietly(existing.filePath)
        }
    }

    override suspend fun saveSubtitleProject(project: SubtitleProject) {
        subtitleDao.upsert(project.toEntity())
        if (syncDataSource?.isAvailable == true) {
            syncDataSource.pushSubtitleProject(project)
        }
    }

    override suspend fun deleteSubtitleProject(id: String) {
        subtitleDao.deleteById(id)
    }

    override suspend fun updateEngineSettings(settings: EngineSettings) {
        settingsDataStore.save(settings)
    }

    private fun CreatorDocumentEntity.toDomain() = CreatorDocument(
        id = id,
        title = title,
        mode = CreatorMode.entries.firstOrNull { it.name == mode } ?: CreatorMode.SCRIPT,
        language = OutputLanguage.entries.firstOrNull { it.name == language } ?: OutputLanguage.AUTO,
        platform = TargetPlatform.entries.firstOrNull { it.name == platform } ?: TargetPlatform.YOUTUBE,
        prompt = prompt,
        content = content,
        modelUsed = modelUsed,
        createdAtMs = createdAtMs,
    )

    private fun CreatorDocument.toEntity() = CreatorDocumentEntity(
        id = id,
        title = title,
        mode = mode.name,
        language = language.name,
        platform = platform.name,
        prompt = prompt,
        content = content,
        modelUsed = modelUsed,
        createdAtMs = createdAtMs,
    )

    private fun AudioAssetEntity.toDomain() = AudioAsset(
        id = id,
        title = title,
        filePath = filePath,
        mimeType = mimeType,
        origin = AudioOrigin.entries.firstOrNull { it.name == origin } ?: AudioOrigin.TTS,
        providerName = providerName,
        voiceName = voiceName,
        languageCode = languageCode,
        collectionTag = collectionTag,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        sampleRateHz = sampleRateHz,
        sourceText = sourceText,
        createdAtMs = createdAtMs,
    )

    private fun AudioAsset.toEntity() = AudioAssetEntity(
        id = id,
        title = title,
        filePath = filePath,
        mimeType = mimeType,
        origin = origin.name,
        providerName = providerName,
        voiceName = voiceName,
        languageCode = languageCode,
        collectionTag = collectionTag,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        sampleRateHz = sampleRateHz,
        sourceText = sourceText,
        createdAtMs = createdAtMs,
    )

    private fun SubtitleProjectEntity.toDomain() = SubtitleProject(
        id = id,
        title = title,
        sourceFileName = sourceFileName,
        languageCode = languageCode,
        durationMs = durationMs,
        cues = decodeCues(cuesJson),
        modelUsed = modelUsed,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    private fun SubtitleProject.toEntity() = SubtitleProjectEntity(
        id = id,
        title = title,
        sourceFileName = sourceFileName,
        languageCode = languageCode,
        durationMs = durationMs,
        cuesJson = encodeCues(cues),
        modelUsed = modelUsed,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
    )

    private fun encodeCues(cues: List<SubtitleCue>): String {
        val array = JSONArray()
        cues.forEach { cue ->
            array.put(
                JSONObject().apply {
                    put("id", cue.id)
                    put("index", cue.index)
                    put("startMs", cue.startMs)
                    put("endMs", cue.endMs)
                    put("text", cue.text)
                    if (!cue.speaker.isNullOrBlank()) put("speaker", cue.speaker)
                },
            )
        }
        return array.toString()
    }

    private fun decodeCues(json: String): List<SubtitleCue> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        SubtitleCue(
                            id = obj.optString("id", "cue_$i"),
                            index = obj.optInt("index", i + 1),
                            startMs = obj.optLong("startMs", 0L),
                            endMs = obj.optLong("endMs", 2000L),
                            text = obj.optString("text", ""),
                            speaker = if (obj.isNull("speaker")) null else obj.optString("speaker"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
