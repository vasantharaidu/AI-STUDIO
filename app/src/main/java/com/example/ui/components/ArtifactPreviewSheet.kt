package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ExtractedCodeBlock
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.ContentCopy
import com.example.ui.icons.outlined.FolderOpen
import com.example.ui.icons.outlined.Visibility

/**
 * Claude-style interactive Artifact viewer with live sandboxed HTML/SVG preview
 * and clean syntax-ready source code inspection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtifactPreviewSheet(
    title: String,
    blocks: List<ExtractedCodeBlock>,
    initialIndex: Int = 0,
    onCopy: (String) -> Unit,
    onShare: (String, String) -> Unit,
    onSaveToProject: (ExtractedCodeBlock) -> Unit,
    onSaveAll: (List<ExtractedCodeBlock>) -> Unit,
    onDismiss: () -> Unit,
) {
    if (blocks.isEmpty()) {
        onDismiss()
        return
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIdx by remember(blocks) { mutableIntStateOf(initialIndex.coerceIn(0, blocks.lastIndex)) }
    val activeBlock = blocks[selectedIdx]
    val previewHtml = remember(activeBlock, blocks) { buildPreviewableHtml(activeBlock, blocks) }
    var showPreviewTab by remember(selectedIdx, previewHtml != null) { mutableStateOf(previewHtml != null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(640.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = if (previewHtml != null) Icons.Outlined.Visibility else Icons.Outlined.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { activeBlock.suggestedPath.substringAfterLast('/') },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (blocks.size > 1) "${blocks.size} files · ${activeBlock.language.uppercase()}" else activeBlock.language.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { onCopy(activeBlock.code) },
                    modifier = Modifier.testTag("artifact_copy_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy artifact code")
                }
                IconButton(
                    onClick = { onShare(activeBlock.suggestedPath.substringAfterLast('/'), activeBlock.code) },
                    modifier = Modifier.testTag("artifact_share_button"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share artifact")
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("artifact_close_button"),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close artifact")
                }
            }

            if (blocks.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    itemsIndexed(blocks) { idx, block ->
                        FilterChip(
                            selected = idx == selectedIdx,
                            onClick = { selectedIdx = idx },
                            label = {
                                Text(
                                    text = block.suggestedPath.substringAfterLast('/'),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            modifier = Modifier.testTag("artifact_file_chip_$idx"),
                        )
                    }
                }
            }

            if (previewHtml != null) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    SegmentedButton(
                        selected = showPreviewTab,
                        onClick = { showPreviewTab = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("artifact_tab_preview"),
                    ) { Text("Preview") }
                    SegmentedButton(
                        selected = !showPreviewTab,
                        onClick = { showPreviewTab = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("artifact_tab_code"),
                    ) { Text("Code") }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Main Canvas: Safe Sandboxed WebView Preview or Monospace Code View
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                if (showPreviewTab && previewHtml != null) {
                    SandboxedHtmlPreview(
                        html = previewHtml,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = activeBlock.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Footer Actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                OutlinedButton(
                    onClick = { onCopy(activeBlock.code) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("artifact_footer_copy_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy", maxLines = 1)
                }
                Button(
                    onClick = {
                        if (blocks.size > 1) onSaveAll(blocks) else onSaveToProject(activeBlock)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("artifact_footer_save_button"),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (blocks.size > 1) "Save All (${blocks.size})" else "Save File",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun buildPreviewableHtml(
    activeBlock: ExtractedCodeBlock,
    allBlocks: List<ExtractedCodeBlock>,
): String? {
    val lang = activeBlock.language.lowercase()
    val path = activeBlock.suggestedPath.lowercase()
    return when {
        lang == "html" || path.endsWith(".html") || path.endsWith(".htm") -> {
            val css = allBlocks
                .filter { it.language.lowercase() == "css" || it.suggestedPath.lowercase().endsWith(".css") }
                .joinToString("\n") { it.code }
            val js = allBlocks
                .filter { it.language.lowercase() in setOf("js", "javascript") || it.suggestedPath.lowercase().endsWith(".js") }
                .joinToString("\n") { it.code }
            val base = activeBlock.code
            val isFullDoc = base.contains("<html", ignoreCase = true) || base.contains("<!doctype", ignoreCase = true)
            if (isFullDoc) {
                base
            } else {
                """
                <!DOCTYPE html>
                <html>
                <head>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <style>body{font-family:system-ui,sans-serif;padding:14px;margin:0;background:#fff;color:#111}$css</style>
                </head>
                <body>
                  $base
                  ${if (js.isNotBlank()) "<script>$js</script>" else ""}
                </body>
                </html>
                """.trimIndent()
            }
        }
        lang == "svg" || path.endsWith(".svg") || activeBlock.code.trimStart().startsWith("<svg", ignoreCase = true) -> {
            """
            <!DOCTYPE html>
            <html>
            <head><meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>body{margin:0;display:flex;align-items:center;justify-content:center;min-height:100vh;background:#f7f8fa;padding:16px}svg{max-width:100%;height:auto}</style></head>
            <body>${activeBlock.code}</body>
            </html>
            """.trimIndent()
        }
        else -> null
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedHtmlPreview(
    html: String,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        // Block external navigation inside the sandboxed preview.
                        return true
                    }
                }
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            val currentTag = webView.tag as? String
            if (currentTag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        modifier = modifier,
    )
}
