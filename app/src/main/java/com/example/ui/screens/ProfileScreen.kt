package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import com.example.ui.icons.automirrored.outlined.Logout
import com.example.ui.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import com.example.ui.icons.outlined.CloudUpload
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import com.example.ui.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Person
import com.example.ui.icons.outlined.Savings
import com.example.ui.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import com.example.ui.icons.outlined.Storage
import com.example.ui.icons.outlined.SystemUpdate
import com.example.ui.icons.outlined.Visibility
import com.example.ui.icons.outlined.VisibilityOff
import com.example.ui.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.core.ProjectIsolationConfig
import com.example.core.ensureAppCheckDebugTokenGenerated
import com.example.core.getAppSigningSha1
import com.example.core.getAppSigningSha256
import com.example.core.getFirebaseAppId
import com.example.core.getFirebaseProjectId
import com.example.core.getStoredAppCheckDebugToken
import com.example.core.saveAppCheckDebugToken
import com.example.data.model.GeminiModelSpec
import com.example.data.model.StudioProject
import com.example.data.model.UpdaterStatus
import com.example.data.model.UpdaterUiState
import com.example.ui.components.ShareAppSheet
import com.example.ui.state.GitHubUiState
import com.example.ui.theme.AmberThink
import com.example.ui.theme.EmeraldSync
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser

private enum class ProfileSectionTab(val shortLabel: String) {
    PROFILE("Profile"),
    GITHUB("GitHub"),
    FIRE_APP("Fire App"),
    DATABASES("Databases"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    user: FirebaseUser,
    themeMode: ThemeMode,
    defaultModelId: String,
    gitHubState: GitHubUiState,
    gitHubToken: String?,
    updaterState: UpdaterUiState,
    projects: List<StudioProject> = emptyList(),
    isolationConfigs: Map<String, ProjectIsolationConfig> = emptyMap(),
    hasBlazePlan: Boolean = false,
    tokenSaverEnabled: Boolean = true,
    hasUpdateBadge: Boolean = false,
    onToggleBlazePlan: (Boolean) -> Unit = {},
    onToggleTokenSaver: () -> Unit = {},
    onOpenDatabasesHub: () -> Unit = {},
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectDefaultModel: (GeminiModelSpec) -> Unit,
    onSaveGitHubToken: (newToken: String, onDone: () -> Unit) -> Unit,
    onDisconnectGitHub: () -> Unit,
    onOpenGitHubTab: (subTab: Int) -> Unit,
    onOpenUpdatesTab: () -> Unit,
    onOpenSwitchAllRepos: () -> Unit = {},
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

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var appCheckDebugToken by remember(context) {
        mutableStateOf(if (BuildConfig.DEBUG) getStoredAppCheckDebugToken(context) else null)
    }
    var revealAppCheckToken by remember { mutableStateOf(true) }
    var revealRecaptcha by remember { mutableStateOf(false) }
    var revealGitHubToken by remember { mutableStateOf(false) }
    var customDebugTokenInput by remember { mutableStateOf("") }
    var debugTokenSavedMsg by remember { mutableStateOf<String?>(null) }
    var showGitHubTokenDialog by remember { mutableStateOf(false) }
    var showShareApp by remember { mutableStateOf(false) }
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

    val activeTab = ProfileSectionTab.entries[selectedTabIndex]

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    ProfileSectionTab.entries.forEachIndexed { idx, tab ->
                        SegmentedButton(
                            selected = selectedTabIndex == idx,
                            onClick = { selectedTabIndex = idx },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = idx,
                                count = ProfileSectionTab.entries.size,
                            ),
                            label = {
                                if (tab == ProfileSectionTab.PROFILE && hasUpdateBadge) {
                                    BadgedBox(badge = { Badge() }) {
                                        Text(
                                            text = tab.shortLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = tab.shortLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                            modifier = Modifier.testTag("profile_section_${tab.name.lowercase()}"),
                        )
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                    },
                    label = "profile_section_transition",
                ) { section ->
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        when (section) {
                            ProfileSectionTab.PROFILE -> {
                                item {
                                    ProfileSectionHeader(
                                        icon = Icons.Outlined.Person,
                                        title = "1. Profile Info",
                                        subtitle = "Account, app updates & preferences",
                                    )
                                    Spacer(Modifier.height(6.dp))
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
                                            ProfileStatusBadge(label = "Google Auth", connected = true)
                                            ProfileStatusBadge(label = "Firestore", connected = !firestoreDbId.isNullOrBlank())
                                            ProfileStatusBadge(label = "GitHub", connected = gitHubState.isConnected)
                                            ProfileStatusBadge(label = "Gemini AI", connected = !firebaseAppId.isNullOrBlank())
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        ProfileCopyRow(
                                            label = "Firebase User UID",
                                            value = user.uid,
                                            copied = copiedKey == "uid",
                                            onCopy = { copyValue("uid", "User UID", user.uid) },
                                            testTag = "profile_copy_uid_button",
                                        )
                                    }
                                }

                                // App Updates neatly inside Profile & Connections
                                item {
                                    ProfileSectionHeader(
                                        icon = Icons.Outlined.SystemUpdate,
                                        title = "App Updates",
                                        subtitle = updaterStatusLabel(updaterState.status),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    ProfileCard {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Release Repo: ${updaterState.repoFullName.ifBlank { "Not configured" }}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "Auto-push on save: ${if (updaterState.autoPushEnabled) "Enabled" else "Off"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (hasUpdateBadge) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = EmeraldSync.copy(alpha = 0.16f),
                                                ) {
                                                    Text(
                                                        text = "NEW",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = EmeraldSync,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Button(
                                            onClick = onOpenUpdatesTab,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("profile_open_updates_button"),
                                        ) {
                                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (hasUpdateBadge) "Review & Install Update" else "Open App Updates")
                                        }
                                        OutlinedButton(
                                            onClick = { showShareApp = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("profile_share_app_button"),
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Share App (APK or Link)")
                                        }
                                    }
                                }

                                // Preferences, Plan & Smart Token Saver
                                item {
                                    ProfileSectionHeader(
                                        icon = Icons.Outlined.AutoAwesome,
                                        title = "Preferences & Plan",
                                        subtitle = "Theme, token saver, Free vs Blaze & default model",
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

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Savings,
                                                contentDescription = null,
                                                tint = if (tokenSaverEnabled) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Smart Token Saver", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "Trims duplicate prompts & keeps replies crisp",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Switch(
                                                checked = tokenSaverEnabled,
                                                onCheckedChange = { onToggleTokenSaver() },
                                                modifier = Modifier.testTag("profile_token_saver_switch"),
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (hasBlazePlan) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (hasBlazePlan) "Blaze Plan Unlocked" else "Free (Spark) Plan",
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                Text(
                                                    text = if (hasBlazePlan) {
                                                        "Shows Nano Banana image models too"
                                                    } else {
                                                        "Shows only free Gemini text & coding models"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Switch(
                                                checked = hasBlazePlan,
                                                onCheckedChange = onToggleBlazePlan,
                                                modifier = Modifier.testTag("profile_blaze_plan_switch"),
                                            )
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        Text("Default Gemini Model", style = MaterialTheme.typography.titleSmall)
                                        val visibleModels = remember(hasBlazePlan) {
                                            if (hasBlazePlan) {
                                                GeminiModelSpec.AVAILABLE_MODELS
                                            } else {
                                                GeminiModelSpec.AVAILABLE_MODELS.filterNot { it.requiresBlaze }
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            visibleModels.forEach { spec ->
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

                                item {
                                    ProfileFeedbackCard(
                                        targetRepoFullName = updaterState.repoFullName.ifBlank {
                                            gitHubState.selectedRepo?.fullName.orEmpty()
                                        },
                                        gitHubToken = gitHubToken,
                                        onCopy = ::copyValue,
                                        onFeedback = onCopyFeedback,
                                    )
                                }
                            }

                            ProfileSectionTab.GITHUB -> {
                                item {
                                    ProfileSectionHeader(
                                        icon = Icons.Outlined.Code,
                                        title = "2. GitHub",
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
                                                ProfileCopyRow(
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
                                                ProfileCopyRow(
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
                                                OutlinedButton(
                                                    onClick = { onOpenGitHubTab(0) },
                                                    modifier = Modifier.height(48.dp),
                                                ) {
                                                    Text("Repos")
                                                }
                                                OutlinedButton(
                                                    onClick = { onOpenGitHubTab(1) },
                                                    modifier = Modifier.height(48.dp),
                                                ) {
                                                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Push / 25 MB")
                                                }
                                                OutlinedButton(
                                                    onClick = { onOpenGitHubTab(2) },
                                                    modifier = Modifier.height(48.dp),
                                                ) {
                                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Secrets")
                                                }
                                                OutlinedButton(
                                                    onClick = onOpenSwitchAllRepos,
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("profile_switch_all_repos_button"),
                                                ) {
                                                    Text("Switch All")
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
                                                        .height(48.dp)
                                                        .testTag("profile_replace_github_token_button"),
                                                ) {
                                                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Update Token", maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = onDisconnectGitHub,
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp),
                                                ) {
                                                    Text("Disconnect", maxLines = 1)
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = "Not linked yet. Connect a Personal Access Token with 'repo' + 'workflow' scopes for direct commits, 25 MB uploads, theme pack updates, and CI APK auto-updates.",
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
                                                        .height(48.dp)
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
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp),
                                                ) {
                                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Create PAT")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            ProfileSectionTab.FIRE_APP -> {
                                item {
                                    ProfileSectionHeader(
                                        icon = Icons.Outlined.Security,
                                        title = "3. Fire App — App Check & Gemini",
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

                                            ProfileCopyRow(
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

                                item {
                                    ProfileSectionHeader(
                                        icon = Icons.Outlined.Storage,
                                        title = "Firebase & App Identity",
                                        subtitle = "Copy these IDs when linking Firebase, OAuth, or CI builds",
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    ProfileCard {
                                        ProfileCopyRow(
                                            label = "Firebase Project ID",
                                            value = firebaseProjectId ?: "Not loaded",
                                            copied = copiedKey == "proj_id",
                                            onCopy = firebaseProjectId?.let { v -> { copyValue("proj_id", "Project ID", v) } },
                                            testTag = "profile_copy_project_id_button",
                                        )
                                        ProfileCopyRow(
                                            label = "Firebase App ID",
                                            value = firebaseAppId ?: "Not loaded",
                                            copied = copiedKey == "app_id",
                                            onCopy = firebaseAppId?.let { v -> { copyValue("app_id", "Firebase App ID", v) } },
                                            testTag = "profile_copy_app_id_button",
                                        )
                                        ProfileCopyRow(
                                            label = "Android Package Name",
                                            value = context.packageName,
                                            copied = copiedKey == "pkg",
                                            onCopy = { copyValue("pkg", "Package Name", context.packageName) },
                                            testTag = "profile_copy_package_button",
                                        )
                                        ProfileCopyRow(
                                            label = "Firestore Database ID",
                                            value = firestoreDbId ?: "Default",
                                            copied = copiedKey == "db_id",
                                            onCopy = firestoreDbId?.let { v -> { copyValue("db_id", "Database ID", v) } },
                                            testTag = "profile_copy_db_id_button",
                                        )
                                        ProfileCopyRow(
                                            label = "App Signing SHA-1",
                                            value = appSha1 ?: "Unavailable",
                                            copied = copiedKey == "sha1",
                                            onCopy = appSha1?.let { v -> { copyValue("sha1", "SHA-1", v) } },
                                            testTag = "profile_copy_sha1_button",
                                        )
                                        ProfileCopyRow(
                                            label = "App Signing SHA-256",
                                            value = appSha256 ?: "Unavailable",
                                            copied = copiedKey == "sha256",
                                            onCopy = appSha256?.let { v -> { copyValue("sha256", "SHA-256", v) } },
                                            testTag = "profile_copy_sha256_button",
                                        )
                                        if (!recaptchaKey.isNullOrBlank()) {
                                            ProfileCopyRow(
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
                            }

                            ProfileSectionTab.DATABASES -> {
                                item {
                                    ProfileDatabasesTabContent(
                                        userId = user.uid,
                                        projects = projects,
                                        isolationConfigs = isolationConfigs,
                                        copiedKey = copiedKey,
                                        onCopy = ::copyValue,
                                        onFeedback = onCopyFeedback,
                                        onOpenDatabasesHub = onOpenDatabasesHub,
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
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

    if (showShareApp) {
        ShareAppSheet(
            repoFullName = updaterState.repoFullName,
            onDismiss = { showShareApp = false },
        )
    }
}

private fun updaterStatusLabel(status: UpdaterStatus): String = when (status) {
    UpdaterStatus.Idle -> "Tap to check for new APK releases"
    UpdaterStatus.Checking -> "Checking GitHub Releases…"
    is UpdaterStatus.UpToDate -> "Up to date${status.latestTag?.let { " ($it)" }.orEmpty()}"
    is UpdaterStatus.UpdateAvailable -> "Update available: ${status.release.tagName}"
    is UpdaterStatus.Downloading -> "Downloading ${(status.progress * 100).toInt()}%"
    is UpdaterStatus.ReadyToInstall -> "Ready to install ${status.release.tagName}"
    is UpdaterStatus.Error -> "Check failed — tap to retry"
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
