package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.StudioProject
import com.example.data.model.UiDataState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.state.GitHubUiState
import com.example.ui.theme.EmeraldSync

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubPushPanel(
    state: GitHubUiState,
    projects: List<StudioProject>,
    selectedProjectId: String?,
    projectFilesState: UiDataState<List<ProjectFile>>,
    onSelectProject: (String) -> Unit,
    onSelectRepo: (GitHubRepo) -> Unit,
    onSelectBranch: (String) -> Unit,
    onCommitAndPush: (projectId: String, files: List<ProjectFile>, commitMessage: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeProject = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull()
    val files = (projectFilesState as? UiDataState.Success)?.data.orEmpty()

    var selectedFileIds by remember(activeProject?.id, files) {
        mutableStateOf(files.map { it.id }.toSet())
    }
    var commitMessage by remember(activeProject?.id) {
        mutableStateOf(
            if (activeProject != null) "Update ${activeProject.name} from Studio Mobile"
            else "Update from Studio Mobile"
        )
    }

    var repoFilter by remember { mutableStateOf("") }

    LaunchedEffect(activeProject?.id) {
        if (activeProject != null && activeProject.id != selectedProjectId) {
            onSelectProject(activeProject.id)
        }
        val linkedRepo = activeProject?.githubRepoFullName
        if (!linkedRepo.isNullOrBlank() && state.selectedRepo?.fullName != linkedRepo) {
            state.repos.firstOrNull { it.fullName.equals(linkedRepo, ignoreCase = true) }?.let { match ->
                onSelectRepo(match)
            }
        }
    }

    if (projects.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Outlined.FolderOpen,
            title = "Create a project first",
            subtitle = "Save code files from Build chat into a Studio project, then push them straight to GitHub here.",
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = "1. Source Project",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                projects.forEach { proj ->
                    FilterChip(
                        selected = activeProject?.id == proj.id,
                        onClick = { onSelectProject(proj.id) },
                        label = { Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }

        item {
            Text(
                text = "2. Target Repository & Branch",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            if (state.repos.isEmpty()) {
                Text(
                    text = "No repositories loaded yet. Create one in the Repos tab.",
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
                if (matchingRepos.isEmpty()) {
                    Text(
                        text = "No repositories match \"$repoFilter\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        matchingRepos.forEach { repo ->
                            FilterChip(
                                selected = state.selectedRepo?.fullName == repo.fullName,
                                onClick = { onSelectRepo(repo) },
                                label = { Text(repo.name, maxLines = 1) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                val branchOptions = if (state.branches.isNotEmpty()) {
                    state.branches.map { it.name }
                } else {
                    listOf(state.selectedRepo?.defaultBranch ?: "main")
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

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "3. Files (${selectedFileIds.size}/${files.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (files.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectedFileIds = if (selectedFileIds.size == files.size) {
                                emptySet()
                            } else {
                                files.map { it.id }.toSet()
                            }
                        }
                    ) {
                        Text(if (selectedFileIds.size == files.size) "None" else "All")
                    }
                }
            }
        }

        when (projectFilesState) {
            is UiDataState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
            is UiDataState.Error -> item {
                Text(projectFilesState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiDataState.Success -> {
                if (files.isEmpty()) {
                    item {
                        Text(
                            text = "This project has no files yet. Save generated code blocks from Build chat first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(files, key = { it.id }) { file ->
                        val checked = file.id in selectedFileIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedFileIds = if (checked) selectedFileIds - file.id else selectedFileIds + file.id
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedFileIds = if (isChecked) selectedFileIds + file.id else selectedFileIds - file.id
                                    },
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.path,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${file.language} · ${file.content.length} chars",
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

        item {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = commitMessage,
                onValueChange = { commitMessage = it },
                label = { Text("Commit message") },
                singleLine = false,
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_commit_message_input"),
            )
            Spacer(Modifier.height(10.dp))
            val canPush = activeProject != null &&
                state.selectedRepo != null &&
                selectedFileIds.isNotEmpty() &&
                !state.isPushing

            Button(
                onClick = {
                    val targetFiles = files.filter { it.id in selectedFileIds }
                    if (activeProject != null && targetFiles.isNotEmpty()) {
                        onCommitAndPush(activeProject.id, targetFiles, commitMessage)
                    }
                },
                enabled = canPush,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("github_push_button"),
            ) {
                if (state.isPushing) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Pushing commit…")
                } else {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.github_push_commit))
                }
            }
        }

        state.lastPushResult?.let { res ->
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, EmeraldSync.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSync,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Pushed ${res.pushedFileCount} file(s) successfully",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${res.repoFullName} @ ${res.branch} · sha ${res.commitSha.take(7)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSync,
                            )
                        }
                    }
                }
            }
        }
    }
}
