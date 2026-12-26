package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import com.example.ui.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ExtractedCodeBlock
import com.example.data.model.GeminiModelSpec
import com.example.data.model.ThinkingOption
import com.example.data.repository.StarterCatalog
import com.example.ui.theme.CodeBlockBgDark
import com.example.ui.theme.CodeBlockHeaderDark
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceVariant

@Composable
fun StudioModelPill(
    model: GeminiModelSpec,
    thinkingOption: ThinkingOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.testTag("model_selector_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = model.shortBadge,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = thinkingOption.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Change model",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun AvatarActionButton(
    photoUrl: String?,
    displayName: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val initial = (displayName?.firstOrNull() ?: 'S').uppercaseChar().toString()
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("account_settings_button"),
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Account and settings",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

private sealed interface MessageSegment {
    data class TextBlock(val text: String) : MessageSegment
    data class CodeBlock(val block: ExtractedCodeBlock) : MessageSegment
}

private val CODE_FENCE_SPLIT_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
private val UNCLOSED_FENCE_SPLIT_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]+)$")
private val RAW_HTML_SPLIT_REGEX = Regex("(?is)(<!doctype\\s+html[\\s\\S]*?(?:</html>|$)|<html[\\s>][\\s\\S]*?(?:</html>|$))")
private val STRAY_FENCE_LINE_REGEX = Regex("(?m)^\\s*```+\\s*$")

private fun looksLikeRawHtml(code: String): Boolean {
    val head = code.trimStart().lowercase().take(240)
    return head.startsWith("<!doctype html") || head.startsWith("<html") ||
        (head.contains("<head") && head.contains("<body"))
}

private fun cleanPlainTextBlock(text: String): String =
    text.replace(STRAY_FENCE_LINE_REGEX, "").trim()

private fun appendTextWithHtmlExtraction(
    rawSlice: String,
    codeIndexStart: Int,
    out: MutableList<MessageSegment>,
): Int {
    var codeIndex = codeIndexStart
    var pos = 0
    for (htmlMatch in RAW_HTML_SPLIT_REGEX.findAll(rawSlice)) {
        val candidate = htmlMatch.value.replace(STRAY_FENCE_LINE_REGEX, "").trim()
        if (candidate.length < 40) continue
        if (htmlMatch.range.first > pos) {
            val before = cleanPlainTextBlock(rawSlice.substring(pos, htmlMatch.range.first))
            if (before.isNotEmpty()) out.add(MessageSegment.TextBlock(before))
        }
        out.add(
            MessageSegment.CodeBlock(
                ExtractedCodeBlock(
                    language = "html",
                    suggestedPath = if (codeIndex == 1) "index.html" else "page_$codeIndex.html",
                    code = candidate,
                )
            )
        )
        codeIndex++
        pos = htmlMatch.range.last + 1
    }
    if (pos < rawSlice.length) {
        val remaining = cleanPlainTextBlock(rawSlice.substring(pos))
        if (remaining.isNotEmpty()) out.add(MessageSegment.TextBlock(remaining))
    }
    return codeIndex
}

private fun splitMarkdownSegments(raw: String): List<MessageSegment> {
    val result = mutableListOf<MessageSegment>()
    var lastIndex = 0
    var codeIndex = 1
    for (match in CODE_FENCE_SPLIT_REGEX.findAll(raw)) {
        if (match.range.first > lastIndex) {
            codeIndex = appendTextWithHtmlExtraction(
                rawSlice = raw.substring(lastIndex, match.range.first),
                codeIndexStart = codeIndex,
                out = result,
            )
        }
        val rawLang = match.groupValues[1].trim().lowercase().ifBlank { "text" }
        val code = match.groupValues[2].trimEnd()
        val lang = if (rawLang == "text" && looksLikeRawHtml(code)) "html" else rawLang
        val ext = StarterCatalog.extensionForLanguage(lang)
        val suggested = StarterCatalog.extractCodeBlocks(match.value).firstOrNull()?.suggestedPath
            ?: if (lang == "html") "index.html" else "src/snippet_$codeIndex.$ext"
        result.add(
            MessageSegment.CodeBlock(
                ExtractedCodeBlock(
                    language = lang,
                    suggestedPath = suggested,
                    code = code,
                )
            )
        )
        codeIndex++
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        val tail = raw.substring(lastIndex)
        val unclosed = UNCLOSED_FENCE_SPLIT_REGEX.find(tail)
        if (unclosed != null) {
            if (unclosed.range.first > 0) {
                codeIndex = appendTextWithHtmlExtraction(
                    rawSlice = tail.substring(0, unclosed.range.first),
                    codeIndexStart = codeIndex,
                    out = result,
                )
            }
            val rawLang = unclosed.groupValues[1].trim().lowercase().ifBlank { "text" }
            val code = unclosed.groupValues[2].replace(STRAY_FENCE_LINE_REGEX, "").trimEnd()
            if (code.isNotBlank()) {
                val lang = if (rawLang == "text" && looksLikeRawHtml(code)) "html" else rawLang
                val ext = StarterCatalog.extensionForLanguage(lang)
                result.add(
                    MessageSegment.CodeBlock(
                        ExtractedCodeBlock(
                            language = lang,
                            suggestedPath = if (lang == "html") "index.html" else "src/snippet_$codeIndex.$ext",
                            code = code,
                        )
                    )
                )
            }
        } else {
            appendTextWithHtmlExtraction(rawSlice = tail, codeIndexStart = codeIndex, out = result)
        }
    }
    if (result.isEmpty() && raw.isNotBlank()) {
        val cleaned = cleanPlainTextBlock(raw)
        if (cleaned.isNotEmpty()) result.add(MessageSegment.TextBlock(cleaned))
    }
    return result
}

@Composable
fun RichMarkdownMessage(
    text: String,
    onCopyCode: (String) -> Unit,
    onSaveCode: (ExtractedCodeBlock) -> Unit,
    modifier: Modifier = Modifier,
) {
    val segments = remember(text) { splitMarkdownSegments(text) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        for (segment in segments) {
            when (segment) {
                is MessageSegment.TextBlock -> {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val lines = segment.text.lines()
                            for (line in lines) {
                                when {
                                    line.startsWith("### ") -> Text(
                                        text = line.removePrefix("### ").trim(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    line.startsWith("## ") -> Text(
                                        text = line.removePrefix("## ").trim(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    line.startsWith("# ") -> Text(
                                        text = line.removePrefix("# ").trim(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    line.isBlank() -> Spacer(Modifier.height(2.dp))
                                    else -> Text(
                                        text = line.replace("**", ""),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
                is MessageSegment.CodeBlock -> {
                    CodeSnippetCard(
                        block = segment.block,
                        onCopy = { onCopyCode(segment.block.code) },
                        onSave = { onSaveCode(segment.block) },
                    )
                }
            }
        }
    }
}

@Composable
fun CodeSnippetCard(
    block: ExtractedCodeBlock,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CodeBlockBgDark,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeBlockHeaderDark)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            ) {
                Text(
                    text = block.language.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSpark,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = block.suggestedPath,
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.testTag("save_code_block_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = "Save code to project",
                        tint = CyanSpark,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("copy_code_block_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy code",
                        tint = DarkOnSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            SelectionContainer {
                Text(
                    text = block.code,
                    style = CodeTextStyle,
                    color = DarkOnSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp),
                )
            }
        }
    }
}
