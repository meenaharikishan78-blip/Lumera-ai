package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CosmicBlueGlow
import com.example.ui.theme.CosmicEmerald
import com.example.ui.theme.CosmicGold
import com.example.ui.theme.CosmicVioletSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LumeraDesign
import kotlinx.coroutines.delay

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class Numbered(val index: String, val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data class MathBlock(val formula: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun MarkdownRenderer(
    markdown: String,
    onLivePreview: ((html: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = buildInlineStyled(block.text, LumeraDesign.extras.glowBlue),
                        style = style.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                is MdBlock.Paragraph -> {
                    SelectionContainer {
                        Text(
                            text = buildInlineStyled(block.text, LumeraDesign.extras.glowBlue),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                is MdBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = LumeraDesign.extras.glowBlue
                        )
                        SelectionContainer {
                            Text(
                                text = buildInlineStyled(block.text, LumeraDesign.extras.glowBlue),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.Numbered -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${block.index}.",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = LumeraDesign.extras.glowGold
                        )
                        SelectionContainer {
                            Text(
                                text = buildInlineStyled(block.text, LumeraDesign.extras.glowBlue),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .background(LumeraDesign.extras.glowViolet, RoundedCornerShape(2.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = buildInlineStyled(block.text, LumeraDesign.extras.glowBlue),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is MdBlock.MathBlock -> {
                    Surface(
                        color = LumeraDesign.extras.codeBackground,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, LumeraDesign.extras.glassBorder, RoundedCornerShape(12.dp))
                    ) {
                        SelectionContainer {
                            Text(
                                text = block.formula,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 14.sp,
                                color = CosmicGold,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                is MdBlock.CodeBlock -> {
                    CodeBlockCard(
                        language = block.language,
                        code = block.code,
                        onLivePreview = onLivePreview
                    )
                }

                is MdBlock.Table -> {
                    MarkdownTableCard(headers = block.headers, rows = block.rows)
                }

                MdBlock.Divider -> {
                    HorizontalDivider(
                        color = LumeraDesign.extras.subtleBorder,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onLivePreview: ((String) -> Unit)?,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    val isPreviewableHtml = remember(language, code) {
        val lang = language.lowercase()
        lang == "html" || lang == "htm" || code.contains("<!doctype html", ignoreCase = true) || code.contains("<html", ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LumeraDesign.extras.codeBackground)
            .border(1.dp, LumeraDesign.extras.glassBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LumeraDesign.extras.codeHeader)
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = CosmicBlueGlow,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = language.ifBlank { "code" }.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = Color(0xFF9FB4DC)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPreviewableHtml && onLivePreview != null) {
                    Surface(
                        onClick = { onLivePreview(code) },
                        shape = RoundedCornerShape(8.dp),
                        color = CosmicBlueGlow.copy(alpha = 0.2f),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Live Preview",
                                tint = CosmicBlueGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = CosmicBlueGlow
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    }
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy code",
                        tint = if (copied) CosmicEmerald else Color(0xFF9FB4DC),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        SelectionContainer {
            Text(
                text = highlightCode(code),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }
    }
}

@Composable
private fun MarkdownTableCard(headers: List<String>, rows: List<List<String>>) {
    val extras = LumeraDesign.extras
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, extras.glassBorder, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                headers.forEach { header ->
                    Text(
                        text = header.trim(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(120.dp)
                    )
                }
            }
            rows.forEachIndexed { idx, row ->
                if (idx > 0) {
                    HorizontalDivider(color = extras.subtleBorder)
                }
                Row(
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    headers.indices.forEach { colIdx ->
                        val cell = row.getOrNull(colIdx).orEmpty().trim()
                        Text(
                            text = buildInlineStyled(cell, extras.glowBlue),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(120.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun highlightCode(code: String): AnnotatedString {
    val keywords = setOf(
        "fun", "val", "var", "class", "object", "interface", "return", "if", "else", "when", "for", "while",
        "const", "let", "function", "import", "export", "default", "async", "await", "def", "from", "try",
        "catch", "new", "this", "true", "false", "null", "document", "window", "style", "script", "html", "body"
    )
    return buildAnnotatedString {
        var i = 0
        val baseColor = Color(0xFFE2E8F0)
        val keywordColor = CosmicVioletSoft
        val stringColor = CosmicEmerald
        val commentColor = Color(0xFF64748B)
        val numberColor = CosmicGold

        while (i < code.length) {
            when {
                code.startsWith("//", i) || code.startsWith("# ", i) -> {
                    val end = code.indexOf('\n', i).let { if (it == -1) code.length else it }
                    withStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)) {
                        append(code.substring(i, end))
                    }
                    i = end
                }
                code[i] == '"' || code[i] == '\'' || code[i] == '`' -> {
                    val quote = code[i]
                    var end = i + 1
                    while (end < code.length && code[end] != quote) {
                        if (code[end] == '\\' && end + 1 < code.length) end++
                        end++
                    }
                    if (end < code.length) end++
                    withStyle(SpanStyle(color = stringColor)) {
                        append(code.substring(i, end))
                    }
                    i = end
                }
                code[i].isDigit() -> {
                    var end = i + 1
                    while (end < code.length && (code[end].isDigit() || code[end] == '.')) end++
                    withStyle(SpanStyle(color = numberColor)) {
                        append(code.substring(i, end))
                    }
                    i = end
                }
                code[i].isLetter() || code[i] == '_' -> {
                    var end = i + 1
                    while (end < code.length && (code[end].isLetterOrDigit() || code[end] == '_')) end++
                    val word = code.substring(i, end)
                    withStyle(SpanStyle(color = if (word in keywords) keywordColor else baseColor)) {
                        append(word)
                    }
                    i = end
                }
                else -> {
                    withStyle(SpanStyle(color = baseColor)) {
                        append(code[i])
                    }
                    i++
                }
            }
        }
    }
}

private fun buildInlineStyled(text: String, accentColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = accentColor,
                                background = accentColor.copy(alpha = 0.12f),
                                fontSize = 13.sp
                            )
                        ) {
                            append(" ${text.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append('`')
                        i++
                    }
                }
                text[i] == '*' && i + 1 < text.length && text[i + 1] != ' ' -> {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append('*')
                        i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MdBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        when {
            trimmed.startsWith("```") -> {
                val lang = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                blocks.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
                i++
            }
            trimmed.startsWith("$$") -> {
                val formulaLines = mutableListOf<String>()
                val inlineRest = trimmed.removePrefix("$$")
                if (inlineRest.endsWith("$$") && inlineRest.length > 2) {
                    blocks.add(MdBlock.MathBlock(inlineRest.removeSuffix("$$").trim()))
                    i++
                } else {
                    if (inlineRest.isNotBlank()) formulaLines.add(inlineRest)
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                        formulaLines.add(lines[i])
                        i++
                    }
                    if (i < lines.size) {
                        val last = lines[i].trim().removeSuffix("$$")
                        if (last.isNotBlank()) formulaLines.add(last)
                        i++
                    }
                    blocks.add(MdBlock.MathBlock(formulaLines.joinToString("\n").trim()))
                }
            }
            trimmed.startsWith("|") && i + 1 < lines.size && lines[i + 1].trim().contains("---") -> {
                val headers = trimmed.trim('|').split("|").map { it.trim() }
                i += 2
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    rows.add(lines[i].trim().trim('|').split("|").map { it.trim() })
                    i++
                }
                blocks.add(MdBlock.Table(headers, rows))
            }
            trimmed == "---" || trimmed == "***" -> {
                blocks.add(MdBlock.Divider)
                i++
            }
            trimmed.startsWith("#") && trimmed.takeWhile { it == '#' }.length in 1..6 -> {
                val level = trimmed.takeWhile { it == '#' }.length
                val text = trimmed.drop(level).trim()
                blocks.add(MdBlock.Heading(level, text))
                i++
            }
            trimmed.startsWith("> ") -> {
                blocks.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
                i++
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                blocks.add(MdBlock.Bullet(trimmed.drop(2).trim()))
                i++
            }
            Regex("^\\d+\\.\\s+.*").matches(trimmed) -> {
                val dotIdx = trimmed.indexOf('.')
                val num = trimmed.substring(0, dotIdx)
                val body = trimmed.substring(dotIdx + 1).trim()
                blocks.add(MdBlock.Numbered(num, body))
                i++
            }
            trimmed.isEmpty() -> {
                i++
            }
            else -> {
                blocks.add(MdBlock.Paragraph(trimmed))
                i++
            }
        }
    }
    return blocks
}
