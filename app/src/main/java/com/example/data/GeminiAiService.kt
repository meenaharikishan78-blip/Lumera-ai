package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AiModelOption
import com.example.core.AppLanguage
import com.example.core.AspectRatioOption
import com.example.core.ChatMessageUi
import com.example.core.ChatMode
import com.example.core.GroundingSource
import com.example.core.ImageModelOption
import com.example.core.ImageStylePreset
import com.example.core.StoryboardScene
import com.example.core.VideoMotionPreset
import com.example.core.VideoStoryboard
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class StreamChatResult(
    val text: String,
    val thinkingText: String,
    val sources: List<GroundingSource>,
)

class GeminiAiService {
    private val tag = "GeminiAiService"
    private val primaryTimeoutMs = 25_000L
    private val fallbackTimeoutMs = 35_000L
    private val imageTimeoutMs = 60_000L

    private val transientHttpStatusRegex = Regex("\\b(?:429|503|504)\\b")
    private val nonTransientHttpStatusRegex = Regex("\\b(?:400|401|403)\\b")
    private val transientPhrases = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded",
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || nonTransientHttpStatusRegex.containsMatchIn(msg)) {
                return false
            }
            return transientHttpStatusRegex.containsMatchIn(msg) ||
                transientPhrases.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeout: Long = primaryTimeoutMs,
        fallbackTimeout: Long = fallbackTimeoutMs,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(primaryTimeout) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(tag, "Primary model timed out after ${primaryTimeout}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(tag, "Primary model transient error; failing over", e)
        }
        return withTimeout(fallbackTimeout) { block(fallback) }
    }

    private fun buildSystemPrompt(
        mode: ChatMode,
        language: AppLanguage,
        isCodeCanvas: Boolean = false,
    ): String {
        val langRule = when (language) {
            AppLanguage.HINDI -> "Always respond primarily in clear, natural Hindi (Devanagari script), keeping code and technical terms in English."
            AppLanguage.ENGLISH -> "Respond in clear, articulate English."
            AppLanguage.AUTO -> "Mirror the user's language naturally (Hindi, Hinglish, English, or any other language they use)."
        }
        val modeRule = when (mode) {
            ChatMode.FAST -> "Be sharp, accurate, well-structured, and helpful. Use clean Markdown formatting, tables when comparing items, and fenced code blocks with language tags."
            ChatMode.DEEP_THINK -> "Perform deep step-by-step analytical reasoning before giving your final answer. Break down complex math, logic, code, and strategy clearly."
            ChatMode.RESEARCH -> "You have live Google Search grounding enabled. Synthesize up-to-date verified facts concisely with clear headings, bullet takeaways, and comparison tables when useful."
        }
        val canvasRule = if (isCodeCanvas) {
            "\nWhen generating a web app, game, dashboard, or interactive UI, ALWAYS output a SINGLE complete, self-contained HTML file inside a ```html code block (with inline <style> and <script>), modern responsive mobile-first design, and zero external build dependencies."
        } else ""
        return "You are Lumera AI, a world-class multimodal super-intelligence assistant. $langRule $modeRule$canvasRule"
    }

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        includeThoughts: Boolean,
        systemText: String,
        enableGoogleSearch: Boolean,
    ): GenerativeModel {
        val config = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
                if (includeThoughts) {
                    this.includeThoughts = true
                }
            }
        }
        val sysContent = content("system") { text(systemText) }
        val tools = if (enableGoogleSearch) listOf(Tool.googleSearch()) else null
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = config,
            systemInstruction = sysContent,
            tools = tools,
        )
    }

    suspend fun streamChat(
        history: List<ChatMessageUi>,
        userPrompt: String,
        imageBitmap: Bitmap?,
        textAttachmentName: String?,
        textAttachmentBody: String?,
        mode: ChatMode,
        language: AppLanguage,
        preferredModel: AiModelOption,
        isCodeCanvas: Boolean = false,
        onProgress: (text: String, thinking: String) -> Unit,
    ): StreamChatResult {
        val systemText = buildSystemPrompt(mode, language, isCodeCanvas)
        val isDeepThink = mode == ChatMode.DEEP_THINK
        val isResearch = mode == ChatMode.RESEARCH

        val primaryModelName = preferredModel.modelId
        val primaryLevel = when {
            isDeepThink -> ThinkingLevel.HIGH
            primaryModelName == AiModelOption.GEMINI_3_5_FLASH_LITE.modelId -> ThinkingLevel.MINIMAL
            else -> ThinkingLevel.LOW
        }
        val fallbackLevel = if (isDeepThink) ThinkingLevel.MEDIUM else ThinkingLevel.MINIMAL

        val primary = createChatModel(
            modelName = primaryModelName,
            level = primaryLevel,
            includeThoughts = isDeepThink,
            systemText = systemText,
            enableGoogleSearch = isResearch,
        )
        val fallback = createChatModel(
            modelName = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId,
            level = fallbackLevel,
            includeThoughts = isDeepThink,
            systemText = systemText,
            enableGoogleSearch = isResearch,
        )

        val chatHistory: List<Content> = history
            .filter { !it.isError && it.content.isNotBlank() && it.generatedImagePath == null }
            .takeLast(16)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.content) }
            }

        val combinedPrompt = buildString {
            if (!textAttachmentName.isNullOrBlank() && !textAttachmentBody.isNullOrBlank()) {
                append("Attached file (").append(textAttachmentName).append("):\n```\n")
                append(textAttachmentBody)
                append("\n```\n\n")
            }
            append(userPrompt)
        }

        val userContent = content("user") {
            if (imageBitmap != null) {
                image(imageBitmap)
            }
            text(combinedPrompt)
        }

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            primaryTimeout = if (isDeepThink) 45_000L else primaryTimeoutMs,
            fallbackTimeout = 45_000L,
        ) { model ->
            val chat = model.startChat(history = chatHistory)
            val textBuffer = StringBuilder()
            val thoughtBuffer = StringBuilder()
            val sourcesMap = LinkedHashMap<String, GroundingSource>()

            chat.sendMessageStream(userContent).collect { chunk ->
                val parts = chunk.candidates.firstOrNull()?.content?.parts.orEmpty()
                var updated = false
                for (part in parts) {
                    if (part is TextPart) {
                        val isThoughtPart = part.isThought
                        if (isThoughtPart) {
                            thoughtBuffer.append(part.text)
                            updated = true
                        } else {
                            textBuffer.append(part.text)
                            updated = true
                        }
                    }
                }
                if (!updated) {
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        textBuffer.append(delta)
                        updated = true
                    }
                }
                val groundingChunks = chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks
                groundingChunks?.forEach { gChunk ->
                    val web = gChunk.web
                    val uri = web?.uri
                    if (!uri.isNullOrBlank()) {
                        sourcesMap[uri] = GroundingSource(
                            title = web.title?.ifBlank { uri } ?: uri,
                            url = uri,
                        )
                    }
                }
                if (updated) {
                    onProgress(textBuffer.toString(), thoughtBuffer.toString())
                }
            }

            StreamChatResult(
                text = textBuffer.toString().trim(),
                thinkingText = thoughtBuffer.toString().trim(),
                sources = sourcesMap.values.toList(),
            )
        }
    }

    suspend fun enhanceImagePrompt(rawPrompt: String, style: ImageStylePreset): String {
        val model = Firebase.ai.generativeModel(
            modelName = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
        val prompt = """
            Transform this image prompt into a vivid, ultra-detailed, high-craft prompt suitable for a pro AI image generator.
            Style target: ${style.label} (${style.promptSuffix}).
            Keep it concise (under 65 words), English only, no quotes, no preamble, just the final prompt.
            User idea: $rawPrompt
        """.trimIndent()
        val response = withTimeout(20_000L) { model.generateContent(prompt) }
        return response.text?.trim()?.takeIf { it.isNotBlank() } ?: "$rawPrompt, ${style.promptSuffix}"
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatio: AspectRatioOption,
        style: ImageStylePreset,
        imageModel: ImageModelOption,
    ): Bitmap {
        val finalPrompt = if (prompt.contains(style.label, ignoreCase = true)) {
            prompt
        } else {
            "$prompt, ${style.promptSuffix}"
        }
        val mappedRatio = when (aspectRatio) {
            AspectRatioOption.SQUARE -> AspectRatio.SQUARE_1x1
            AspectRatioOption.LANDSCAPE -> AspectRatio.LANDSCAPE_16x9
            AspectRatioOption.PORTRAIT -> AspectRatio.PORTRAIT_9x16
        }
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(mappedRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val model = Firebase.ai.generativeModel(
            modelName = imageModel.modelId,
            generationConfig = config,
        )
        val response = withTimeout(imageTimeoutMs) {
            model.generateContent(finalPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: throw IllegalStateException("The image model returned no image bytes. Try simplifying your prompt or check billing/quota.")
    }

    suspend fun generateVideoStoryboard(
        userPrompt: String,
        referenceImage: Bitmap?,
        durationSeconds: Int,
        aspectRatio: AspectRatioOption,
        motion: VideoMotionPreset,
        visualStyle: ImageStylePreset,
        language: AppLanguage,
    ): VideoStoryboard {
        val storyboardSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Catchy short video title"),
                "musicMood" to Schema.string(description = "Suggested background music and sound effects mood"),
                "voiceoverScript" to Schema.string(description = "Complete crisp narration script matching duration"),
                "readyVeoPrompt" to Schema.string(description = "One master English video generation prompt ready for Veo or any video AI"),
                "scenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "sceneNumber" to Schema.integer(),
                            "durationSec" to Schema.string(description = "e.g., 0-3s"),
                            "visualDescription" to Schema.string(description = "Vivid description of visuals, lighting, subject"),
                            "cameraDirection" to Schema.string(description = "Exact camera movement and framing"),
                            "voiceoverLine" to Schema.string(description = "Spoken line for this shot"),
                        )
                    )
                ),
            )
        )

        fun configFor(level: ThinkingLevel) = generationConfig {
            responseMimeType = "application/json"
            responseSchema = storyboardSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }

        val primary = Firebase.ai.generativeModel(
            modelName = AiModelOption.GEMINI_4_HYDROGEN.modelId,
            generationConfig = configFor(ThinkingLevel.LOW),
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId,
            generationConfig = configFor(ThinkingLevel.MINIMAL),
        )

        val langHint = when (language) {
            AppLanguage.HINDI -> "Write title, voiceoverScript, and scene voiceoverLine in natural Hindi (Devanagari). Keep readyVeoPrompt in English."
            AppLanguage.ENGLISH -> "Write everything in vivid cinematic English."
            AppLanguage.AUTO -> "Match the user's language for voiceoverScript and title. Keep readyVeoPrompt in English."
        }

        val instruction = """
            Create a production-ready short video storyboard.
            User idea: $userPrompt
            Total duration: $durationSeconds seconds (split into 3 or 4 tightly paced scenes).
            Aspect ratio: ${aspectRatio.label} (${aspectRatio.hint}).
            Camera motion: ${motion.label}.
            Visual style: ${visualStyle.label} (${visualStyle.promptSuffix}).
            $langHint
        """.trimIndent()

        val reqContent = content("user") {
            if (referenceImage != null) {
                image(referenceImage)
            }
            text(instruction)
        }

        val rawJson = runWithFallback(primary, fallback) { model ->
            val sb = StringBuilder()
            model.generateContentStream(reqContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Storyboard generator returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val scenesArr = json.getJSONArray("scenes")
        val scenes = (0 until scenesArr.length()).map { i ->
            val s = scenesArr.getJSONObject(i)
            StoryboardScene(
                sceneNumber = s.optInt("sceneNumber", i + 1),
                durationSec = s.optString("durationSec", "${i * 3}-${(i + 1) * 3}s"),
                visualDescription = s.optString("visualDescription"),
                cameraDirection = s.optString("cameraDirection", motion.label),
                voiceoverLine = s.optString("voiceoverLine"),
            )
        }

        return VideoStoryboard(
            title = json.optString("title", "Lumera Video Concept"),
            prompt = userPrompt,
            durationSeconds = durationSeconds,
            aspectRatio = "${aspectRatio.label} ${aspectRatio.hint}",
            motionStyle = motion.label,
            visualStyle = visualStyle.label,
            musicMood = json.optString("musicMood", "Ambient cinematic pulse"),
            voiceoverScript = json.optString("voiceoverScript"),
            readyVeoPrompt = json.optString("readyVeoPrompt"),
            scenes = scenes,
        )
    }

    suspend fun generateCodeCanvas(
        prompt: String,
        currentHtml: String?,
        language: AppLanguage,
        preferredModel: AiModelOption,
    ): String {
        val sys = """
            You are an elite frontend engineer. Build a polished, interactive, mobile-responsive single-file web app/UI/game.
            Output ONLY raw HTML starting with <!DOCTYPE html> and ending with </html>.
            Include all CSS inside <style> and JS inside <script>.
            No markdown fences, no explanation before or after.
            Ensure gorgeous dark obsidian or crisp modern styling, smooth touch interactions, and zero external dependencies.
            User preferred comment/UI language: ${language.label}.
        """.trimIndent()

        val primary = createChatModel(
            modelName = preferredModel.modelId,
            level = if (preferredModel == AiModelOption.GEMINI_3_5_FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW,
            includeThoughts = false,
            systemText = sys,
            enableGoogleSearch = false,
        )
        val fallback = createChatModel(
            modelName = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId,
            level = ThinkingLevel.MINIMAL,
            includeThoughts = false,
            systemText = sys,
            enableGoogleSearch = false,
        )

        val fullPrompt = if (!currentHtml.isNullOrBlank()) {
            "Modify the existing HTML app according to this request:\n$prompt\n\nExisting HTML:\n$currentHtml"
        } else {
            prompt
        }

        val raw = runWithFallback(primary, fallback, primaryTimeout = 40_000L, fallbackTimeout = 45_000L) { model ->
            val sb = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        return extractCleanHtml(raw)
    }

    suspend fun testConnection(modelOption: AiModelOption): Long {
        val start = System.currentTimeMillis()
        val level = if (modelOption == AiModelOption.GEMINI_3_5_FLASH_LITE) ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val model = Firebase.ai.generativeModel(
            modelName = modelOption.modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )
        val response = withTimeout(20_000L) {
            model.generateContent("Reply with exactly: OK")
        }
        if (response.text.isNullOrBlank()) {
            throw IllegalStateException("Received empty reply from ${modelOption.modelId}")
        }
        return System.currentTimeMillis() - start
    }

    private fun extractCleanHtml(raw: String): String {
        val trimmed = raw.trim()
        val fenced = Regex("```(?:html)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE).find(trimmed)
        if (fenced != null) {
            return fenced.groupValues[1].trim()
        }
        return trimmed
    }

    fun extractFirstHtmlBlock(markdown: String): String? {
        val regex = Regex("```(?:html|htm)\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)
        return regex.find(markdown)?.groupValues?.get(1)?.trim()
    }
}
