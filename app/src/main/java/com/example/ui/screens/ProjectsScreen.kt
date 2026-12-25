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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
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
    onOpenSettings: () -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val projects = (projectsState as? UiDataState.Success)?.data.orEmpty()
    val activeProject = projects.firstOrNull { it.id == selectedProjectId }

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
            onCopyFeedback = onCopyFeedback,
            modifier = modifier,
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.projects_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${projects.size} cloud workspace(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search projects…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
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
                        title = "Unable to load projects",
                        subtitle = projectsState.message,
                    )
                }
                is UiDataState.Success -> {
                    val filtered = projects.filter {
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
                                top = 10.dp,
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
}

@Composable
private fun ProjectCard(
    project: StudioProject,
    isolationConfig: ProjectIsolationConfig?,
    onOpen: () -> Unit,
    onCoach: () -> Unit,
    onPush: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = project.stackEnum().shortLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                if (isolationConfig != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldSync.copy(alpha = 0.14f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = EmeraldSync,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = isolationConfig.summaryBadge(),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSync,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = "${project.fileCount} file(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCoach) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Open in AI Coach",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = onPush) {
                    Icon(
                        imageVector = Icons.Outlined.CloudUpload,
                        contentDescription = "Push to GitHub",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete project",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (project.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isolationConfig != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "DB: ${isolationConfig.dbNamespace} (separate, safe)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!project.githubRepoFullName.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = EmeraldSync,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = buildString {
                            append(project.githubRepoFullName)
                            if (!project.githubBranch.isNullOrBlank()) append(" @ ${project.githubBranch}")
                            if (!project.lastCommitSha.isNullOrBlank()) append(" · ${project.lastCommitSha}")
                        },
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = project.githubRepoFullName?.let { "Linked: $it" } ?: project.stackEnum().label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (project.githubRepoFullName != null) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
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
