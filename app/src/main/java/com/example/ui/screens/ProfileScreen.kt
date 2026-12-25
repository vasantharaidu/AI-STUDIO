package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.core.ensureAppCheckDebugTokenGenerated
import com.example.core.getAppSigningSha1
import com.example.core.getAppSigningSha256
import com.example.core.getFirebaseAppId
import com.example.core.getFirebaseProjectId
import com.example.core.getStoredAppCheckDebugToken
import com.example.core.saveAppCheckDebugToken
import com.example.data.model.GeminiModelSpec
import com.example.data.model.UpdaterUiState
import com.example.ui.state.GitHubUiState
import com.example.ui.theme.AmberThink
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    user: FirebaseUser,
    themeMode: ThemeMode,
    defaultModelId: String,
    gitHubState: GitHubUiState,
    gitHubToken: String?,
    updaterState: UpdaterUiState,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectDefaultModel: (GeminiModelSpec) -> Unit,
    onSaveGitHubToken: (newToken: String, onDone: () -> Unit) -> Unit,
    onDisconnectGitHub: () -> Unit,
    onOpenGitHubTab: (subTab: Int) -> Unit,
    onOpenUpdatesTab: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    val firebaseProjectId = remember(context) { getFirebaseProjectId(context) }
    val firebaseAppId = remember(context) { getFirebaseAppId(context) }
    val appSha1 = remember(context) { getAppSigningSha1(context) }
    val appSha256 = remember(context) { getAppSigningSha256(context) }
    val firestoreDbId = remember(context) { safeStringRes(context, "firestore_database_id") }
    val recaptchaKey = remember(context) { safeStringRes(context, "recaptcha_site_key") }

    var appCheckDebugToken by remember(context) {
        mutableStateOf(if (BuildConfig.DEBUG) getStoredAppCheckDebugToken(context) else null)
    }
    var revealAppCheckToken by remember { mutableStateOf(true) }
    var revealRecaptcha by remember { mutableStateOf(false) }
    var revealGitHubToken by remember { mutableStateOf(false) }
    var customDebugTokenInput by remember { mutableStateOf("") }
    var debugTokenSavedMsg by remember { mutableStateOf<String?>(null) }
    var showGitHubTokenDialog by remember { mutableStateOf(false) }
    var copiedKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(BuildConfig.DEBUG, context) {
        if (BuildConfig.DEBUG && appCheckDebugToken.isNullOrBlank()) {
            ensureAppCheckDebugTokenGenerated(context) { generated ->
                if (!generated.isNullOrBlank()) appCheckDebugToken = generated
            }
        }
    }

    fun copyValue(key: String, label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        copiedKey = key
        onCopyFeedback("Copied $label")
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Profile & Connections") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
            ) {
                // 1. Account & Live Connection Status
                item {
                    ProfileCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (user.photoUrl != null) {
                                AsyncImage(
                                    model = user.photoUrl.toString(),
                                    contentDescription = user.displayName ?: "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                ) {
                                    Text(
                                        text = (user.displayName ?: user.email ?: "S").take(1).uppercase(),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName ?: "Studio Developer",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = user.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "App v${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StatusBadge(label = "Google Auth", connected = true)
                            StatusBadge(label = "Firestore", connected = !firestoreDbId.isNullOrBlank())
                            StatusBadge(label = "GitHub", connected = gitHubState.isConnected)
                            StatusBadge(label = "Gemini AI", connected = !firebaseAppId.isNullOrBlank())
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        TokenCopyRow(
                            label = "Firebase User UID",
                            value = user.uid,
                            copied = copiedKey == "uid",
                            onCopy = { copyValue("uid", "User UID", user.uid) },
                            testTag = "profile_copy_uid_button",
                        )
                    }
                }

                // 2. GitHub Connection & Token Vault
                item {
                    ProfileSectionHeader(
                        icon = Icons.Outlined.Code,
                        title = "GitHub Connection & Token",
                        subtitle = if (gitHubState.isConnected) {
                            "Connected as @${gitHubState.user?.login.orEmpty()}"
                        } else {
                            "Link a token to sync repos, push large files & secrets"
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    ProfileCard {
                        gitHubState.errorMessage?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                        if (gitHubState.isConnected) {
                            val tokenLabel = gitHubState.tokenDiagnostic?.tokenTypeLabel ?: "Encrypted locally"
                            val scopes = gitHubState.tokenDiagnostic?.oauthScopes.orEmpty()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                gitHubState.user?.avatarUrl?.takeIf { it.isNotBlank() }?.let { avatar ->
                                    AsyncImage(
                                        model = avatar,
                                        contentDescription = gitHubState.user.login,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "@${gitHubState.user?.login.orEmpty()}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = tokenLabel + if (scopes.isNotEmpty()) " · ${scopes.joinToString(", ")}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSync,
                                        maxLines = 2,
                                    )
                                }
                            }

                            if (!gitHubToken.isNullOrBlank()) {
                                TokenCopyRow(
                                    label = "Saved GitHub PAT (AES-256 Keystore)",
                                    value = if (revealGitHubToken) gitHubToken else maskSecret(gitHubToken),
                                    copied = copiedKey == "gh_pat",
                                    revealed = revealGitHubToken,
                                    onToggleReveal = { revealGitHubToken = !revealGitHubToken },
                                    onCopy = { copyValue("gh_pat", "GitHub Token", gitHubToken) },
                                    testTag = "profile_copy_github_token_button",
                                )
                            }

                            gitHubState.selectedRepo?.let { repo ->
                                TokenCopyRow(
                                    label = "Active Repository & Branch",
                                    value = "${repo.fullName} @ ${gitHubState.selectedBranch.ifBlank { repo.defaultBranch }}",
                                    copied = copiedKey == "gh_repo",
                                    onCopy = { copyValue("gh_repo", "Repo", "${repo.fullName}@${gitHubState.selectedBranch}") },
                                    testTag = "profile_copy_repo_button",
                                )
                            }

                            if (gitHubState.repoSecrets.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "CONFIGURED ACTIONS SECRETS (${gitHubState.repoSecrets.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        gitHubState.repoSecrets.forEach { secret ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = EmeraldSync.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = secret.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldSync,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(onClick = { onOpenGitHubTab(0) }) {
                                    Text("Repos")
                                }
                                OutlinedButton(onClick = { onOpenGitHubTab(1) }) {
                                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Push / 25 MB")
                                }
                                OutlinedButton(onClick = { onOpenGitHubTab(2) }) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Secrets")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = { showGitHubTokenDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_replace_github_token_button"),
                                ) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Update Token", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onDisconnectGitHub,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Disconnect", maxLines = 1)
                                }
                            }
                        } else {
                            Text(
                                text = "Not linked yet. Connect a Personal Access Token with 'repo' + 'workflow' scopes to enable direct commits, 25 MB file uploads, theme pack updates, and CI APK auto-updates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = { showGitHubTokenDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_link_github_button"),
                                ) {
                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Link Token")
                                }
                                OutlinedButton(
                                    onClick = {
                                        uriHandler.openUri("https://github.com/settings/tokens/new?description=Studio%20Mobile&scopes=repo,workflow")
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create PAT")
                                }
                            }
                        }
                    }
                }

                // 3. App Check & Gemini Debug Token
                item {
                    ProfileSectionHeader(
                        icon = Icons.Outlined.Security,
                        title = "App Check & Gemini Token",
                        subtitle = if (BuildConfig.DEBUG) "Debug attestation provider active" else "reCAPTCHA Enterprise active",
                    )
                    Spacer(Modifier.height(6.dp))
                    ProfileCard {
                        if (BuildConfig.DEBUG) {
                            val ciBundled = BuildConfig.CI_APPCHECK_DEBUG_TOKEN.isNotBlank()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (ciBundled) EmeraldSync.copy(alpha = 0.12f) else AmberThink.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (ciBundled) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = if (ciBundled) EmeraldSync else AmberThink,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (ciBundled) {
                                            "CI secret FIREBASE_APPCHECK_DEBUG_TOKEN is bundled in this APK."
                                        } else {
                                            "Standalone debug build: register the token below in Firebase Console → App Check → Apps → Manage debug tokens to avoid HTTP 403 errors."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            TokenCopyRow(
                                label = "This Device's App Check Debug Token",
                                value = when {
                                    appCheckDebugToken.isNullOrBlank() -> "Generating token…"
                                    revealAppCheckToken -> appCheckDebugToken.orEmpty()
                                    else -> maskSecret(appCheckDebugToken.orEmpty())
                                },
                                copied = copiedKey == "appcheck",
                                revealed = revealAppCheckToken,
                                onToggleReveal = { revealAppCheckToken = !revealAppCheckToken },
                                onCopy = appCheckDebugToken?.let { tok ->
                                    { copyValue("appcheck", "App Check Debug Token", tok) }
                                },
                                testTag = "profile_copy_appcheck_button",
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (!firebaseProjectId.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            uriHandler.openUri("https://console.firebase.google.com/project/$firebaseProjectId/appcheck/apps")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("profile_open_appcheck_console_button"),
                                    ) {
                                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("App Check", maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onOpenGitHubTab(2) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Push Secret", maxLines = 1)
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
                                    .testTag("profile_appcheck_override_input"),
                            )
                            Button(
                                onClick = {
                                    val cleaned = customDebugTokenInput.trim()
                                    if (saveAppCheckDebugToken(context, cleaned)) {
                                        appCheckDebugToken = cleaned
                                        customDebugTokenInput = ""
                                        debugTokenSavedMsg = "Saved! Close and reopen Studio Mobile for Gemini to apply this token."
                                    } else {
                                        debugTokenSavedMsg = "Could not save token. Check that it is not empty."
                                    }
                                },
                                enabled = customDebugTokenInput.trim().isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_save_appcheck_button"),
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
                        } else {
                            Text(
                                text = "This release build uses Firebase App Check with reCAPTCHA Enterprise automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // 4. Firebase & App Identity Details
                item {
                    ProfileSectionHeader(
                        icon = Icons.Outlined.Storage,
                        title = "Firebase & App Identity",
                        subtitle = "Copy these IDs when linking Firebase, OAuth, or CI builds",
                    )
                    Spacer(Modifier.height(6.dp))
                    ProfileCard {
                        TokenCopyRow(
                            label = "Firebase Project ID",
                            value = firebaseProjectId ?: "Not loaded",
                            copied = copiedKey == "proj_id",
                            onCopy = firebaseProjectId?.let { v -> { copyValue("proj_id", "Project ID", v) } },
                            testTag = "profile_copy_project_id_button",
                        )
                        TokenCopyRow(
                            label = "Firebase App ID",
                            value = firebaseAppId ?: "Not loaded",
                            copied = copiedKey == "app_id",
                            onCopy = firebaseAppId?.let { v -> { copyValue("app_id", "Firebase App ID", v) } },
                            testTag = "profile_copy_app_id_button",
                        )
                        TokenCopyRow(
                            label = "Android Package Name",
                            value = context.packageName,
                            copied = copiedKey == "pkg",
                            onCopy = { copyValue("pkg", "Package Name", context.packageName) },
                            testTag = "profile_copy_package_button",
                        )
                        TokenCopyRow(
                            label = "Firestore Database ID",
                            value = firestoreDbId ?: "Default",
                            copied = copiedKey == "db_id",
                            onCopy = firestoreDbId?.let { v -> { copyValue("db_id", "Database ID", v) } },
                            testTag = "profile_copy_db_id_button",
                        )
                        TokenCopyRow(
                            label = "App Signing SHA-1",
                            value = appSha1 ?: "Unavailable",
                            copied = copiedKey == "sha1",
                            onCopy = appSha1?.let { v -> { copyValue("sha1", "SHA-1", v) } },
                            testTag = "profile_copy_sha1_button",
                        )
                        TokenCopyRow(
                            label = "App Signing SHA-256",
                            value = appSha256 ?: "Unavailable",
                            copied = copiedKey == "sha256",
                            onCopy = appSha256?.let { v -> { copyValue("sha256", "SHA-256", v) } },
                            testTag = "profile_copy_sha256_button",
                        )
                        if (!recaptchaKey.isNullOrBlank()) {
                            TokenCopyRow(
                                label = "reCAPTCHA Enterprise Site Key",
                                value = if (revealRecaptcha) recaptchaKey else maskSecret(recaptchaKey),
                                copied = copiedKey == "recaptcha",
                                revealed = revealRecaptcha,
                                onToggleReveal = { revealRecaptcha = !revealRecaptcha },
                                onCopy = { copyValue("recaptcha", "reCAPTCHA Key", recaptchaKey) },
                                testTag = "profile_copy_recaptcha_button",
                            )
                        }
                        if (!firebaseProjectId.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = {
                                    uriHandler.openUri("https://console.firebase.google.com/project/$firebaseProjectId/settings/general")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Firebase Project Settings")
                            }
                        }
                    }
                }

                // 5. Auto-Update & CI Repo Status
                item {
                    ProfileSectionHeader(
                        icon = Icons.Outlined.SystemUpdate,
                        title = "Auto-Update & CI Releases",
                        subtitle = updaterState.repoFullName.ifBlank { "No release repo configured yet" },
                    )
                    Spacer(Modifier.height(6.dp))
                    ProfileCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Release Repo: ${updaterState.repoFullName.ifBlank { "Not set" }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Auto-push on save: ${if (updaterState.autoPushEnabled) "Enabled" else "Off"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = onOpenUpdatesTab) {
                                Text("Open Updates")
                            }
                        }
                    }
                }

                // 6. Preferences & Sign Out
                item {
                    ProfileSectionHeader(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Preferences",
                        subtitle = "Appearance & default Gemini model",
                    )
                    Spacer(Modifier.height(6.dp))
                    ProfileCard {
                        Text("Appearance", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    label = { Text(mode.label) },
                                )
                            }
                        }
                        Text("Default Gemini Model", style = MaterialTheme.typography.titleSmall)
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
                        OutlinedButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sign Out")
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showGitHubTokenDialog) {
        ProfileGitHubTokenDialog(
            isSaving = gitHubState.isCheckingConnection,
            onSave = { token ->
                onSaveGitHubToken(token) { showGitHubTokenDialog = false }
            },
            onDismiss = { showGitHubTokenDialog = false },
        )
    }
}

@Composable
private fun ProfileSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ProfileCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun StatusBadge(label: String, connected: Boolean) {
    val tint: Color = if (connected) EmeraldSync else AmberThink
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(tint),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
    }
}

@Composable
private fun TokenCopyRow(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: (() -> Unit)?,
    testTag: String,
    revealed: Boolean = true,
    onToggleReveal: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (copied) "$label · Copied!" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (copied) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onToggleReveal != null) {
                IconButton(onClick = onToggleReveal) {
                    Icon(
                        imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (revealed) "Hide value" else "Reveal value",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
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
}

@Composable
private fun ProfileGitHubTokenDialog(
    isSaving: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var tokenInput by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link or Update GitHub Token") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "For full Repos, Push, Large Files, Workflows & Secrets access, create a Classic PAT with 'repo' + 'workflow' scopes pre-selected below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        uriHandler.openUri("https://github.com/settings/tokens/new?description=Studio%20Mobile&scopes=repo,workflow")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open GitHub (repo + workflow)")
                }
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("GitHub Personal Access Token") },
                    placeholder = { Text("ghp_… or github_pat_…") },
                    singleLine = true,
                    visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { reveal = !reveal }) {
                            Icon(
                                imageVector = if (reveal) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (reveal) "Hide token" else "Show token",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(tokenInput.trim()) },
                enabled = tokenInput.isNotBlank() && !isSaving,
            ) {
                Text(if (isSaving) "Verifying…" else "Save Token")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun maskSecret(secret: String): String {
    if (secret.length <= 10) return "•".repeat(secret.length.coerceAtLeast(6))
    return "${secret.take(6)}••••••••${secret.takeLast(4)}"
}

private fun safeStringRes(context: android.content.Context, resName: String): String? {
    return try {
        val id = context.resources.getIdentifier(resName, "string", context.packageName)
        if (id != 0) context.getString(id).takeIf { it.isNotBlank() } else null
    } catch (_: Exception) {
        null
    }
}
