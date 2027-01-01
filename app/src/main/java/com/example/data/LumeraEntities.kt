package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val studioTab: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val role: String,
    val content: String,
    val thinkingText: String = "",
    val mode: String = "FAST",
    val attachmentName: String? = null,
    val attachmentImagePath: String? = null,
    val sourcesJson: String = "[]",
    val generatedImagePath: String? = null,
    val isError: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "generated_images")
data class GeneratedImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val prompt: String,
    val enhancedPrompt: String,
    val style: String,
    val aspectRatio: String,
    val filePath: String,
    val modelName: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "video_storyboards")
data class VideoStoryboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val prompt: String,
    val durationSeconds: Int,
    val aspectRatio: String,
    val motionStyle: String,
    val visualStyle: String,
    val musicMood: String,
    val voiceoverScript: String,
    val readyVeoPrompt: String,
    val scenesJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)
