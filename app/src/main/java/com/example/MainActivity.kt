package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.StudioTab
import com.example.core.configureAppCheck
import com.example.ui.LumeraViewModel
import com.example.ui.components.AttachmentPickerSheetContent
import com.example.ui.components.ChatInputBar
import com.example.ui.components.LumeraDrawerContent
import com.example.ui.components.LumeraLogo
import com.example.ui.screens.ChatConversationView
import com.example.ui.screens.CodeCanvasScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.VideoStudioScreen
import com.example.ui.screens.WelcomeHomeScreen
import com.example.ui.theme.LumeraDesign
import com.example.ui.theme.LumeraTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val vm: LumeraViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()

            LumeraTheme(darkTheme = settings.isDarkMode) {
                LumeraAppShell(viewModel = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LumeraAppShell(viewModel: LumeraViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val chatMode by viewModel.chatMode.collectAsStateWithLifecycle()
    val currentSessionId by viewModel.currentSessionId.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingMessageId by viewModel.streamingMessageId.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val streamingThought by viewModel.streamingThought.collectAsStateWithLifecycle()
    val imageStudioState by viewModel.imageStudioState.collectAsStateWithLifecycle()
    val generatedImages by viewModel.generatedImages.collectAsStateWithLifecycle()
    val videoStudioState by viewModel.videoStudioState.collectAsStateWithLifecycle()
    val savedStoryboards by viewModel.savedStoryboards.collectAsStateWithLifecycle()
    val codeCanvasState by viewModel.codeCanvasState.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val partialVoiceText by viewModel.voiceManager.partialText.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.voiceManager.speakingMessageId.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceManager.voiceError.collectAsStateWithLifecycle()

    var showAttachSheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var videoRefUri by remember { mutableStateOf<Uri?>(null) }

    // Snackbars
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeSnackbar()
        }
    }
    LaunchedEffect(voiceError) {
        voiceError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.voiceManager.clearError()
        }
    }

    // Back button returns from secondary studios to Omni Chat
    BackHandler(enabled = activeTab != StudioTab.OMNI_CHAT || drawerState.isOpen) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.selectTab(StudioTab.OMNI_CHAT)
        }
    }

    // Zero-Permission Photo Picker (Chat)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(uri)
        }
    }

    // Zero-Permission Photo Picker (Video Reference)
    val videoRefPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoRefUri = uri
        }
    }

    // Zero-Permission SAF Document Picker
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachDocumentUri(uri)
        }
    }

    // Runtime Audio Permission for SpeechRecognizer
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceManager.startListening(settings.language.speechCode) { text ->
                viewModel.updateInputText(
                    if (inputText.isBlank()) text else "$inputText $text"
                )
            }
        } else {
            viewModel.notifyMessage("Microphone permission is needed for voice input.")
        }
    }

    val handleToggleVoice = {
        if (isListening) {
            viewModel.voiceManager.stopListening()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.voiceManager.startListening(settings.language.speechCode) { text ->
                    viewModel.updateInputText(
                        if (inputText.isBlank()) text else "$inputText $text"
                    )
                }
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val drawerBody: @Composable (closeDrawer: () -> Unit) -> Unit = { closeDrawer ->
        LumeraDrawerContent(
            activeTab = activeTab,
            currentSessionId = currentSessionId,
            sessions = sessions,
            searchQuery = searchQuery,
            isDarkMode = settings.isDarkMode,
            onSearchChange = viewModel::updateSearchQuery,
            onNewChat = {
                viewModel.startNewChat(StudioTab.OMNI_CHAT)
                closeDrawer()
            },
            onSelectTab = { tab ->
                viewModel.selectTab(tab)
                closeDrawer()
            },
            onSelectSession = { session ->
                viewModel.openSession(session)
                closeDrawer()
            },
            onRenameSession = viewModel::renameSession,
            onDeleteSession = viewModel::deleteSession,
            onToggleTheme = viewModel::toggleDarkMode,
            onOpenSettings = {
                showSettings = true
                closeDrawer()
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        val mainScaffold: @Composable (showMenuButton: Boolean) -> Unit = { showMenuButton ->
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    LumeraTopBar(
                        activeTab = activeTab,
                        isDarkMode = settings.isDarkMode,
                        showMenuButton = showMenuButton,
                        onOpenMenu = { scope.launch { drawerState.open() } },
                        onToggleTheme = viewModel::toggleDarkMode,
                        onNewChat = { viewModel.startNewChat(StudioTab.OMNI_CHAT) },
                    )
                },
                bottomBar = {
                    if (activeTab == StudioTab.OMNI_CHAT || activeTab == StudioTab.DEEP_RESEARCH) {
                        ChatInputBar(
                            inputText = inputText,
                            onInputChange = viewModel::updateInputText,
                            activeMode = chatMode,
                            onModeSelect = viewModel::selectChatMode,
                            pendingAttachment = pendingAttachment,
                            onClearAttachment = viewModel::clearAttachment,
                            onOpenAttachSheet = { showAttachSheet = true },
                            isListening = isListening,
                            partialVoiceText = partialVoiceText,
                            onToggleVoice = handleToggleVoice,
                            isGenerating = isGenerating,
                            onSend = { viewModel.sendChatMessage() },
                            onStop = viewModel::stopGeneration,
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeTab) {
                        StudioTab.OMNI_CHAT, StudioTab.DEEP_RESEARCH -> {
                            if (messages.isEmpty() && currentSessionId == null) {
                                WelcomeHomeScreen(
                                    isDarkMode = settings.isDarkMode,
                                    isResearchMode = activeTab == StudioTab.DEEP_RESEARCH,
                                    onOpenStudio = viewModel::selectTab,
                                    onQuickPrompt = { prompt, mode ->
                                        viewModel.sendChatMessage(overridePrompt = prompt, overrideMode = mode)
                                    }
                                )
                            } else {
                                ChatConversationView(
                                    messages = messages,
                                    streamingMessageId = streamingMessageId,
                                    streamingText = streamingText,
                                    streamingThought = streamingThought,
                                    speakingMessageId = speakingMessageId,
                                    onRegenerate = viewModel::regenerateFromMessage,
                                    onEditPrompt = viewModel::editPromptIntoInput,
                                    onReadAloud = { id, text ->
                                        viewModel.voiceManager.speak(id, text, settings.language)
                                    },
                                    onOpenLivePreview = { html ->
                                        viewModel.openCodeInLiveCanvas(html, "Chat Preview")
                                    }
                                )
                            }
                        }

                        StudioTab.IMAGE_STUDIO -> {
                            ImageStudioScreen(
                                state = imageStudioState,
                                gallery = generatedImages,
                                onEnhancePrompt = viewModel::enhanceImagePrompt,
                                onGenerate = viewModel::generateImage,
                                onSaveToGallery = viewModel::saveImageToGallery,
                                onDeleteImage = viewModel::deleteGeneratedImage,
                            )
                        }

                        StudioTab.VIDEO_STUDIO -> {
                            VideoStudioScreen(
                                state = videoStudioState,
                                savedStoryboards = savedStoryboards,
                                referenceImageUri = videoRefUri,
                                onPickReferenceImage = {
                                    videoRefPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearReferenceImage = { videoRefUri = null },
                                onGenerate = viewModel::generateVideoStoryboard,
                                onSelectSaved = viewModel::selectSavedStoryboard,
                                onDeleteSaved = viewModel::deleteStoryboard,
                                onNotify = viewModel::notifyMessage,
                            )
                        }

                        StudioTab.CODE_CANVAS -> {
                            CodeCanvasScreen(
                                state = codeCanvasState,
                                onGenerateCode = viewModel::generateCodeCanvas,
                                onUpdateHtml = viewModel::updateCanvasHtml,
                                onNotify = viewModel::notifyMessage,
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                drawerBody {}
                Spacer(
                    modifier = Modifier
                        .width(1.dp)
                        .background(LumeraDesign.extras.subtleBorder)
                )
                Box(modifier = Modifier.weight(1f)) {
                    mainScaffold(false)
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        drawerContentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        drawerBody { scope.launch { drawerState.close() } }
                    }
                }
            ) {
                mainScaffold(true)
            }
        }
    }

    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AttachmentPickerSheetContent(
                onPickPhoto = {
                    showAttachSheet = false
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickFile = {
                    showAttachSheet = false
                    filePickerLauncher.launch(
                        arrayOf("text/*", "application/json", "application/xml", "application/javascript")
                    )
                }
            )
        }
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            connectionTestState = connectionTestState,
            onSetDarkMode = viewModel::setDarkMode,
            onSetLanguage = viewModel::setLanguage,
            onSetModel = viewModel::setPreferredModel,
            onSetAutoRead = viewModel::setAutoReadAloud,
            onTestConnection = viewModel::runConnectionTest,
            onClearAllHistory = viewModel::clearAllHistory,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun LumeraTopBar(
    activeTab: StudioTab,
    isDarkMode: Boolean,
    showMenuButton: Boolean,
    onOpenMenu: () -> Unit,
    onToggleTheme: () -> Unit,
    onNewChat: () -> Unit,
) {
    val extras = LumeraDesign.extras
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showMenuButton) {
                        IconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("menu_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open menu",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }

                    LumeraLogo(size = 26.dp, animated = true)
                    Text(
                        text = "Lumera AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.border(1.dp, extras.subtleBorder, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = activeTab.titleEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.glowBlue,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("top_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Switch theme",
                            tint = if (isDarkMode) extras.glowGold else extras.glowViolet,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("top_new_chat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New chat",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .size(width = 0.dp, height = 1.dp)
                    .background(extras.subtleBorder)
            )
        }
    }
}
