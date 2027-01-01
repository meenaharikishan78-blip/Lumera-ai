package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AspectRatioOption
import com.example.core.ImageStylePreset
import com.example.core.VideoMotionPreset
import com.example.core.VideoStoryboard
import com.example.ui.VideoStudioState
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicViolet
import com.example.ui.theme.LumeraDesign

@Composable
fun VideoStudioScreen(
    state: VideoStudioState,
    savedStoryboards: List<VideoStoryboard>,
    referenceImageUri: Uri?,
    onPickReferenceImage: () -> Unit,
    onClearReferenceImage: () -> Unit,
    onGenerate: (String, Uri?, Int, AspectRatioOption, VideoMotionPreset, ImageStylePreset) -> Unit,
    onSelectSaved: (VideoStoryboard) -> Unit,
    onDeleteSaved: (Long) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LumeraDesign.extras
    val clipboard = LocalClipboardManager.current

    var prompt by remember { mutableStateOf("") }
    var durationSec by remember { mutableIntStateOf(10) }
    var aspectRatio by remember { mutableStateOf(AspectRatioOption.PORTRAIT) }
    var motion by remember { mutableStateOf(VideoMotionPreset.CINEMATIC_PAN) }
    var style by remember { mutableStateOf(ImageStylePreset.CINEMATIC) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(extras.glowGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    tint = extras.glowGold,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "AI Video Studio",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "5–10s Short Storyboard, Voiceover & Veo Prompt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Transparent Veo Fallback Info Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = extras.glowGold.copy(alpha = 0.1f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, extras.glowGold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = extras.glowGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Direct Veo MP4 rendering is not enabled on client-side Firebase AI Logic. Lumera instantly generates your full scene-by-scene storyboard, camera directions, voiceover script, and a ready-to-paste Veo prompt!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Video concept (वीडियो का आइडिया लिखें)") },
            placeholder = { Text("A rain-soaked neon Mumbai street morphing into a futuristic skyrail at sunrise...") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_prompt_input")
        )

        // Optional Reference Image
        if (referenceImageUri != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, extras.glassBorder, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = referenceImageUri,
                        contentDescription = "Reference frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Text(
                        text = "Reference frame attached",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearReferenceImage) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove reference image")
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = onPickReferenceImage,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add Reference Image (Optional)")
            }
        }

        // Duration & Aspect Ratio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(5, 8, 10).forEach { sec ->
                val active = durationSec == sec
                Surface(
                    onClick = { durationSec = sec },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) extras.glowGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, if (active) extras.glowGold else extras.glassBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "${sec}s",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (active) extras.glowGold else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                    )
                }
            }
            listOf(AspectRatioOption.PORTRAIT, AspectRatioOption.LANDSCAPE).forEach { r ->
                val active = aspectRatio == r
                Surface(
                    onClick = { aspectRatio = r },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) extras.glowBlue.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, if (active) extras.glowBlue else extras.glassBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = r.label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (active) extras.glowBlue else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                    )
                }
            }
        }

        // Camera Motion Control
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Camera Motion",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoMotionPreset.entries.forEach { m ->
                    val active = motion == m
                    Surface(
                        onClick = { motion = m },
                        shape = RoundedCornerShape(20.dp),
                        color = if (active) extras.glowViolet.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.border(1.dp, if (active) extras.glowViolet else extras.glassBorder, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) extras.glowViolet else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Style Preset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ImageStylePreset.entries.forEach { s ->
                val active = style == s
                Surface(
                    onClick = { style = s },
                    shape = RoundedCornerShape(20.dp),
                    color = if (active) extras.glowGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.border(1.dp, if (active) extras.glowGold else extras.subtleBorder, RoundedCornerShape(20.dp))
                ) {
                    Text(
                        text = s.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) extras.glowGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Button(
            onClick = {
                onGenerate(prompt, referenceImageUri, durationSec, aspectRatio, motion, style)
            },
            enabled = prompt.isNotBlank() && state !is VideoStudioState.Generating,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(CosmicViolet, CosmicGold)))
                .testTag("generate_storyboard_btn")
        ) {
            if (state is VideoStudioState.Generating) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Creating Storyboard...", color = Color.White)
            } else {
                Text(
                    text = "Create Video Storyboard & Script",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        when (state) {
            is VideoStudioState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            is VideoStudioState.Success -> {
                val sb = state.storyboard
                StoryboardDetailCard(
                    storyboard = sb,
                    onCopyPrompt = {
                        clipboard.setText(AnnotatedString(sb.readyVeoPrompt))
                        onNotify("Master Veo prompt copied!")
                    },
                    onCopyScript = {
                        clipboard.setText(AnnotatedString(sb.voiceoverScript))
                        onNotify("Voiceover script copied!")
                    }
                )
            }
            else -> Unit
        }

        // Saved Storyboards
        if (savedStoryboards.isNotEmpty()) {
            Text(
                text = "Saved Storyboards (${savedStoryboards.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedStoryboards.forEach { sb ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, extras.subtleBorder, RoundedCornerShape(14.dp))
                            .clickable { onSelectSaved(sb) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sb.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sb.durationSeconds}s • ${sb.aspectRatio} • ${sb.motionStyle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.mutedText
                                )
                            }
                            IconButton(onClick = { onDeleteSaved(sb.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete storyboard", tint = extras.mutedText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StoryboardDetailCard(
    storyboard: VideoStoryboard,
    onCopyPrompt: () -> Unit,
    onCopyScript: () -> Unit,
) {
    val extras = LumeraDesign.extras
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, extras.glassBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = storyboard.title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${storyboard.durationSeconds}s • ${storyboard.aspectRatio} • ${storyboard.visualStyle} • ${storyboard.motionStyle}",
            style = MaterialTheme.typography.labelSmall,
            color = extras.glowGold
        )

        // Scenes
        storyboard.scenes.forEach { scene ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, extras.subtleBorder, RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Scene ${scene.sceneNumber}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = extras.glowBlue
                        )
                        Text(
                            text = scene.durationSec,
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.glowViolet
                        )
                    }
                    Text(
                        text = scene.visualDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = extras.mutedText, modifier = Modifier.size(14.dp))
                        Text(
                            text = scene.cameraDirection,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (scene.voiceoverLine.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = extras.glowGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = "\"${scene.voiceoverLine}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Music Mood
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = extras.glowViolet, modifier = Modifier.size(16.dp))
            Text(
                text = "Audio / Music: ${storyboard.musicMood}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Voiceover Copy Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Full Voiceover Script", style = MaterialTheme.typography.labelLarge, color = extras.glowGold)
                    IconButton(onClick = onCopyScript) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy script", modifier = Modifier.size(18.dp))
                    }
                }
                Text(storyboard.voiceoverScript, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        // Master Veo Prompt Copy Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = extras.codeBackground,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, extras.glassBorder, RoundedCornerShape(12.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ready-to-Use Veo Prompt", style = MaterialTheme.typography.labelLarge, color = extras.glowBlue)
                    IconButton(onClick = onCopyPrompt) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Veo prompt", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Text(storyboard.readyVeoPrompt, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE2E8F0))
            }
        }
    }
}
