package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.example.ui.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.Description
import com.example.ui.icons.outlined.Folder
import com.example.ui.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import com.example.ui.icons.outlined.OpenInNew
import com.example.ui.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import com.example.ui.icons.outlined.StarOutline
import com.example.ui.icons.outlined.Sync
import com.example.ui.icons.outlined.Visibility
import com.example.ui.icons.outlined.VisibilityOff
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.StudioProject
import com.example.data.model.UiDataState
import com.example.ui.components.AvatarActionButton
import com.example.ui.components.BeginnerFeedbackBanner
import com.example.ui.components.GitHubFeedbackAction
import com.example.ui.state.GitHubUiState
import com.example.ui.theme.CodeBlockBgDark
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.EmeraldSync
import com.example.ui.viewmodel.GitHubViewModel

@Composable
fun GitHubScreen(
    state: GitHubUiState,
    projects: List<StudioProject>,
    selectedProjectId: String?,
    projectFilesState: UiDataState<List<ProjectFile>>,
    initialModeTab: Int,
    userPhotoUrl: String?,
    userDisplayName: String?,
    gitHubViewModel: GitHubViewModel,
    onSelectProjectForPush: (String) -> Unit,
    onImportFileToBuild: (fileName: String, content: String) -> Unit,
    onOpenSettings: () -> Unit,
    isWorkflowPushing: Boolean = false,
    onPushWorkflow: (repo: GitHubRepo, branch: String) -> Unit = { _, _ -> },
    onOpenGitHubUpdates: () -> Unit = {},
    onLinkRepoToProject: (projectId: String, repoFullName: String, branch: String) -> Unit = { _, _, _ -> },
    onSwitchAllRepos: () -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var modeTab by remember(initialModeTab) { mutableIntStateOf(initialModeTab) } // 0 = Repos, 1 = Push, 2 = Secrets
    var inspectingRepo by remember { mutableStateOf(false) }
    var showCreateRepoDialog by remember { mutableStateOf(false) }
    var showReplaceTokenDialog by remember { mutableStateOf(false) }

    if (state.isConnected && inspectingRepo && state.selectedRepo != null) {
        BackHandler {
            if (state.previewFilePath != null) {
                gitHubViewModel.closePreviewFile()
            } else if (state.currentPath.isNotBlank()) {
                gitHubViewModel.navigateUpDirectory()
            } else {
                inspectingRepo = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (onOpenDrawer != null) 6.dp else 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        ) {
            if (onOpenDrawer != null) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("github_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Open navigation menu",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.github_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (state.isConnected) "Connected as @${state.user?.login.orEmpty()}"
                    else "Connect account to browse & push code",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.isConnected) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.isConnected) {
                IconButton(onClick = { showReplaceTokenDialog = true }) {
                    Icon(Icons.Outlined.Key, contentDescription = "Replace GitHub token & permissions")
                }
                IconButton(onClick = { gitHubViewModel.refreshRepositories() }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh repositories")
                }
                IconButton(
                    onClick = { gitHubViewModel.disconnect(); inspectingRepo = false },
                    modifier = Modifier.testTag("github_disconnect_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = stringResource(R.string.github_disconnect))
                }
            }
            AvatarActionButton(
                photoUrl = userPhotoUrl,
                displayName = userDisplayName,
                onClick = onOpenSettings,
            )
        }

        // Beginner-friendly Error / Success feedback cards
        state.errorMessage?.let { msg ->
            BeginnerFeedbackBanner(
                isError = true,
                rawMessage = msg,
                onAction = { action ->
                    when (action) {
                        GitHubFeedbackAction.FIX_TOKEN -> showReplaceTokenDialog = true
                        GitHubFeedbackAction.PICK_REPO -> modeTab = 0
                        GitHubFeedbackAction.RETRY -> gitHubViewModel.refreshRepositories()
                        GitHubFeedbackAction.OPEN_GITHUB_UPDATES -> onOpenGitHubUpdates()
                    }
                },
                onDismiss = gitHubViewModel::clearNotices,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        state.infoMessage?.let { msg ->
            BeginnerFeedbackBanner(
                isError = false,
                rawMessage = msg,
                onAction = { action ->
                    if (action == GitHubFeedbackAction.OPEN_GITHUB_UPDATES) onOpenGitHubUpdates()
                },
                onDismiss = gitHubViewModel::clearNotices,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (!state.isConnected) {
            GitHubConnectCard(
                isLoading = state.isCheckingConnection,
                onConnect = { token -> gitHubViewModel.connectWithToken(token) },
                modifier = Modifier.weight(1f),
            )
        } else {
            // Segmented Switch: Repos / Push / Secrets
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                SegmentedButton(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("github_tab_repos"),
                ) {
                    Text(stringResource(R.string.github_repos_tab))
                }
                SegmentedButton(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1; inspectingRepo = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("github_tab_push"),
                ) {
                    Text(stringResource(R.string.github_push_tab))
                }
                SegmentedButton(
                    selected = modeTab == 2,
                    onClick = { modeTab = 2; inspectingRepo = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("github_tab_secrets"),
                ) {
                    Text(stringResource(R.string.github_secrets_tab))
                }
            }

            if (modeTab == 2) {
                GitHubSecretsPanel(
                    state = state,
                    isWorkflowPushing = isWorkflowPushing,
                    onSelectRepo = gitHubViewModel::selectRepository,
                    onSelectBranch = gitHubViewModel::selectBranch,
                    onRefreshSecrets = gitHubViewModel::loadRepoSecrets,
                    onUploadSecret = gitHubViewModel::uploadRepoSecret,
                    onCommitFile = gitHubViewModel::pushDirectFile,
                    onPushWorkflow = onPushWorkflow,
                    onOpenReplaceToken = { showReplaceTokenDialog = true },
                    modifier = Modifier.weight(1f),
                )
            } else if (modeTab == 1) {
                GitHubPushPanel(
                    state = state,
                    projects = projects,
                    selectedProjectId = selectedProjectId,
                    projectFilesState = projectFilesState,
                    onSelectProject = onSelectProjectForPush,
                    onSelectRepo = gitHubViewModel::selectRepository,
                    onSelectBranch = gitHubViewModel::selectBranch,
                    onCommitAndPush = { projId, files, msg ->
                        gitHubViewModel.pushProjectFiles(projId, files, msg)
                    },
                    onCommitLargeFile = gitHubViewModel::pushBinaryFile,
                    onLinkRepoToProject = onLinkRepoToProject,
                    onOpenGitHubUpdates = onOpenGitHubUpdates,
                    modifier = Modifier.weight(1f),
                )
            } else if (inspectingRepo && state.selectedRepo != null) {
                RepoBrowserView(
                    repo = state.selectedRepo,
                    state = state,
                    onBack = {
                        if (state.previewFilePath != null) gitHubViewModel.closePreviewFile()
                        else if (state.currentPath.isNotBlank()) gitHubViewModel.navigateUpDirectory()
                        else inspectingRepo = false
                    },
                    onSelectBranch = gitHubViewModel::selectBranch,
                    onOpenDir = { path -> gitHubViewModel.browseDirectory(state.selectedRepo, path) },
                    onOpenFile = gitHubViewModel::previewFile,
                    onSyncToProjects = { gitHubViewModel.syncRepoToProject(state.selectedRepo, projects) },
                    onSendToBuild = onImportFileToBuild,
                    modifier = Modifier.weight(1f),
                )
            } else {
                ReposListView(
                    state = state,
                    linkedRepoNames = projects.mapNotNull { it.githubRepoFullName?.lowercase() }.toSet(),
                    onQueryChange = gitHubViewModel::updateRepoQuery,
                    onNewRepo = { showCreateRepoDialog = true },
                    onSwitchAll = onSwitchAllRepos,
                    onOpenRepo = { repo ->
                        gitHubViewModel.selectRepository(repo)
                        inspectingRepo = true
                    },
                    onSyncRepo = { repo ->
                        gitHubViewModel.syncRepoToProject(repo, projects)
                    },
                    onPushToRepo = { repo ->
                        gitHubViewModel.selectRepository(repo)
                        modeTab = 1
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showCreateRepoDialog) {
        CreateRepoDialog(
            isCreating = state.isCreatingRepo,
            onCreate = { name, desc, isPriv, autoInit ->
                gitHubViewModel.createRepository(name, desc, isPriv, autoInit) {
                    showCreateRepoDialog = false
                }
            },
            onDismiss = { showCreateRepoDialog = false },
        )
    }

    if (showReplaceTokenDialog) {
        ReplaceTokenDialog(
            isUpdating = state.isCheckingConnection,
            onReplace = { newToken ->
                gitHubViewModel.replaceToken(newToken) {
                    showReplaceTokenDialog = false
                }
            },
            onDismiss = { showReplaceTokenDialog = false },
        )
    }
}

@Composable
private fun GitHubConnectCard(
    isLoading: Boolean,
    onConnect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tokenText by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 480.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.github_connect_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "REST API v3 · Encrypted locally",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.github_connect_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = tokenText,
                    onValueChange = { tokenText = it },
                    label = { Text(stringResource(R.string.github_token_label)) },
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_token_input"),
                )
                Button(
                    onClick = { onConnect(tokenText) },
                    enabled = tokenText.isNotBlank() && !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("github_connect_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(stringResource(R.string.github_connect_button))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    val uriHandler = LocalUriHandler.current
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text("Recommended: 1-tap full permissions token", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("1. Tap below to open GitHub with repo + workflow scopes pre-selected (full sync, push, secrets & CI builds).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("2. Scroll down, click Generate token, copy it, and paste above.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("3. Encrypted locally with Android Keystore AES-256.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                uriHandler.openUri("https://github.com/settings/tokens/new?description=Studio%20Mobile&scopes=repo,workflow")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create GitHub Token (repo + workflow)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplaceTokenDialog(
    isUpdating: Boolean,
    onReplace: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var tokenInput by remember { mutableStateOf("") }
    var reveal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update GitHub Token & Permissions") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "To use Repos, Push, CI Workflows, and Actions Secrets without 403 errors, generate a Classic token with 'repo' + 'workflow' scopes (pre-checked below), or give a Fine-grained token Contents, Actions & Secrets Read/Write.",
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
                    Text("Open GitHub (Pre-filled Scopes)")
                }
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Paste new token") },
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
                onClick = { onReplace(tokenInput.trim()) },
                enabled = tokenInput.isNotBlank() && !isUpdating,
            ) {
                Text(if (isUpdating) "Verifying…" else "Save Token")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ReposListView(
    state: GitHubUiState,
    linkedRepoNames: Set<String>,
    onQueryChange: (String) -> Unit,
    onNewRepo: () -> Unit,
    onSwitchAll: () -> Unit,
    onOpenRepo: (GitHubRepo) -> Unit,
    onSyncRepo: (GitHubRepo) -> Unit,
    onPushToRepo: (GitHubRepo) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Connected user summary
        state.user?.let { user ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp),
                ) {
                    if (!user.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = user.login,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape),
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name?.takeIf { it.isNotBlank() } ?: user.login,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "@${user.login} · ${user.publicRepos} public repos",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onNewRepo,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("github_new_repo_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
        ) {
            OutlinedButton(
                onClick = onSwitchAll,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("github_switch_all_repos_button"),
            ) {
                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Switch All Apps to New Owner / Repo")
            }
        }

        OutlinedTextField(
            value = state.repoQuery,
            onValueChange = onQueryChange,
            placeholder = { Text("Filter repositories…") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )

        if (state.isLoadingRepos) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val filtered = state.repos.filter {
                state.repoQuery.isBlank() || it.fullName.contains(state.repoQuery, ignoreCase = true)
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filtered, key = { it.id }) { repo ->
                    val isLinked = repo.fullName.lowercase() in linkedRepoNames
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isLinked) EmeraldSync.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRepo(repo) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (repo.isPrivate) Icons.Outlined.Lock else Icons.Outlined.Public,
                                    contentDescription = if (repo.isPrivate) "Private" else "Public",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = repo.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isLinked) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EmeraldSync.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = "Linked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSync,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            if (!repo.description.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = repo.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "⎇ ${repo.defaultBranch}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                repo.language?.let { lang ->
                                    Text(lang, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(2.dp))
                                    Text(repo.stargazersCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = { onSyncRepo(repo) },
                                    enabled = !state.isSyncingProject,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isLinked) "Re-Sync" else "Sync to Projects", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(
                                    onClick = { onPushToRepo(repo) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Select & Push", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoBrowserView(
    repo: GitHubRepo,
    state: GitHubUiState,
    onBack: () -> Unit,
    onSelectBranch: (String) -> Unit,
    onOpenDir: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onSyncToProjects: () -> Unit,
    onSendToBuild: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(repo.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = state.previewFilePath ?: state.currentPath.ifBlank { "/" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.previewFilePath != null && state.previewFileContent != null) {
                TextButton(onClick = { onSendToBuild(state.previewFilePath, state.previewFileContent) }) {
                    Text("Ask AI")
                }
            } else {
                TextButton(
                    onClick = onSyncToProjects,
                    enabled = !state.isSyncingProject,
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (state.isSyncingProject) "Syncing…" else "Sync")
                }
            }
        }

        if (state.branches.isNotEmpty() && state.previewFilePath == null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                state.branches.forEach { branch ->
                    FilterChip(
                        selected = state.selectedBranch == branch.name,
                        onClick = { onSelectBranch(branch.name) },
                        label = { Text(branch.name) },
                    )
                }
            }
        }

        if (state.isLoadingContents) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.previewFileContent != null) {
            Surface(
                color = CodeBlockBgDark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = state.previewFileContent,
                        style = CodeTextStyle,
                        color = DarkOnSurface,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                    )
                }
            }
        } else if (state.contents.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("This directory is empty.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.contents, key = { it.path }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (item.type == "dir") onOpenDir(item.path)
                                else onOpenFile(item.path)
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Icon(
                                imageVector = if (item.type == "dir") Icons.Outlined.Folder else Icons.Outlined.Description,
                                contentDescription = null,
                                tint = if (item.type == "dir") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (item.type == "file" && item.size > 0) {
                                Text(
                                    text = "${item.size} B",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateRepoDialog(
    isCreating: Boolean,
    onCreate: (name: String, desc: String, isPrivate: Boolean, autoInit: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var autoInit by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.github_new_repo)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Repository name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Private repository", modifier = Modifier.weight(1f))
                    Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Initialize with README", modifier = Modifier.weight(1f))
                    Switch(checked = autoInit, onCheckedChange = { autoInit = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), desc.trim(), isPrivate, autoInit) },
                enabled = name.isNotBlank() && !isCreating,
            ) {
                Text(if (isCreating) "Creating…" else "Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
