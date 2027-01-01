package com.example.data

import com.example.core.ChatMessageUi
import com.example.core.ChatMode
import com.example.core.ChatSessionUi
import com.example.core.GroundingSource
import com.example.core.StoryboardScene
import com.example.core.StudioTab
import com.example.core.VideoStoryboard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LumeraRepository(private val dao: LumeraDao) {

    fun observeSessions(query: String = ""): Flow<List<ChatSessionUi>> {
        val source = if (query.isBlank()) dao.observeSessions() else dao.searchSessions(query.trim())
        return source.map { list ->
            list.map { entity ->
                ChatSessionUi(
                    id = entity.id,
                    title = entity.title,
                    studioTab = runCatching { StudioTab.valueOf(entity.studioTab) }.getOrDefault(StudioTab.OMNI_CHAT),
                    updatedAt = entity.updatedAt,
                )
            }
        }
    }

    fun observeMessages(sessionId: Long): Flow<List<ChatMessageUi>> {
        return dao.observeMessages(sessionId).map { list -> list.map { it.toUi() } }
    }

    suspend fun getMessagesSnapshot(sessionId: Long): List<ChatMessageUi> {
        return dao.getMessagesSnapshot(sessionId).map { it.toUi() }
    }

    suspend fun createSession(title: String, studioTab: StudioTab): Long {
        return dao.insertSession(
            ChatSessionEntity(
                title = title.take(64).ifBlank { "New Chat" },
                studioTab = studioTab.name,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun renameSession(sessionId: Long, newTitle: String) {
        val cleaned = newTitle.trim().take(64)
        if (cleaned.isNotEmpty()) {
            dao.renameSession(sessionId, cleaned)
        }
    }

    suspend fun touchSession(sessionId: Long) {
        dao.touchSession(sessionId)
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun insertMessage(
        sessionId: Long,
        role: String,
        content: String,
        thinkingText: String = "",
        mode: ChatMode = ChatMode.FAST,
        attachmentName: String? = null,
        attachmentImagePath: String? = null,
        sources: List<GroundingSource> = emptyList(),
        generatedImagePath: String? = null,
        isError: Boolean = false,
    ): Long {
        val id = dao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = role,
                content = content,
                thinkingText = thinkingText,
                mode = mode.name,
                attachmentName = attachmentName,
                attachmentImagePath = attachmentImagePath,
                sourcesJson = encodeSources(sources),
                generatedImagePath = generatedImagePath,
                isError = isError,
                createdAt = System.currentTimeMillis(),
            )
        )
        dao.touchSession(sessionId)
        return id
    }

    suspend fun updateMessage(
        messageId: Long,
        content: String,
        thinkingText: String = "",
        sources: List<GroundingSource> = emptyList(),
        isError: Boolean = false,
    ) {
        dao.updateMessageContent(
            id = messageId,
            content = content,
            thinkingText = thinkingText,
            sourcesJson = encodeSources(sources),
            isError = isError,
        )
    }

    suspend fun deleteMessagesFrom(sessionId: Long, fromMessageId: Long) {
        dao.deleteMessagesFrom(sessionId, fromMessageId)
    }

    fun observeGeneratedImages(): Flow<List<GeneratedImageEntity>> = dao.observeGeneratedImages()

    suspend fun saveGeneratedImageRecord(
        prompt: String,
        enhancedPrompt: String,
        style: String,
        aspectRatio: String,
        filePath: String,
        modelName: String,
    ): Long {
        return dao.insertGeneratedImage(
            GeneratedImageEntity(
                prompt = prompt,
                enhancedPrompt = enhancedPrompt,
                style = style,
                aspectRatio = aspectRatio,
                filePath = filePath,
                modelName = modelName,
            )
        )
    }

    suspend fun deleteGeneratedImage(entity: GeneratedImageEntity) {
        runCatching { File(entity.filePath).delete() }
        dao.deleteGeneratedImage(entity.id)
    }

    fun observeStoryboards(): Flow<List<VideoStoryboard>> {
        return dao.observeStoryboards().map { list -> list.map { it.toDomain() } }
    }

    suspend fun saveStoryboard(storyboard: VideoStoryboard): Long {
        return dao.insertStoryboard(
            VideoStoryboardEntity(
                title = storyboard.title,
                prompt = storyboard.prompt,
                durationSeconds = storyboard.durationSeconds,
                aspectRatio = storyboard.aspectRatio,
                motionStyle = storyboard.motionStyle,
                visualStyle = storyboard.visualStyle,
                musicMood = storyboard.musicMood,
                voiceoverScript = storyboard.voiceoverScript,
                readyVeoPrompt = storyboard.readyVeoPrompt,
                scenesJson = encodeScenes(storyboard.scenes),
                createdAt = storyboard.createdAt,
            )
        )
    }

    suspend fun deleteStoryboard(id: Long) {
        dao.deleteStoryboard(id)
    }

    suspend fun clearAllHistory() {
        dao.clearAllSessions()
        dao.clearGeneratedImages()
        dao.clearStoryboards()
    }

    private fun ChatMessageEntity.toUi(): ChatMessageUi = ChatMessageUi(
        id = id,
        sessionId = sessionId,
        role = role,
        content = content,
        thinkingText = thinkingText,
        mode = runCatching { ChatMode.valueOf(mode) }.getOrDefault(ChatMode.FAST),
        attachmentName = attachmentName,
        attachmentImagePath = attachmentImagePath,
        sources = decodeSources(sourcesJson),
        generatedImagePath = generatedImagePath,
        isError = isError,
        isStreaming = false,
        createdAt = createdAt,
    )

    private fun VideoStoryboardEntity.toDomain(): VideoStoryboard = VideoStoryboard(
        id = id,
        title = title,
        prompt = prompt,
        durationSeconds = durationSeconds,
        aspectRatio = aspectRatio,
        motionStyle = motionStyle,
        visualStyle = visualStyle,
        musicMood = musicMood,
        voiceoverScript = voiceoverScript,
        readyVeoPrompt = readyVeoPrompt,
        scenes = decodeScenes(scenesJson),
        createdAt = createdAt,
    )

    private fun encodeSources(sources: List<GroundingSource>): String {
        val arr = JSONArray()
        sources.forEach { src ->
            arr.put(JSONObject().put("title", src.title).put("url", src.url))
        }
        return arr.toString()
    }

    private fun decodeSources(json: String): List<GroundingSource> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = obj.optString("url")
                if (url.isBlank()) null
                else GroundingSource(
                    title = obj.optString("title").ifBlank { url },
                    url = url
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeScenes(scenes: List<StoryboardScene>): String {
        val arr = JSONArray()
        scenes.forEach { s ->
            arr.put(
                JSONObject()
                    .put("sceneNumber", s.sceneNumber)
                    .put("durationSec", s.durationSec)
                    .put("visualDescription", s.visualDescription)
                    .put("cameraDirection", s.cameraDirection)
                    .put("voiceoverLine", s.voiceoverLine)
            )
        }
        return arr.toString()
    }

    private fun decodeScenes(json: String): List<StoryboardScene> {
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                StoryboardScene(
                    sceneNumber = obj.optInt("sceneNumber", i + 1),
                    durationSec = obj.optString("durationSec", "0-3s"),
                    visualDescription = obj.optString("visualDescription"),
                    cameraDirection = obj.optString("cameraDirection"),
                    voiceoverLine = obj.optString("voiceoverLine"),
                )
            }
        }.getOrDefault(emptyList())
    }
}
