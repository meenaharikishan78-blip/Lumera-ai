package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CodeCanvasState
import com.example.ui.components.WebViewPreview
import com.example.ui.theme.CosmicBlue
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LumeraDesign

private val DefaultTemplates = listOf(
    "Calculator" to "Build a sleek dark glassmorphism scientific calculator app with smooth button feedback and history strip.",
    "Snake Game" to "Build a neon glowing mobile-touch Snake Game with score, high score, restart button, and smooth arrow touch controls.",
    "Pomodoro" to "Build a gorgeous Pomodoro focus timer app with circular progress ring, Start/Pause/Reset, and ambient cosmic theme.",
    "Portfolio" to "Build a modern futuristic developer portfolio landing page with hero section, project cards, and contact button.",
)

@Composable
fun CodeCanvasScreen(
    state: CodeCanvasState,
    onGenerateCode: (String, Boolean) -> Unit,
    onUpdateHtml: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LumeraDesign.extras
    val clipboard = LocalClipboardManager.current
    var prompt by remember { mutableStateOf("") }
    var showPreview by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Template Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DefaultTemplates.forEach { (name, templatePrompt) ->
                Surface(
                    onClick = { prompt = templatePrompt },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.border(1.dp, extras.subtleBorder, RoundedCornerShape(18.dp))
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.success,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Prompt Input + Build Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Build a game, UI, or web app...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("canvas_prompt_input")
            )
            Button(
                onClick = {
                    val modify = state is CodeCanvasState.Ready
                    onGenerateCode(prompt, modify)
                    showPreview = true
                },
                enabled = prompt.isNotBlank() && state !is CodeCanvasState.Generating,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                modifier = Modifier
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(CosmicEmerald, CosmicBlue)))
                    .testTag("canvas_build_btn")
            ) {
                if (state is CodeCanvasState.Generating) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        text = if (state is CodeCanvasState.Ready) "Update" else "Build",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Preview / Code Toolbar
        if (state is CodeCanvasState.Ready) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { showPreview = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (showPreview) extras.success.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.border(
                            1.dp,
                            if (showPreview) extras.success else extras.subtleBorder,
                            RoundedCornerShape(10.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = extras.success, modifier = Modifier.size(16.dp))
                            Text("Live Preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Surface(
                        onClick = { showPreview = false },
                        shape = RoundedCornerShape(10.dp),
                        color = if (!showPreview) extras.glowBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.border(
                            1.dp,
                            if (!showPreview) extras.glowBlue else extras.subtleBorder,
                            RoundedCornerShape(10.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = extras.glowBlue, modifier = Modifier.size(16.dp))
                            Text("Code", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(state.html))
                        onNotify("HTML code copied!")
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy HTML", tint = extras.mutedText, modifier = Modifier.size(19.dp))
                }
            }
        }

        // Main Canvas Area (Adaptive side-by-side on wide screens)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(extras.codeBackground)
                .border(1.dp, extras.glassBorder, RoundedCornerShape(18.dp))
        ) {
            val isWide = maxWidth >= 700.dp

            when (state) {
                is CodeCanvasState.Idle -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = extras.success,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Live Code & App Canvas",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Pick a template above or describe any app, game, or UI — Lumera renders it live right here!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                is CodeCanvasState.Generating -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = extras.success)
                        Spacer(Modifier.height(12.dp))
                        Text("Building live app canvas...", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE2E8F0))
                    }
                }

                is CodeCanvasState.Error -> {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(state.message, color = Color(0xFFFFD6DF), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is CodeCanvasState.Ready -> {
                    if (isWide) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                OutlinedTextField(
                                    value = state.html,
                                    onValueChange = onUpdateHtml,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 11.5.sp
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.width(1.dp).fillMaxHeight().background(extras.glassBorder))
                            WebViewPreview(
                                html = state.html,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    } else if (showPreview) {
                        WebViewPreview(
                            html = state.html,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                        ) {
                            OutlinedTextField(
                                value = state.html,
                                onValueChange = onUpdateHtml,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
