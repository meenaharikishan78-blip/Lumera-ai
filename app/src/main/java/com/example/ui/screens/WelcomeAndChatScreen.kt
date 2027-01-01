package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ChatMessageUi
import com.example.core.ChatMode
import com.example.core.StudioTab
import com.example.ui.components.LumeraLogo
import com.example.ui.components.MarkdownRenderer
import com.example.ui.components.SourcesRow
import com.example.ui.components.ThinkingProcessCard
import com.example.ui.theme.CosmicBlue
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.LumeraDesign
import kotlinx.coroutines.delay
import java.io.File

private data class StarterCardData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String,
    val onAction: () -> Unit,
)

@Composable
fun WelcomeHomeScreen(
    isDarkMode: Boolean,
    isResearchMode: Boolean,
    onOpenStudio: (StudioTab) -> Unit,
    onQuickPrompt: (String, ChatMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LumeraDesign.extras
    val starters = listOf(
        StarterCardData(
            title = "फोटो / इमेज बनाओ",
            subtitle = "Pro AI Image Studio • 16:9 / 9:16",
            icon = Icons.Rounded.Palette,
            accent = extras.glowViolet,
            testTag = "starter_image",
            onAction = { onOpenStudio(StudioTab.IMAGE_STUDIO) }
        ),
        StarterCardData(
            title = "10-सेकंड वीडियो बनाओ",
            subtitle = "Storyboard, voiceover & Veo prompt",
            icon = Icons.Rounded.MovieCreation,
            accent = extras.glowGold,
            testTag = "starter_video",
            onAction = { onOpenStudio(StudioTab.VIDEO_STUDIO) }
        ),
        StarterCardData(
            title = "ऐप / वेबसाइट कोड करो",
            subtitle = "Live HTML/CSS/JS preview canvas",
            icon = Icons.Rounded.Code,
            accent = extras.success,
            testTag = "starter_code",
            onAction = { onOpenStudio(StudioTab.CODE_CANVAS) }
        ),
        StarterCardData(
            title = "डीप रिसर्च करो",
            subtitle = "Live Google Search with sources",
            icon = Icons.Rounded.TravelExplore,
            accent = extras.glowBlue,
            testTag = "starter_research",
            onAction = {
                onQuickPrompt(
                    "Latest major breakthroughs in AI and space exploration this year — give a clean summary table with verified sources.",
                    ChatMode.RESEARCH
                )
            }
        ),
        StarterCardData(
            title = "यूट्यूब / रील स्क्रिप्ट",
            subtitle = "Viral hook, pacing & CTA script",
            icon = Icons.Rounded.VideoLibrary,
            accent = extras.glowGold,
            testTag = "starter_script",
            onAction = {
                onQuickPrompt(
                    "एक हाई-रिटेंशन 60 सेकंड की YouTube Shorts / Instagram Reel स्क्रिप्ट लिखो — विषय: AI से पढ़ाई और प्रोडक्टिविटी 10x कैसे बढ़ाएं। हुक, बॉडी और CTA शामिल करो।",
                    ChatMode.FAST
                )
            }
        ),
        StarterCardData(
            title = "पढ़ाई / प्रोजेक्ट हेल्प",
            subtitle = "Deep Think step-by-step tutor",
            icon = Icons.Rounded.AutoStories,
            accent = extras.glowViolet,
            testTag = "starter_study",
            onAction = {
                onQuickPrompt(
                    "Quantum Computing को सरल हिंदी उदाहरणों और एक आसान तुलना टेबल के साथ समझाओ ताकि मैं कॉलेज प्रोजेक्ट में प्रस्तुत कर सकूं।",
                    ChatMode.DEEP_THINK
                )
            }
        ),
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (isDarkMode) {
            Image(
                painter = painterResource(id = R.drawable.lumera_cosmic_bg_1798799762168),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.55f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))

            LumeraLogo(size = 76.dp, animated = true)

            Spacer(Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = extras.glowGold.copy(alpha = 0.14f),
                modifier = Modifier.border(1.dp, extras.glowGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Text(
                    text = if (isResearchMode) "DEEP RESEARCH • LIVE SEARCH" else "MULTIMODAL SUPER AI",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = extras.glowGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = if (isResearchMode) "लाइव वेब रिसर्च शुरू करें" else "नमस्ते! मैं Lumera AI हूँ",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (isResearchMode) {
                    "Verified live knowledge with Google Search grounding & clickable source links."
                } else {
                    "Chat, Deep Think, Live Research, Pro Image Studio, Video Storyboard & Code Canvas — all in one."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 460.dp)
            )

            Spacer(Modifier.height(26.dp))

            // 6 Smart Starter Cards (2-column responsive grid)
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                starters.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { card ->
                            StarterCard(
                                data = card,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StarterCard(
    data: StarterCardData,
    modifier: Modifier = Modifier,
) {
    val extras = LumeraDesign.extras
    Surface(
        onClick = data.onAction,
        shape = RoundedCornerShape(18.dp),
        color = extras.glassSurface,
        modifier = modifier
            .border(1.dp, extras.glassBorder, RoundedCornerShape(18.dp))
            .testTag(data.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(data.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = data.title,
                    tint = data.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = data.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ChatConversationView(
    messages: List<ChatMessageUi>,
    streamingMessageId: Long?,
    streamingText: String,
    streamingThought: String,
    speakingMessageId: Long?,
    onRegenerate: (ChatMessageUi) -> Unit,
    onEditPrompt: (String) -> Unit,
    onReadAloud: (Long, String) -> Unit,
    onOpenLivePreview: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length, streamingThought.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(messages, key = { it.id }) { msg ->
            val isThisStreaming = msg.id == streamingMessageId
            val effectiveText = if (isThisStreaming) streamingText else msg.content
            val effectiveThought = if (isThisStreaming) streamingThought else msg.thinkingText

            if (msg.role == "user") {
                UserMessageBubble(msg = msg, onEdit = { onEditPrompt(msg.content) })
            } else {
                AssistantMessageCard(
                    msg = msg.copy(
                        content = effectiveText,
                        thinkingText = effectiveThought,
                        isStreaming = isThisStreaming
                    ),
                    isSpeaking = speakingMessageId == msg.id,
                    onRegenerate = { onRegenerate(msg) },
                    onReadAloud = { onReadAloud(msg.id, effectiveText) },
                    onOpenLivePreview = onOpenLivePreview,
                )
            }
        }
    }
}

@Composable
private fun UserMessageBubble(
    msg: ChatMessageUi,
    onEdit: () -> Unit,
) {
    val extras = LumeraDesign.extras
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        msg.attachmentImagePath?.let { path ->
            val file = remember(path) { File(path) }
            if (file.exists()) {
                AsyncImage(
                    model = file,
                    contentDescription = msg.attachmentName ?: "Attached image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .widthIn(max = 220.dp)
                        .height(160.dp)
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, extras.glassBorder, RoundedCornerShape(16.dp))
                )
            }
        }

        if (msg.attachmentName != null && msg.attachmentImagePath == null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = extras.glowBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = msg.attachmentName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            color = extras.userBubble,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .border(
                    width = 1.dp,
                    color = extras.glowBlue.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp)
                )
        ) {
            Text(
                text = msg.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
            )
        }

        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit prompt",
                tint = extras.mutedText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AssistantMessageCard(
    msg: ChatMessageUi,
    isSpeaking: Boolean,
    onRegenerate: () -> Unit,
    onReadAloud: () -> Unit,
    onOpenLivePreview: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extras = LumeraDesign.extras
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // AI Avatar & Mode Tag
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LumeraLogo(size = 24.dp, animated = msg.isStreaming)
            Text(
                text = "Lumera AI",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (msg.mode) {
                    ChatMode.DEEP_THINK -> extras.glowViolet.copy(alpha = 0.16f)
                    ChatMode.RESEARCH -> extras.glowGold.copy(alpha = 0.16f)
                    ChatMode.FAST -> extras.glowBlue.copy(alpha = 0.14f)
                }
            ) {
                Text(
                    text = msg.mode.labelEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (msg.mode) {
                        ChatMode.DEEP_THINK -> extras.glowViolet
                        ChatMode.RESEARCH -> extras.glowGold
                        ChatMode.FAST -> extras.glowBlue
                    },
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }

        // Collapsible Thinking Process
        if (msg.thinkingText.isNotBlank() || (msg.isStreaming && msg.mode == ChatMode.DEEP_THINK)) {
            ThinkingProcessCard(
                thinkingText = msg.thinkingText,
                isStreaming = msg.isStreaming,
            )
        }

        // Streaming indicator before first token
        if (msg.isStreaming && msg.content.isBlank()) {
            StreamingDotsRow()
        } else if (msg.isError) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = msg.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            MarkdownRenderer(
                markdown = msg.content,
                onLivePreview = onOpenLivePreview,
            )
        }

        // Google Search Grounding Sources
        if (msg.sources.isNotEmpty()) {
            SourcesRow(sources = msg.sources)
        }

        // Action Bar below completed response
        if (!msg.isStreaming && msg.content.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(msg.content))
                        copied = true
                    },
                    modifier = Modifier.testTag("copy_response_btn")
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy response",
                        tint = if (copied) extras.success else extras.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onReadAloud,
                    modifier = Modifier.testTag("read_aloud_btn")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                        contentDescription = if (isSpeaking) "Stop reading" else "Read aloud",
                        tint = if (isSpeaking) extras.glowGold else extras.mutedText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onRegenerate,
                    modifier = Modifier.testTag("regenerate_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Regenerate response",
                        tint = extras.mutedText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, msg.content)
                        }
                        context.startActivity(Intent.createChooser(share, "Share Lumera AI Response"))
                    },
                    modifier = Modifier.testTag("share_response_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share response",
                        tint = extras.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamingDotsRow() {
    val transition = rememberInfiniteTransition(label = "dots")
    val pulse by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 6.dp)
    ) {
        listOf(CosmicBlue, CosmicViolet, CosmicGold).forEach { c ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(pulse)
                    .clip(CircleShape)
                    .background(c)
            )
        }
        Text(
            text = "Lumera सोच रहा है...",
            style = MaterialTheme.typography.bodySmall,
            color = LumeraDesign.extras.mutedText
        )
    }
}
