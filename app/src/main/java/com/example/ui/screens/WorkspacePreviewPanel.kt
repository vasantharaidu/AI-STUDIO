package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.ExtractedCodeBlock
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.icons.outlined.Storage
import com.example.ui.icons.outlined.Visibility
import com.example.ui.theme.EmeraldSync

/**
 * Live Preview panel inside the Build workspace.
 * Shows a real sandboxed WebView whenever HTML/SVG exists in the active chat/project,
 * or a live Android/GitHub Actions APK status card otherwise.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WorkspacePreviewPanel(
    appName: String,
    htmlArtifact: ExtractedCodeBlock?,
    connectedRepoName: String?,
    connectedRepoBranch: String,
    isCiRunning: Boolean,
    onAskAiToBuildWebPreview: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenGitHub: () -> Unit,
    onBackToChat: () -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null,
    onOpenDatabase: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                if (onOpenDrawer != null) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("preview_drawer_button"),
                    ) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                    }
                } else {
                    IconButton(
                        onClick = onBackToChat,
                        modifier = Modifier.testTag("preview_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Chat")
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = EmeraldSync,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (htmlArtifact != null) {
                        "Preview · ${htmlArtifact.suggestedPath.substringAfterLast('/')}"
                    } else {
                        "Preview"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (onOpenDatabase != null) {
                    TextButton(
                        onClick = onOpenDatabase,
                        modifier = Modifier.testTag("preview_open_database_button"),
                    ) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Database")
                    }
                }
                TextButton(
                    onClick = onBackToChat,
                    modifier = Modifier.testTag("preview_back_to_chat_button"),
                ) {
                    Text("Chat")
                }
            }
        }

        if (htmlArtifact != null) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val url = request?.url?.toString().orEmpty()
                                return !url.startsWith("data:") && !url.startsWith("about:")
                            }
                        }
                        loadDataWithBaseURL(null, htmlArtifact.code, "text/html", "UTF-8", null)
                    }
                },
                update = { wv ->
                    if (wv.tag != htmlArtifact.code.hashCode()) {
                        wv.tag = htmlArtifact.code.hashCode()
                        wv.loadDataWithBaseURL(null, htmlArtifact.code, "text/html", "UTF-8", null)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("workspace_live_webview"),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        ) {
                            if (isCiRunning) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .size(28.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.RocketLaunch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(14.dp)
                                        .size(28.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isCiRunning) "Building $appName APK…" else "$appName Preview",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = when {
                                isCiRunning -> "GitHub Actions is compiling your Android APK right now. Track progress or install in App Updates."
                                !connectedRepoName.isNullOrBlank() -> "HTML/web apps preview live here instantly. Android apps linked to $connectedRepoName ($connectedRepoBranch) compile into installable APKs via GitHub Actions."
                                else -> "Generate a single-file HTML/web app in Chat for an instant interactive preview here, or connect a GitHub repo for Android APK builds."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onAskAiToBuildWebPreview,
                                modifier = Modifier.testTag("preview_generate_web_button"),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Build Live Demo")
                            }
                            OutlinedButton(
                                onClick = if (isCiRunning || !connectedRepoName.isNullOrBlank()) onOpenUpdates else onOpenGitHub,
                                modifier = Modifier.testTag("preview_secondary_button"),
                            ) {
                                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isCiRunning) "Track APK" else "GitHub")
                            }
                        }
                    }
                }
            }
        }
    }
}
