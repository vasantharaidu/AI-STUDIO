package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.icons.automirrored.outlined.Logout
import com.example.ui.icons.outlined.ContentCopy
import com.example.ui.icons.outlined.NewReleases
import com.example.ui.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.ensureAppCheckDebugTokenGenerated
import com.example.core.getAppSigningSha1
import com.example.core.getFirebaseAppId
import com.example.core.getFirebaseProjectId
import com.example.core.getStoredAppCheckDebugToken
import com.example.core.saveAppCheckDebugToken
import com.example.data.model.GeminiModelSpec
import com.example.ui.components.ChangelogStore
import com.example.ui.components.ShareAppSheet
import com.example.ui.components.WhatsNewChangelogSheet
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    user: FirebaseUser,
    themeMode: ThemeMode,
    defaultModelId: String,
    isGitHubConnected: Boolean,
    gitHubLogin: String?,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectDefaultModel: (GeminiModelSpec) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val firebaseAppId = remember(context) { getFirebaseAppId(context) }
    val firebaseProjectId = remember(context) { getFirebaseProjectId(context) }
    val appSha1 = remember(context) { getAppSigningSha1(context) }
    var appCheckDebugToken by remember(context) {
        mutableStateOf(if (BuildConfig.DEBUG) getStoredAppCheckDebugToken(context) else null)
    }
    var customDebugTokenInput by remember { mutableStateOf("") }
    var debugTokenSavedMsg by remember { mutableStateOf<String?>(null) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }
    val changelogStore = remember(context) { ChangelogStore(context) }
    var hasUnseenChangelog by remember { mutableStateOf(changelogStore.hasUnseenLatest()) }
    var showWhatsNew by remember { mutableStateOf(false) }
    var showShareApp by remember { mutableStateOf(false) }

    LaunchedEffect(BuildConfig.DEBUG, context) {
        if (BuildConfig.DEBUG && appCheckDebugToken.isNullOrBlank()) {
            ensureAppCheckDebugTokenGenerated(context) { generated ->
                if (!generated.isNullOrBlank()) {
                    appCheckDebugToken = generated
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (user.photoUrl != null) {
                    AsyncImage(
                        model = user.photoUrl.toString(),
                        contentDescription = user.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.displayName ?: "Studio User",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = user.email.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (isGitHubConnected) "GitHub: @${gitHubLogin.orEmpty()}" else "GitHub: Not connected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("Appearance", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        label = { Text(mode.label) },
                    )
                }
            }

            Text("Default Gemini Model", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GeminiModelSpec.AVAILABLE_MODELS.forEach { spec ->
                    FilterChip(
                        selected = defaultModelId == spec.modelId,
                        onClick = { onSelectDefaultModel(spec) },
                        label = { Text(spec.shortBadge) },
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (hasUnseenChangelog) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showWhatsNew = true }
                    .testTag("settings_whats_new_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NewReleases,
                        contentDescription = "What's New",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "What's New & Changelog",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · View release notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (hasUnseenChangelog) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = if (hasUnseenChangelog) "NEW" else "VIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasUnseenChangelog) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showShareApp = true }
                    .testTag("settings_share_app_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share App",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Share Application",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Send the APK file or latest download link",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text("App Diagnostics", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    DiagnosticCopyRow(
                        label = "Firebase App ID",
                        value = firebaseAppId ?: "Not loaded",
                        copied = copiedLabel == "app_id",
                        onCopy = firebaseAppId?.let { value ->
                            {
                                clipboard.setText(AnnotatedString(value))
                                copiedLabel = "app_id"
                            }
                        },
                        testTag = "copy_firebase_app_id_button",
                    )
                    DiagnosticCopyRow(
                        label = "App SHA-1",
                        value = appSha1 ?: "Unavailable",
                        copied = copiedLabel == "sha1",
                        onCopy = appSha1?.let { value ->
                            {
                                clipboard.setText(AnnotatedString(value))
                                copiedLabel = "sha1"
                            }
                        },
                        testTag = "copy_settings_sha1_button",
                    )
                    if (BuildConfig.DEBUG) {
                        DiagnosticCopyRow(
                            label = "App Check Debug Token",
                            value = appCheckDebugToken ?: "Generating token…",
                            copied = copiedLabel == "appcheck",
                            onCopy = appCheckDebugToken?.let { value ->
                                {
                                    clipboard.setText(AnnotatedString(value))
                                    copiedLabel = "appcheck"
                                }
                            },
                            testTag = "copy_appcheck_token_button",
                        )
                        if (BuildConfig.CI_APPCHECK_DEBUG_TOKEN.isNotBlank()) {
                            Text(
                                text = "CI secret FIREBASE_APPCHECK_DEBUG_TOKEN is bundled in this debug APK.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Text(
                                text = "Tip: Register this token once in Firebase Console → App Check → Apps → Manage debug tokens, and optionally save it as FIREBASE_APPCHECK_DEBUG_TOKEN in GitHub Secrets for auto-builds.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!firebaseProjectId.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    uriHandler.openUri("https://console.firebase.google.com/project/$firebaseProjectId/appcheck/apps")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_open_firebase_appcheck_button"),
                            ) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Firebase App Check")
                            }
                        }
                        OutlinedTextField(
                            value = customDebugTokenInput,
                            onValueChange = {
                                customDebugTokenInput = it
                                debugTokenSavedMsg = null
                            },
                            label = { Text("Override with registered debug token") },
                            placeholder = { Text("Paste UUID from Firebase Console") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_appcheck_token_input"),
                        )
                        OutlinedButton(
                            onClick = {
                                val cleaned = customDebugTokenInput.trim()
                                if (saveAppCheckDebugToken(context, cleaned)) {
                                    appCheckDebugToken = cleaned
                                    customDebugTokenInput = ""
                                    debugTokenSavedMsg = "Saved. Close and reopen the app for Gemini to use this token."
                                } else {
                                    debugTokenSavedMsg = "Could not save token. Check that it is not empty."
                                }
                            },
                            enabled = customDebugTokenInput.trim().isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_appcheck_token_button"),
                        ) {
                            Text("Save Debug Token")
                        }
                        debugTokenSavedMsg?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.settings_sign_out))
            }
        }
    }

    if (showWhatsNew) {
        WhatsNewChangelogSheet(
            onDismiss = {
                showWhatsNew = false
                hasUnseenChangelog = false
            },
        )
    }

    if (showShareApp) {
        ShareAppSheet(
            onDismiss = { showShareApp = false },
        )
    }
}

@Composable
private fun DiagnosticCopyRow(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: (() -> Unit)?,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (copied) "$label (Copied)" else label,
                style = MaterialTheme.typography.labelSmall,
                color = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onCopy != null) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag(testTag),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
