package com.example.core

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class StudioTab(val titleEn: String, val titleHi: String) {
    OMNI_CHAT("Omni Chat", "ओमनी चैट"),
    IMAGE_STUDIO("Image Studio", "इमेज स्टूडियो"),
    VIDEO_STUDIO("Video Studio", "वीडियो स्टूडियो"),
    CODE_CANVAS("Code Canvas", "कोड कैनवास"),
    DEEP_RESEARCH("Deep Research", "डीप रिसर्च"),
}

enum class ChatMode(val labelEn: String, val labelHi: String) {
    FAST("Fast", "फ़ास्ट"),
    DEEP_THINK("Deep Think", "डीप थिंक"),
    RESEARCH("Research", "रिसर्च"),
}

enum class AppLanguage(val label: String, val speechCode: String) {
    AUTO("Auto (HI / EN)", "hi-IN"),
    HINDI("हिंदी", "hi-IN"),
    ENGLISH("English", "en-US"),
}

enum class AiModelOption(val modelId: String, val label: String, val subtitle: String) {
    GEMINI_4_HYDROGEN("gemini-4-hydrogen", "Gemini Hydrogen", "Best balance • Multimodal"),
    GEMINI_3_5_FLASH_LITE("gemini-3.5-flash-lite", "Gemini Flash-Lite", "Ultra fast • Instant replies"),
    GEMINI_3_8_FLASH("gemini-3.8-flash", "Gemini 3.8 Flash", "Smart general reasoning"),
}

enum class ImageModelOption(val modelId: String, val label: String) {
    NANO_BANANA_2_1("gemini-nano-banana-2.1", "Fast (Nano Banana 2.1)"),
    PRO_IMAGE("gemini-3-pro-image", "Pro (Studio 3)"),
}

enum class AspectRatioOption(val label: String, val hint: String, val ratioFloat: Float) {
    SQUARE("1:1", "Square", 1f),
    LANDSCAPE("16:9", "YouTube", 16f / 9f),
    PORTRAIT("9:16", "Reels", 9f / 16f),
}

enum class ImageStylePreset(val label: String, val promptSuffix: String) {
    PHOTOREALISTIC("Photorealistic", "ultra-photorealistic, 8K DSLR photography, natural lighting, sharp focus"),
    CINEMATIC("Cinematic", "cinematic film still, anamorphic lens, dramatic volumetric lighting, rich color grading"),
    ART_3D("3D Art", "stylized 3D Octane render, soft subsurface scattering, museum lighting, ultra clean"),
    ANIME("Anime", "high-detail Japanese anime feature film illustration, vibrant shading, expressive composition"),
    LOGO("Logo Design", "minimalist futuristic vector logo mark, crisp symmetry, clean background, luxury brand identity"),
}

enum class VideoMotionPreset(val label: String) {
    CINEMATIC_PAN("Cinematic Pan"),
    ORBIT("360° Orbit"),
    ZOOM_IN("Slow Zoom In"),
    DRONE_SWEEP("Drone Sweep"),
    HANDHELD("Dynamic Handheld"),
    STATIC("Locked Tripod"),
}

@Immutable
data class PendingAttachment(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val isImage: Boolean,
    val textContent: String? = null,
)

@Immutable
data class GroundingSource(
    val title: String,
    val url: String,
)

@Immutable
data class StoryboardScene(
    val sceneNumber: Int,
    val durationSec: String,
    val visualDescription: String,
    val cameraDirection: String,
    val voiceoverLine: String,
)

@Immutable
data class VideoStoryboard(
    val id: Long = 0L,
    val title: String,
    val prompt: String,
    val durationSeconds: Int,
    val aspectRatio: String,
    val motionStyle: String,
    val visualStyle: String,
    val musicMood: String,
    val voiceoverScript: String,
    val readyVeoPrompt: String,
    val scenes: List<StoryboardScene>,
    val createdAt: Long = System.currentTimeMillis(),
)

@Immutable
data class AppSettings(
    val isDarkMode: Boolean = true,
    val language: AppLanguage = AppLanguage.AUTO,
    val preferredModel: AiModelOption = AiModelOption.GEMINI_4_HYDROGEN,
    val autoReadAloud: Boolean = false,
)

@Immutable
data class ChatMessageUi(
    val id: Long,
    val sessionId: Long,
    val role: String, // "user" | "assistant"
    val content: String,
    val thinkingText: String = "",
    val mode: ChatMode = ChatMode.FAST,
    val attachmentName: String? = null,
    val attachmentImagePath: String? = null,
    val sources: List<GroundingSource> = emptyList(),
    val generatedImagePath: String? = null,
    val isError: Boolean = false,
    val isStreaming: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Immutable
data class ChatSessionUi(
    val id: Long,
    val title: String,
    val studioTab: StudioTab,
    val updatedAt: Long,
)

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data object Testing : ConnectionTestState
    data class Success(val modelName: String, val latencyMs: Long) : ConnectionTestState
    data class Error(val message: String) : ConnectionTestState
}
