package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.getAppSigningSha1
import com.example.core.getStoredAppCheckDebugToken
import com.example.data.model.GitHubRepo
import com.example.ui.state.GitHubUiState
import com.example.ui.theme.AmberThink
import com.example.ui.theme.EmeraldSync
import java.nio.charset.StandardCharsets

private const val MAX_PICKED_FILE_BYTES = 25 * 1024 * 1024
private const val GITHUB_SECRET_MAX_BYTES = 48 * 1024

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubSecretsPanel(
    state: GitHubUiState,
    isWorkflowPushing: Boolean,
    onSelectRepo: (GitHubRepo) -> Unit,
    onSelectBranch: (String) -> Unit,
    onRefreshSecrets: () -> Unit,
    onUploadSecret: (name: String, value: String, onDone: () -> Unit) -> Unit,
    onCommitFile: (path: String, content: String, message: String, onDone: () -> Unit) -> Unit,
    onPushWorkflow: (repo: GitHubRepo, branch: String) -> Unit,
    onOpenReplaceToken: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    var googleServicesJson by remember { mutableStateOf("") }
    var googleServicesWarning by remember { mutableStateOf<String?>(null) }

    var keystoreBase64 by remember { mutableStateOf("") }
    var keystoreSourceLabel by remember { mutableStateOf<String?>(null) }

    var customSecretName by remember { mutableStateOf("FIREBASE_APPCHECK_DEBUG_TOKEN") }
    var customSecretValue by remember { mutableStateOf("") }
    var revealCustomValue by remember { mutableStateOf(false) }
    var repoFilter by remember { mutableStateOf("") }

    val appSha1 = remember(context) { getAppSigningSha1(context) }
    val deviceAppCheckToken = remember(context) {
        if (BuildConfig.DEBUG) getStoredAppCheckDebugToken(context) else null
    }
    var shaCopied by remember { mutableStateOf(false) }

    val jsonPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = readTextFromUri(context, uri)
            if (text != null) {
                googleServicesJson = text
                googleServicesWarning = validateGoogleServicesJson(text, context.packageName)
            } else {
                googleServicesWarning = "Could not read selected file (max 25 MB)."
            }
        }
    }

    val keystorePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val bytes = readBytesFromUri(context, uri)
            if (bytes != null) {
                val asText = runCatching {
                    String(bytes, StandardCharsets.UTF_8).trim()
                }.getOrDefault("")
                val looksLikeBase64Text = asText.isNotEmpty() &&
                    asText.all { it.isLetterOrDigit() || it in "+/=\r\n\t " } &&
                    asText.replace(Regex("\\s+"), "").length >= 64
                if (looksLikeBase64Text) {
                    keystoreBase64 = asText.replace(Regex("\\s+"), "")
                    keystoreSourceLabel = "Loaded base64 text file"
                } else {
                    keystoreBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    keystoreSourceLabel = "Encoded binary keystore (${bytes.size} bytes)"
                }
            } else {
                keystoreSourceLabel = "Could not read keystore file (max 25 MB)."
            }
        }
    }

    LaunchedEffect(state.selectedRepo?.fullName) {
        if (state.selectedRepo != null) {
            onRefreshSecrets()
        }
    }

    val selectedRepo = state.selectedRepo
    val secretNames = state.repoSecrets.map { it.name }.toSet()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Repo & Branch Selector
        item {
            Text(
                text = "Target Repository",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            if (state.repos.isEmpty()) {
                Text(
                    text = "No repositories loaded yet. Refresh or create one in the Repos tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                OutlinedTextField(
                    value = repoFilter,
                    onValueChange = { repoFilter = it },
                    placeholder = { Text("Search ${state.repos.size} repos / apps…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                val matchingRepos = state.repos.filter {
                    repoFilter.isBlank() || it.fullName.contains(repoFilter, ignoreCase = true)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    matchingRepos.forEach { repo ->
                        FilterChip(
                            selected = selectedRepo?.fullName == repo.fullName,
                            onClick = { onSelectRepo(repo) },
                            label = { Text(repo.name, maxLines = 1) },
                        )
                    }
                }
                if (selectedRepo != null) {
                    Spacer(Modifier.height(6.dp))
                    val branchOptions = if (state.branches.isNotEmpty()) {
                        state.branches.map { it.name }
                    } else {
                        listOf(selectedRepo.defaultBranch)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        branchOptions.forEach { branch ->
                            FilterChip(
                                selected = state.selectedBranch == branch,
                                onClick = { onSelectBranch(branch) },
                                label = { Text("⎇ $branch") },
                            )
                        }
                    }
                }
            }
        }

        // Active Secrets Status
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Actions Secrets (${state.repoSecrets.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onRefreshSecrets,
                            enabled = selectedRepo != null && !state.isLoadingSecrets,
                            modifier = Modifier.testTag("refresh_secrets_button"),
                        ) {
                            if (state.isLoadingSecrets) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh Actions secrets",
                                )
                            }
                        }
                    }
                    if (state.secretsNotice != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberThink.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AmberThink.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = state.secretsNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Detected: ${state.tokenDiagnostic?.tokenTypeLabel ?: "GitHub Token"}" +
                                        (state.tokenDiagnostic?.oauthScopes?.takeIf { it.isNotEmpty() }?.let { " · Scopes: ${it.joinToString(", ")}" } ?: "") +
                                        "\nNote: GitHub itself controls permissions per token. Use a Classic token with 'repo' + 'workflow' (fastest), or enable Contents, Actions & Secrets (Read/Write) on your Fine-grained token. You can still use 'Commit File' below right now.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Button(
                                        onClick = {
                                            uriHandler.openUri("https://github.com/settings/tokens/new?description=Studio%20Mobile&scopes=repo,workflow")
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Fix Token", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenReplaceToken,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Paste New", maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else if (state.repoSecrets.isEmpty()) {
                        Text(
                            text = "No Actions secrets found for this repository yet. Values are encrypted on-device before upload.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.repoSecrets.forEach { secret ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSync,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = secret.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Token: ${state.tokenDiagnostic?.tokenTypeLabel ?: "Connected"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onOpenReplaceToken) {
                            Text("Replace Token")
                        }
                    }
                }
            }
        }

        // Card 1: google-services.json (Commit file or Encrypt as Secret)
        item {
            SecretSectionCard(
                title = "google-services.json",
                subtitle = if ("GOOGLE_SERVICES_JSON" in secretNames) {
                    "Secret already configured · pick or paste to update"
                } else {
                    "Required for Firebase & Google Sign-In in CI builds"
                },
                isConfigured = "GOOGLE_SERVICES_JSON" in secretNames,
            ) {
                OutlinedButton(
                    onClick = { jsonPickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_google_services_button"),
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick google-services.json")
                }
                OutlinedTextField(
                    value = googleServicesJson,
                    onValueChange = {
                        googleServicesJson = it
                        googleServicesWarning = if (it.isBlank()) null else validateGoogleServicesJson(it, context.packageName)
                    },
                    label = { Text("Paste google-services.json") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_services_json_input"),
                )
                googleServicesWarning?.let { warn ->
                    Text(
                        text = warn,
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberThink,
                    )
                }
                val fileBytes = googleServicesJson.toByteArray(StandardCharsets.UTF_8).size
                if (fileBytes > GITHUB_SECRET_MAX_BYTES) {
                    Text(
                        text = "Note: File is ${fileBytes / 1024} KB. GitHub Actions Secrets cap at 48 KB, so use Commit File (supports up to 25 MB).",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberThink,
                    )
                }
                val validJson = googleServicesJson.contains("\"project_info\"")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = {
                            onUploadSecret("GOOGLE_SERVICES_JSON", googleServicesJson.trim()) {
                                googleServicesJson = ""
                                googleServicesWarning = null
                            }
                        },
                        enabled = selectedRepo != null && validJson && !state.isUploadingSecret,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_google_services_secret_button"),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Secret", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            onCommitFile(
                                "app/google-services.json",
                                googleServicesJson.trim(),
                                "chore: add app/google-services.json from Studio Mobile",
                            ) {
                                googleServicesJson = ""
                                googleServicesWarning = null
                            }
                        },
                        enabled = selectedRepo != null && validJson && !state.isPushingFile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("commit_google_services_file_button"),
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Commit File", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Card 2: DEBUG_KEYSTORE_BASE64
        item {
            SecretSectionCard(
                title = "DEBUG_KEYSTORE_BASE64",
                subtitle = if ("DEBUG_KEYSTORE_BASE64" in secretNames) {
                    "Secret already configured · pick or paste to replace"
                } else {
                    "Keeps APK signing SHA-1 identical across CI updates"
                },
                isConfigured = "DEBUG_KEYSTORE_BASE64" in secretNames,
            ) {
                if (!appSha1.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "This APK SHA-1: $appSha1",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(appSha1))
                                shaCopied = true
                            },
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (shaCopied) "Copied" else "Copy")
                        }
                    }
                }
                OutlinedButton(
                    onClick = { keystorePickerLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_keystore_button"),
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick debug.keystore or .base64")
                }
                keystoreSourceLabel?.let { lbl ->
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSync,
                    )
                }
                OutlinedTextField(
                    value = keystoreBase64,
                    onValueChange = { keystoreBase64 = it },
                    label = { Text("Paste debug.keystore.base64") },
                    minLines = 2,
                    maxLines = 4,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keystore_base64_input"),
                )
                Button(
                    onClick = {
                        val cleaned = keystoreBase64.replace(Regex("\\s+"), "")
                        onUploadSecret("DEBUG_KEYSTORE_BASE64", cleaned) {
                            keystoreBase64 = ""
                            keystoreSourceLabel = null
                        }
                    },
                    enabled = selectedRepo != null && keystoreBase64.trim().isNotEmpty() && !state.isUploadingSecret,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_keystore_secret_button"),
                ) {
                    if (state.isUploadingSecret) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Encrypting & uploading…")
                    } else {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Encrypt & Save DEBUG_KEYSTORE_BASE64")
                    }
                }
            }
        }

        // Card 3: Custom Secret / App Check Token
        item {
            SecretSectionCard(
                title = "Custom Actions Secret",
                subtitle = "FIREBASE_APPCHECK_DEBUG_TOKEN is bundled into GitHub debug APKs automatically once you push the latest workflow",
                isConfigured = customSecretName.trim().uppercase() in secretNames,
            ) {
                OutlinedTextField(
                    value = customSecretName,
                    onValueChange = { customSecretName = it.uppercase() },
                    label = { Text("Secret name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_secret_name_input"),
                )
                if (!deviceAppCheckToken.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            customSecretName = "FIREBASE_APPCHECK_DEBUG_TOKEN"
                            customSecretValue = deviceAppCheckToken
                        },
                        modifier = Modifier.testTag("fill_device_appcheck_token_button"),
                    ) {
                        Text("Fill this device's App Check debug token")
                    }
                }
                OutlinedTextField(
                    value = customSecretValue,
                    onValueChange = { customSecretValue = it },
                    label = { Text("Secret value") },
                    singleLine = true,
                    visualTransformation = if (revealCustomValue) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealCustomValue = !revealCustomValue }) {
                            Icon(
                                imageVector = if (revealCustomValue) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (revealCustomValue) "Hide value" else "Show value",
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_secret_value_input"),
                )
                Button(
                    onClick = {
                        onUploadSecret(customSecretName, customSecretValue.trim()) {
                            customSecretValue = ""
                        }
                    },
                    enabled = selectedRepo != null &&
                        customSecretName.trim().isNotEmpty() &&
                        customSecretValue.trim().isNotEmpty() &&
                        !state.isUploadingSecret,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_custom_secret_button"),
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Encrypt & Push Secret")
                }
            }
        }

        // Card 4: Push CI Workflow Directly
        item {
            SecretSectionCard(
                title = "Auto-Build Workflow",
                subtitle = "Commits the latest .github/workflows/android-release.yml (includes FIREBASE_APPCHECK_DEBUG_TOKEN injection)",
                isConfigured = false,
            ) {
                Button(
                    onClick = {
                        if (selectedRepo != null) {
                            onPushWorkflow(selectedRepo, state.selectedBranch)
                        }
                    },
                    enabled = selectedRepo != null && !isWorkflowPushing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("push_ci_workflow_button"),
                ) {
                    if (isWorkflowPushing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Pushing workflow…")
                    } else {
                        Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Push Auto-Release Workflow")
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretSectionCard(
    title: String,
    subtitle: String,
    isConfigured: Boolean,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (isConfigured) EmeraldSync.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isConfigured) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isConfigured) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Configured",
                        tint = EmeraldSync,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            content()
        }
    }
}

private fun validateGoogleServicesJson(text: String, packageName: String): String? {
    if (!text.contains("\"project_info\"")) {
        return "Missing \"project_info\" — this does not look like a valid google-services.json."
    }
    if (!text.contains(packageName)) {
        return "Warning: package \"$packageName\" was not found inside this JSON."
    }
    return null
}

private fun readBytesFromUri(context: Context, uri: Uri): ByteArray? {
    return try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            if (bytes.size > MAX_PICKED_FILE_BYTES) null else bytes
        }
    } catch (_: Exception) {
        null
    }
}

private fun readTextFromUri(context: Context, uri: Uri): String? {
    val bytes = readBytesFromUri(context, uri) ?: return null
    return String(bytes, StandardCharsets.UTF_8)
}
