package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.CloudUpload
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import com.example.ui.icons.outlined.Description
import com.example.ui.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import com.example.ui.icons.outlined.Shield
import com.example.ui.icons.outlined.Storage
import com.example.ui.icons.outlined.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppDatabaseMode
import com.example.core.ProjectIsolationConfig
import com.example.core.ProjectIsolationStore
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.ProjectStack
import com.example.data.model.StudioProject
import com.example.data.model.UiDataState
import com.example.ui.components.AvatarActionButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.EmeraldSync

@Composable
fun ProjectsScreen(
    projectsState: UiDataState<List<StudioProject>>,
    selectedProjectId: String?,
    projectFilesState: UiDataState<List<ProjectFile>>,
    isolationConfigs: Map<String, ProjectIsolationConfig> = emptyMap(),
    userPhotoUrl: String?,
    userDisplayName: String?,
    onSelectProject: (String?) -> Unit,
    onCreateProject: (name: String, desc: String, stack: ProjectStack, dbMode: AppDatabaseMode, dbNamespace: String, customHost: String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onSaveFile: (projectId: String, fileId: String?, path: String, lang: String, content: String) -> Unit,
    onDeleteFile: (projectId: String, fileId: String) -> Unit,
    onSendFileToBuild: (fileName: String, content: String) -> Unit,
    onOpenInBuildCoach: (projectId: String) -> Unit = {},
    onOpenGitHubPush: (projectId: String) -> Unit,
    onOpenGitHubRepos: () -> Unit = {},
    connectedRepos: List<GitHubRepo> = emptyList(),
    onUpdateProjectRepo: (projectId: String, repoFullName: String, branch: String) -> Unit = { _, _, _ -> },
    onOpenSwitchAllRepos: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenDrawer: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val projects = (projectsState as? UiDataState.Success)?.data.orEmpty()
    val activeProject = projects.firstOrNull { it.id == selectedProjectId }
    var repoPickerProject by remember { mutableStateOf<StudioProject?>(null) }

    if (activeProject != null) {
        BackHandler { onSelectProject(null) }
        ProjectDetailView(
            project = activeProject,
            isolationConfig = isolationConfigs[activeProject.id],
            filesState = projectFilesState,
            onBack = { onSelectProject(null) },
            onSaveFile = { id, path, lang, content ->
                onSaveFile(activeProject.id, id, path, lang, content)
            },
            onDeleteFile = { fileId -> onDeleteFile(activeProject.id, fileId) },
            onSendFileToBuild = onSendFileToBuild,
            onOpenInBuildCoach = { onOpenInBuildCoach(activeProject.id) },
            onPushToGitHub = { onOpenGitHubPush(activeProject.id) },
            onChangeGitHubRepo = { repoPickerProject = activeProject },
            onCopyFeedback = onCopyFeedback,
            modifier = modifier,
        )
        repoPickerProject?.let { target ->
            SelectProjectGitHubRepoDialog(
                project = target,
                connectedRepos = connectedRepos,
                onSave = { repoFullName, branch ->
                    onUpdateProjectRepo(target.id, repoFullName, branch)
                    repoPickerProject = null
                },
                onDismiss = { repoPickerProject = null },
            )
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var activeSegment by remember { mutableStateOf(0) } // 0=By you, 1=Recents, 2=Templates
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with Drawer button (matching AI Studio Apps screen)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 2.dp),
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("projects_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Open navigation menu",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (projects.isNotEmpty()) {
                    TextButton(
                        onClick = onOpenSwitchAllRepos,
                        modifier = Modifier.testTag("projects_switch_all_repos_button"),
                    ) {
                        Text("Switch All")
                    }
                }
                TextButton(
                    onClick = onOpenGitHubRepos,
                    modifier = Modifier.testTag("projects_sync_github_button"),
                ) {
                    Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("GitHub")
                }
                AvatarActionButton(
                    photoUrl = userPhotoUrl,
                    displayName = userDisplayName,
                    onClick = onOpenSettings,
                )
            }

            // Apps title + segmented pill tabs (By you | Recents | Templates)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf("By you", "Recents", "Templates").forEachIndexed { idx, label ->
                            val selected = activeSegment == idx
                            Surface(
                                onClick = {
                                    if (idx == 2) onOpenGallery() else activeSegment = idx
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                                modifier = Modifier.testTag("apps_segment_${label.lowercase().replace(" ", "_")}"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search for an app") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            when (projectsState) {
                is UiDataState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiDataState.Error -> {
                    EmptyStatePanel(
                        icon = Icons.Outlined.FolderOpen,
                        title = "Unable to load apps",
                        subtitle = projectsState.message,
                    )
                }
                is UiDataState.Success -> {
                    val baseList = if (activeSegment == 1) {
                        projects.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    } else {
                        projects
                    }
                    val filtered = baseList.filter {
                        searchQuery.isBlank() ||
                            it.name.contains(searchQuery, ignoreCase = true) ||
                            it.description.contains(searchQuery, ignoreCase = true)
                    }
                    if (filtered.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.FolderOpen,
                            title = stringResource(R.string.projects_empty_title),
                            subtitle = stringResource(R.string.projects_empty_subtitle),
                            action = {
                                Button(onClick = { showCreateDialog = true }) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.projects_new))
                                }
                            },
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 92.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(filtered, key = { it.id }) { project ->
                                ProjectCard(
                                    project = project,
                                    isolationConfig = isolationConfigs[project.id],
                                    onOpen = { onSelectProject(project.id) },
                                    onCoach = { onOpenInBuildCoach(project.id) },
                                    onPush = { onOpenGitHubPush(project.id) },
                                    onChangeRepo = { repoPickerProject = project },
                                    onDelete = { onDeleteProject(project.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("create_project_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.projects_new))
        }
    }

    if (showCreateDialog) {
        CreateProjectDialog(
            onCreate = { name, desc, stack, dbMode, dbNamespace, customHost ->
                onCreateProject(name, desc, stack, dbMode, dbNamespace, customHost)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    repoPickerProject?.let { target ->
        SelectProjectGitHubRepoDialog(
            project = target,
            connectedRepos = connectedRepos,
            onSave = { repoFullName, branch ->
                onUpdateProjectRepo(target.id, repoFullName, branch)
                repoPickerProject = null
            },
            onDismiss = { repoPickerProject = null },
        )
    }
}

@Composable
private fun ProjectCard(
    project: StudioProject,
    isolationConfig: ProjectIsolationConfig?,
    onOpen: () -> Unit,
    onCoach: () -> Unit,
    onPush: () -> Unit,
    onChangeRepo: () -> Unit,
    onDelete: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val stack = project.stackEnum()
    val thumbColors = when (stack) {
        ProjectStack.ANDROID -> listOf(Color(0xFF1E3A8A), Color(0xFF0F172A))
        ProjectStack.WEB -> listOf(Color(0xFF065F46), Color(0xFF064E3B))
        ProjectStack.API -> listOf(Color(0xFF78350F), Color(0xFF451A03))
        ProjectStack.PROMPT_LAB -> listOf(Color(0xFF581C87), Color(0xFF1E1B4B))
    }
    val updatedLabel = remember(project.updatedAt) { formatRelativeTime(project.updatedAt?.toDate()?.time) }
    val createdLabel = remember(project.createdAt) { formatRelativeTime(project.createdAt?.toDate()?.time) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Miniature app preview card thumbnail (matching AI Studio Apps list)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 72.dp, height = 46.dp)
                        .background(
                            brush = Brush.linearGradient(thumbColors),
                            shape = RoundedCornerShape(10.dp),
                        ),
                ) {
                    Icon(
                        imageVector = when (stack) {
                            ProjectStack.ANDROID -> Icons.Outlined.AutoAwesome
                            ProjectStack.WEB -> Icons.Outlined.Code
                            ProjectStack.API -> Icons.Outlined.Storage
                            ProjectStack.PROMPT_LAB -> Icons.Outlined.Description
                        },
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = stack.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (project.description.isNotBlank()) {
                            Text(
                                text = "· ${project.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "App actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Open in Chat") },
                            onClick = { showMenu = false; onCoach() },
                        )
                        DropdownMenuItem(
                            text = { Text("Push to GitHub") },
                            onClick = { showMenu = false; onPush() },
                        )
                        DropdownMenuItem(
                            text = { Text("Change GitHub Repo") },
                            onClick = { showMenu = false; onChangeRepo() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; onDelete() },
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Updated",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = updatedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Created",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = createdLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (!project.githubRepoFullName.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.Code, contentDescription = null, tint = EmeraldSync, modifier = Modifier.size(13.dp))
                    Text(
                        text = buildString {
                            append(project.githubRepoFullName)
                            if (!project.githubBranch.isNullOrBlank()) append(" · ${project.githubBranch}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSync,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else if (isolationConfig != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = EmeraldSync, modifier = Modifier.size(12.dp))
                    Text(
                        text = "Isolated DB: ${isolationConfig.dbNamespace}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSync,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun formatRelativeTime(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "Just now"
    val diffSec = ((System.currentTimeMillis() - epochMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L} min ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        diffSec < 604800L -> {
            val days = diffSec / 86400L
            if (days == 1L) "1 day ago" else "$days days ago"
        }
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(java.util.Date(epochMs))
    }
}

@Composable
private fun ProjectDetailView(
    project: StudioProject,
    isolationConfig: ProjectIsolationConfig?,
    filesState: UiDataState<List<ProjectFile>>,
    onBack: () -> Unit,
    onSaveFile: (fileId: String?, path: String, lang: String, content: String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onSendFileToBuild: (String, String) -> Unit,
    onOpenInBuildCoach: () -> Unit,
    onPushToGitHub: () -> Unit,
    onChangeGitHubRepo: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var editingFile by remember { mutableStateOf<ProjectFile?>(null) }
    var showNewFileEditor by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(bottom = if (isolationConfig != null) 8.dp else 0.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to projects")
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onChangeGitHubRepo() }
                                .testTag("project_change_github_repo_button"),
                        ) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = project.githubRepoFullName
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let { "Linked: $it · Tap to change" }
                                    ?: "No GitHub repo · Tap to link",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!project.githubRepoFullName.isNullOrBlank()) EmeraldSync else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TextButton(
                            onClick = onOpenInBuildCoach,
                            modifier = Modifier.testTag("project_open_ai_coach_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Coach")
                        }
                        Button(
                            onClick = onPushToGitHub,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("project_push_github_button"),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Push")
                        }
                    }
                    if (isolationConfig != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSync.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, tint = EmeraldSync, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${isolationConfig.summaryBadge()} · ${isolationConfig.dbNamespace} (isolated from other apps)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSync,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            when (filesState) {
                is UiDataState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiDataState.Error -> {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Description,
                        title = "Error loading files",
                        subtitle = filesState.message,
                    )
                }
                is UiDataState.Success -> {
                    if (filesState.data.isEmpty()) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.Code,
                            title = "No files yet",
                            subtitle = "Save code blocks directly from Build chat, or tap + to add a new file.",
                            action = {
                                Button(onClick = { showNewFileEditor = true }) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add File")
                                }
                            },
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(filesState.data, key = { it.id }) { file ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingFile = file },
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = file.path,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = file.language.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = file.content.lines().take(3).joinToString("\n"),
                                            style = CodeTextStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            TextButton(onClick = { onSendFileToBuild(file.path, file.content) }) {
                                                Text("Ask AI")
                                            }
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(file.content))
                                                onCopyFeedback("Copied ${file.path}")
                                            }) {
                                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy file", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onDeleteFile(file.id) }) {
                                                Icon(Icons.Outlined.Delete, contentDescription = "Delete file", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNewFileEditor = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_project_file_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add file")
        }
    }

    if (showNewFileEditor || editingFile != null) {
        FileEditorDialog(
            initialFile = editingFile,
            onSave = { path, lang, content ->
                onSaveFile(editingFile?.id, path, lang, content)
                editingFile = null
                showNewFileEditor = false
            },
            onDismiss = {
                editingFile = null
                showNewFileEditor = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateProjectDialog(
    onCreate: (name: String, desc: String, stack: ProjectStack, dbMode: AppDatabaseMode, dbNamespace: String, customHost: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var stack by remember { mutableStateOf(ProjectStack.ANDROID) }
    var dbMode by remember { mutableStateOf(AppDatabaseMode.ROOM_LOCAL) }
    var customHost by remember { mutableStateOf("") }
    var customNamespace by remember { mutableStateOf("") }
    val generatedId = remember(name) {
        ProjectIsolationStore.generateDbNamespace(name.ifBlank { "my_app" })
    }
    val effectiveNamespace = customNamespace.trim().ifBlank { generatedId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.projects_new)) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("App / Project name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_name_input"),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("App Stack", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProjectStack.entries.forEach { option ->
                        FilterChip(
                            selected = stack == option,
                            onClick = { stack = option },
                            label = { Text(option.shortLabel) },
                        )
                    }
                }

                // Isolated Database Setup
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSync.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, EmeraldSync.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = EmeraldSync, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Isolated Database Setup",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldSync,
                            )
                        }
                        Text(
                            text = "Creates this app with its own separate database instead of a shared pooled DB, so it never affects your other apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppDatabaseMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = dbMode == mode,
                                    onClick = { dbMode = mode },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    label = { Text(mode.shortLabel, maxLines = 1) },
                                )
                            }
                        }
                        Text(
                            text = "${dbMode.tierBadge} · ${dbMode.isolationNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = customNamespace,
                            onValueChange = { customNamespace = it },
                            label = { Text("Unique DB ID / Namespace") },
                            placeholder = { Text(generatedId) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (dbMode != AppDatabaseMode.ROOM_LOCAL) {
                            OutlinedTextField(
                                value = customHost,
                                onValueChange = { customHost = it },
                                label = {
                                    Text(
                                        when (dbMode) {
                                            AppDatabaseMode.FIRESTORE_SEPARATE -> "Separate Firebase Project ID (optional)"
                                            AppDatabaseMode.SUPABASE_SEPARATE -> "Supabase Project URL (optional)"
                                            else -> "Dedicated DB Host / URL (optional)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        name.trim(),
                        desc.trim(),
                        stack,
                        dbMode,
                        effectiveNamespace,
                        customHost.trim(),
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_project_button"),
            ) {
                Text("Create Separate App")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun FileEditorDialog(
    initialFile: ProjectFile?,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var path by remember { mutableStateOf(initialFile?.path ?: "src/Main.kt") }
    var language by remember { mutableStateOf(initialFile?.language ?: "kotlin") }
    var content by remember { mutableStateOf(initialFile?.content ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialFile == null) "New File" else "Edit File") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = path,
                    onValueChange = { path = it },
                    label = { Text("Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = language,
                    onValueChange = { language = it },
                    label = { Text("Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Code / Content") },
                    textStyle = CodeTextStyle,
                    minLines = 7,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(path.trim(), language.trim(), content) },
                enabled = path.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectProjectGitHubRepoDialog(
    project: StudioProject,
    connectedRepos: List<GitHubRepo>,
    onSave: (repoFullName: String, branch: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var repoInput by remember(project.id) { mutableStateOf(project.githubRepoFullName.orEmpty()) }
    var branchInput by remember(project.id) {
        mutableStateOf(project.githubBranch?.takeIf { it.isNotBlank() } ?: "main")
    }
    var search by remember { mutableStateOf("") }
    val filtered = remember(connectedRepos, search) {
        val q = search.trim()
        if (q.isEmpty()) connectedRepos
        else connectedRepos.filter {
            it.fullName.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("GitHub Repo for ${project.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Choose a repository from your connected GitHub account or enter owner/repo manually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("Repository (owner/repo)") },
                    placeholder = { Text("username/my-other-app") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_repo_input"),
                )
                OutlinedTextField(
                    value = branchInput,
                    onValueChange = { branchInput = it },
                    label = { Text("Branch") },
                    placeholder = { Text("main") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("project_branch_input"),
                )
                if (connectedRepos.isNotEmpty()) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search ${connectedRepos.size} repos…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        filtered.forEach { repo ->
                            FilterChip(
                                selected = repoInput.trim().equals(repo.fullName, ignoreCase = true),
                                onClick = {
                                    repoInput = repo.fullName
                                    branchInput = repo.defaultBranch.ifBlank { "main" }
                                },
                                label = { Text(repo.name, maxLines = 1) },
                            )
                        }
                    }
                }
                if (!project.githubRepoFullName.isNullOrBlank()) {
                    TextButton(
                        onClick = { onSave("", "") },
                        modifier = Modifier.testTag("project_unlink_repo_button"),
                    ) {
                        Text("Unlink current repo", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(repoInput.trim(), branchInput.trim().ifBlank { "main" }) },
                enabled = repoInput.trim().isEmpty() || repoInput.trim().contains("/"),
                modifier = Modifier.testTag("project_save_repo_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
