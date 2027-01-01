package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiModelOption
import com.example.core.AppLanguage
import com.example.core.AppSettings
import com.example.core.AspectRatioOption
import com.example.core.ChatMessageUi
import com.example.core.ChatMode
import com.example.core.ChatSessionUi
import com.example.core.ConnectionTestState
import com.example.core.ImageModelOption
import com.example.core.ImageStylePreset
import com.example.core.MediaUtils
import com.example.core.PendingAttachment
import com.example.core.SettingsStore
import com.example.core.StudioTab
import com.example.core.VideoMotionPreset
import com.example.core.VideoStoryboard
import com.example.core.VoiceAssistantManager
import com.example.data.GeminiAiService
import com.example.data.GeneratedImageEntity
import com.example.data.LumeraDatabase
import com.example.data.LumeraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface ImageStudioState {
    data object Idle : ImageStudioState
    data object Enhancing : ImageStudioState
    data object Generating : ImageStudioState
    data class Success(val imagePath: String, val promptUsed: String, val aspectRatio: Float) : ImageStudioState
    data class Error(val message: String) : ImageStudioState
}

sealed interface VideoStudioState {
    data object Idle : VideoStudioState
    data object Generating : VideoStudioState
    data class Success(val storyboard: VideoStoryboard) : VideoStudioState
    data class Error(val message: String) : VideoStudioState
}

sealed interface CodeCanvasState {
    data object Idle : CodeCanvasState
    data object Generating : CodeCanvasState
    data class Ready(val html: String, val title: String) : CodeCanvasState
    data class Error(val message: String) : CodeCanvasState
}

@OptIn(ExperimentalCoroutinesApi::class)
class LumeraViewModel(application: Application) : AndroidViewModel(application) {
    private val tag = "LumeraViewModel"

    private val db = LumeraDatabase.getInstance(application)
    private val repository = LumeraRepository(db.lumeraDao())
    private val aiService = GeminiAiService()
    private val settingsStore = SettingsStore(application)
    val voiceManager = VoiceAssistantManager(application)

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _activeTab = MutableStateFlow(StudioTab.OMNI_CHAT)
    val activeTab: StateFlow<StudioTab> = _activeTab.asStateFlow()

    private val _chatMode = MutableStateFlow(ChatMode.FAST)
    val chatMode: StateFlow<ChatMode> = _chatMode.asStateFlow()

    private val _currentSessionId = MutableStateFlow<Long?>(null)
    val currentSessionId: StateFlow<Long?> = _currentSessionId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val sessions: StateFlow<List<ChatSessionUi>> = _searchQuery
        .flatMapLatest { q -> repository.observeSessions(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<ChatMessageUi>> = _currentSessionId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val generatedImages: StateFlow<List<GeneratedImageEntity>> = repository.observeGeneratedImages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedStoryboards: StateFlow<List<VideoStoryboard>> = repository.observeStoryboards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _streamingMessageId = MutableStateFlow<Long?>(null)
    val streamingMessageId: StateFlow<Long?> = _streamingMessageId.asStateFlow()

    private val _streamingText = MutableStateFlow("")
    val streamingText: StateFlow<String> = _streamingText.asStateFlow()

    private val _streamingThought = MutableStateFlow("")
    val streamingThought: StateFlow<String> = _streamingThought.asStateFlow()

    private val _imageStudioState = MutableStateFlow<ImageStudioState>(ImageStudioState.Idle)
    val imageStudioState: StateFlow<ImageStudioState> = _imageStudioState.asStateFlow()

    private val _videoStudioState = MutableStateFlow<VideoStudioState>(VideoStudioState.Idle)
    val videoStudioState: StateFlow<VideoStudioState> = _videoStudioState.asStateFlow()

    private val _codeCanvasState = MutableStateFlow<CodeCanvasState>(CodeCanvasState.Idle)
    val codeCanvasState: StateFlow<CodeCanvasState> = _codeCanvasState.asStateFlow()

    private val _connectionTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val connectionTestState: StateFlow<ConnectionTestState> = _connectionTestState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var activeChatJob: Job? = null
    private var activeImageJob: Job? = null
    private var activeVideoJob: Job? = null
    private var activeCodeJob: Job? = null

    fun selectTab(tab: StudioTab) {
        _activeTab.value = tab
        if (tab == StudioTab.DEEP_RESEARCH) {
            _chatMode.value = ChatMode.RESEARCH
        } else if (tab == StudioTab.OMNI_CHAT && _chatMode.value == ChatMode.RESEARCH) {
            _chatMode.value = ChatMode.FAST
        }
    }

    fun selectChatMode(mode: ChatMode) {
        _chatMode.value = mode
    }

    fun updateInputText(text: String) {
        _inputText.value = text
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun startNewChat(tab: StudioTab = StudioTab.OMNI_CHAT) {
        stopGeneration()
        _currentSessionId.value = null
        _inputText.value = ""
        _pendingAttachment.value = null
        _activeTab.value = tab
        if (tab == StudioTab.DEEP_RESEARCH) {
            _chatMode.value = ChatMode.RESEARCH
        } else {
            _chatMode.value = ChatMode.FAST
        }
    }

    fun openSession(session: ChatSessionUi) {
        stopGeneration()
        _currentSessionId.value = session.id
        _activeTab.value = if (session.studioTab == StudioTab.DEEP_RESEARCH) {
            _chatMode.value = ChatMode.RESEARCH
            StudioTab.DEEP_RESEARCH
        } else {
            StudioTab.OMNI_CHAT
        }
    }

    fun renameSession(sessionId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameSession(sessionId, newTitle)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            if (_currentSessionId.value == sessionId) {
                _currentSessionId.value = null
            }
            repository.deleteSession(sessionId)
        }
    }

    fun attachImageUri(uri: Uri) {
        val ctx = getApplication<Application>()
        val name = MediaUtils.getDisplayName(ctx, uri)
        _pendingAttachment.value = PendingAttachment(
            id = UUID.randomUUID().toString(),
            uri = uri,
            displayName = name,
            mimeType = ctx.contentResolver.getType(uri) ?: "image/*",
            isImage = true,
        )
    }

    fun attachDocumentUri(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val name = MediaUtils.getDisplayName(ctx, uri)
            val mime = ctx.contentResolver.getType(uri) ?: "text/plain"
            val text = MediaUtils.readTextFile(ctx, uri)
            if (text == null) {
                _snackbarMessage.value = "Could not read file. Please pick a text, code, or markdown file."
                return@launch
            }
            _pendingAttachment.value = PendingAttachment(
                id = UUID.randomUUID().toString(),
                uri = uri,
                displayName = name,
                mimeType = mime,
                isImage = false,
                textContent = text,
            )
        }
    }

    fun clearAttachment() {
        _pendingAttachment.value = null
    }

    fun sendChatMessage(overridePrompt: String? = null, overrideMode: ChatMode? = null) {
        val prompt = (overridePrompt ?: _inputText.value).trim()
        val attachment = if (overridePrompt == null) _pendingAttachment.value else null
        if (prompt.isEmpty() && attachment == null) return
        if (_isGenerating.value) return

        val effectivePrompt = prompt.ifBlank {
            if (attachment?.isImage == true) "Analyze this image in detail." else "Analyze this file and summarize key insights."
        }
        val mode = overrideMode ?: _chatMode.value
        val currentSettings = settings.value
        val currentTab = _activeTab.value

        if (overridePrompt == null) {
            _inputText.value = ""
            _pendingAttachment.value = null
        }
        if (overrideMode != null) {
            _chatMode.value = overrideMode
        }

        // Navigate into chat view if triggered from welcome/studio card
        if (currentTab != StudioTab.OMNI_CHAT && currentTab != StudioTab.DEEP_RESEARCH) {
            _activeTab.value = if (mode == ChatMode.RESEARCH) StudioTab.DEEP_RESEARCH else StudioTab.OMNI_CHAT
        }

        activeChatJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingText.value = ""
            _streamingThought.value = ""

            var assistantMsgId = 0L
            try {
                val ctx = getApplication<Application>()
                val sessionId = _currentSessionId.value ?: repository.createSession(
                    title = effectivePrompt.take(42),
                    studioTab = _activeTab.value,
                ).also { _currentSessionId.value = it }

                val priorHistory = repository.getMessagesSnapshot(sessionId)

                val imageBitmap = if (attachment?.isImage == true) {
                    MediaUtils.loadScaledBitmap(ctx, attachment.uri)
                } else null

                val savedAttachmentImagePath = if (imageBitmap != null) {
                    MediaUtils.saveBitmapToAppStorage(ctx, imageBitmap, "attach")
                } else null

                repository.insertMessage(
                    sessionId = sessionId,
                    role = "user",
                    content = effectivePrompt,
                    mode = mode,
                    attachmentName = attachment?.displayName,
                    attachmentImagePath = savedAttachmentImagePath,
                )

                assistantMsgId = repository.insertMessage(
                    sessionId = sessionId,
                    role = "assistant",
                    content = "",
                    thinkingText = "",
                    mode = mode,
                )
                _streamingMessageId.value = assistantMsgId

                val result = aiService.streamChat(
                    history = priorHistory,
                    userPrompt = effectivePrompt,
                    imageBitmap = imageBitmap,
                    textAttachmentName = if (attachment?.isImage == false) attachment.displayName else null,
                    textAttachmentBody = attachment?.textContent,
                    mode = mode,
                    language = currentSettings.language,
                    preferredModel = currentSettings.preferredModel,
                    isCodeCanvas = false,
                    onProgress = { text, thought ->
                        _streamingText.value = text
                        _streamingThought.value = thought
                    }
                )

                val finalText = result.text.ifBlank {
                    "No response text was returned. Please try again."
                }
                val isEmptyErr = result.text.isBlank()

                repository.updateMessage(
                    messageId = assistantMsgId,
                    content = finalText,
                    thinkingText = result.thinkingText,
                    sources = result.sources,
                    isError = isEmptyErr,
                )

                if (currentSettings.autoReadAloud && !isEmptyErr) {
                    voiceManager.speak(assistantMsgId, finalText, currentSettings.language)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(tag, "Chat timed out", e)
                if (assistantMsgId != 0L) {
                    repository.updateMessage(
                        messageId = assistantMsgId,
                        content = "Response timed out (अनुरोध समय समाप्त हो गया)। कृपया नेटवर्क जांचें और पुनः प्रयास करें।",
                        thinkingText = _streamingThought.value,
                        isError = true,
                    )
                }
            } catch (e: CancellationException) {
                if (assistantMsgId != 0L && _streamingText.value.isNotBlank()) {
                    repository.updateMessage(
                        messageId = assistantMsgId,
                        content = _streamingText.value + "\n\n*(Stopped)*",
                        thinkingText = _streamingThought.value,
                        isError = false,
                    )
                }
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Chat generation failed", e)
                val friendly = formatFriendlyError(e)
                if (assistantMsgId != 0L) {
                    repository.updateMessage(
                        messageId = assistantMsgId,
                        content = friendly,
                        thinkingText = _streamingThought.value,
                        isError = true,
                    )
                } else {
                    _snackbarMessage.value = friendly
                }
            } finally {
                _isGenerating.value = false
                _streamingMessageId.value = null
                _streamingText.value = ""
                _streamingThought.value = ""
            }
        }
    }

    fun stopGeneration() {
        activeChatJob?.cancel()
        activeChatJob = null
        _isGenerating.value = false
        _streamingMessageId.value = null
    }

    fun regenerateFromMessage(assistantMessage: ChatMessageUi) {
        if (_isGenerating.value) return
        viewModelScope.launch {
            val history = repository.getMessagesSnapshot(assistantMessage.sessionId)
            val idx = history.indexOfFirst { it.id == assistantMessage.id }
            val userMsg = if (idx > 0) history[idx - 1] else null
            if (userMsg != null && userMsg.role == "user") {
                repository.deleteMessagesFrom(assistantMessage.sessionId, userMsg.id)
                sendChatMessage(overridePrompt = userMsg.content, overrideMode = userMsg.mode)
            }
        }
    }

    fun editPromptIntoInput(text: String) {
        _inputText.value = text
    }

    fun openCodeInLiveCanvas(rawHtml: String, title: String = "Live Preview") {
        _codeCanvasState.value = CodeCanvasState.Ready(html = rawHtml, title = title)
        _activeTab.value = StudioTab.CODE_CANVAS
    }

    fun enhanceImagePrompt(rawPrompt: String, style: ImageStylePreset, onResult: (String) -> Unit) {
        if (rawPrompt.isBlank()) return
        activeImageJob?.cancel()
        activeImageJob = viewModelScope.launch {
            _imageStudioState.value = ImageStudioState.Enhancing
            try {
                val enhanced = aiService.enhanceImagePrompt(rawPrompt.trim(), style)
                onResult(enhanced)
                _imageStudioState.value = ImageStudioState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Prompt enhance failed", e)
                _imageStudioState.value = ImageStudioState.Error(formatFriendlyError(e))
            }
        }
    }

    fun generateImage(
        prompt: String,
        aspectRatio: AspectRatioOption,
        style: ImageStylePreset,
        imageModel: ImageModelOption,
    ) {
        if (prompt.isBlank()) return
        activeImageJob?.cancel()
        activeImageJob = viewModelScope.launch {
            _imageStudioState.value = ImageStudioState.Generating
            try {
                val bitmap = aiService.generateImage(
                    prompt = prompt.trim(),
                    aspectRatio = aspectRatio,
                    style = style,
                    imageModel = imageModel,
                )
                val path = MediaUtils.saveBitmapToAppStorage(getApplication(), bitmap, "gen")
                repository.saveGeneratedImageRecord(
                    prompt = prompt.trim(),
                    enhancedPrompt = "${prompt.trim()}, ${style.promptSuffix}",
                    style = style.label,
                    aspectRatio = aspectRatio.label,
                    filePath = path,
                    modelName = imageModel.modelId,
                )
                _imageStudioState.value = ImageStudioState.Success(
                    imagePath = path,
                    promptUsed = prompt.trim(),
                    aspectRatio = aspectRatio.ratioFloat,
                )
            } catch (e: TimeoutCancellationException) {
                _imageStudioState.value = ImageStudioState.Error("Image generation timed out after 60 seconds. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Image generation failed", e)
                _imageStudioState.value = ImageStudioState.Error(formatFriendlyError(e))
            }
        }
    }

    fun deleteGeneratedImage(entity: GeneratedImageEntity) {
        viewModelScope.launch {
            repository.deleteGeneratedImage(entity)
            val current = _imageStudioState.value
            if (current is ImageStudioState.Success && current.imagePath == entity.filePath) {
                _imageStudioState.value = ImageStudioState.Idle
            }
        }
    }

    fun saveImageToGallery(filePath: String, title: String) {
        viewModelScope.launch {
            val result = MediaUtils.saveBitmapToGallery(getApplication(), filePath, title)
            _snackbarMessage.value = result.fold(
                onSuccess = { "Saved to Pictures/LumeraAI" },
                onFailure = { "Save failed: ${it.localizedMessage}" }
            )
        }
    }

    fun generateVideoStoryboard(
        prompt: String,
        referenceImageUri: Uri?,
        durationSeconds: Int,
        aspectRatio: AspectRatioOption,
        motion: VideoMotionPreset,
        visualStyle: ImageStylePreset,
    ) {
        if (prompt.isBlank()) return
        activeVideoJob?.cancel()
        activeVideoJob = viewModelScope.launch {
            _videoStudioState.value = VideoStudioState.Generating
            try {
                val refBitmap = if (referenceImageUri != null) {
                    MediaUtils.loadScaledBitmap(getApplication(), referenceImageUri)
                } else null

                val storyboard = aiService.generateVideoStoryboard(
                    userPrompt = prompt.trim(),
                    referenceImage = refBitmap,
                    durationSeconds = durationSeconds,
                    aspectRatio = aspectRatio,
                    motion = motion,
                    visualStyle = visualStyle,
                    language = settings.value.language,
                )
                val savedId = repository.saveStoryboard(storyboard)
                _videoStudioState.value = VideoStudioState.Success(storyboard.copy(id = savedId))
            } catch (e: TimeoutCancellationException) {
                _videoStudioState.value = VideoStudioState.Error("Storyboard generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Video storyboard failed", e)
                _videoStudioState.value = VideoStudioState.Error(formatFriendlyError(e))
            }
        }
    }

    fun selectSavedStoryboard(storyboard: VideoStoryboard) {
        _videoStudioState.value = VideoStudioState.Success(storyboard)
    }

    fun deleteStoryboard(id: Long) {
        viewModelScope.launch {
            repository.deleteStoryboard(id)
        }
    }

    fun generateCodeCanvas(prompt: String, modifyExisting: Boolean) {
        if (prompt.isBlank()) return
        activeCodeJob?.cancel()
        activeCodeJob = viewModelScope.launch {
            val previousHtml = if (modifyExisting) {
                (_codeCanvasState.value as? CodeCanvasState.Ready)?.html
            } else null

            _codeCanvasState.value = CodeCanvasState.Generating
            try {
                val html = aiService.generateCodeCanvas(
                    prompt = prompt.trim(),
                    currentHtml = previousHtml,
                    language = settings.value.language,
                    preferredModel = settings.value.preferredModel,
                )
                if (html.isBlank()) {
                    _codeCanvasState.value = CodeCanvasState.Error("Model returned empty code. Please try again.")
                } else {
                    _codeCanvasState.value = CodeCanvasState.Ready(
                        html = html,
                        title = prompt.trim().take(36),
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _codeCanvasState.value = CodeCanvasState.Error("Code generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Code canvas failed", e)
                _codeCanvasState.value = CodeCanvasState.Error(formatFriendlyError(e))
            }
        }
    }

    fun updateCanvasHtml(html: String) {
        val title = (_codeCanvasState.value as? CodeCanvasState.Ready)?.title ?: "Custom Canvas"
        _codeCanvasState.value = CodeCanvasState.Ready(html = html, title = title)
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            settingsStore.setDarkMode(!settings.value.isDarkMode)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDarkMode(enabled) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsStore.setLanguage(language) }
    }

    fun setPreferredModel(model: AiModelOption) {
        viewModelScope.launch { settingsStore.setPreferredModel(model) }
    }

    fun setAutoReadAloud(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoReadAloud(enabled) }
    }

    fun runConnectionTest() {
        viewModelScope.launch {
            val model = settings.value.preferredModel
            _connectionTestState.value = ConnectionTestState.Testing
            try {
                val ms = aiService.testConnection(model)
                _connectionTestState.value = ConnectionTestState.Success(model.label, ms)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(tag, "Connection test failed", e)
                _connectionTestState.value = ConnectionTestState.Error(formatFriendlyError(e))
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            stopGeneration()
            _currentSessionId.value = null
            repository.clearAllHistory()
            _imageStudioState.value = ImageStudioState.Idle
            _videoStudioState.value = VideoStudioState.Idle
            _snackbarMessage.value = "All local history cleared."
        }
    }

    fun notifyMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun extractFirstHtmlBlock(markdown: String): String? = aiService.extractFirstHtmlBlock(markdown)

    private fun formatFriendlyError(e: Exception): String {
        val raw = e.localizedMessage ?: e.message ?: "Unexpected error."
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "AI verification (App Check) failed. Please retry from a fresh launch. Details: $raw"
            "quota" in lower || "429" in lower || "resource_exhausted" in lower ->
                "Quota limit reached. Wait a moment and retry, or check Firebase Blaze billing for image generation."
            "billing" in lower ->
                "This model requires an active Firebase Blaze billing plan. ($raw)"
            "unable to resolve host" in lower || "network" in lower || "timeout" in lower ->
                "Network connection issue (इंटरनेट कनेक्शन जाँचें) और पुनः प्रयास करें।"
            else -> raw
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
