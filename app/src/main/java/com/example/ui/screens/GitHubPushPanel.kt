package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.example.ui.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import com.example.ui.icons.outlined.CloudUpload
import com.example.ui.icons.outlined.Description
import com.example.ui.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Search
import com.example.ui.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile
import com.example.data.model.StudioProject
import com.example.data.model.UiDataState
import com.example.ui.components.BeginnerFeedbackBanner
import com.example.ui.components.GitHubFeedbackAction
import com.example.ui.state.GitHubUiState
import com.example.ui.theme.EmeraldSync
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_LARGE_FILE_BYTES = 25L * 1024L * 1024L

private data class StagedLargeFile(
    val name: String,
    val bytes: ByteArray,
)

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
    onCommitLargeFile: (path: String, bytes: ByteArray, commitMessage: String, onDone: () -> Unit) -> Unit = { _, _, _, _ -> },
    onLinkRepoToProject: (projectId: String, repoFullName: String, branch: String) -> Unit = { _, _, _ -> },
    onOpenGitHubUpdates: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    // Direct 25 MB large/binary file staging
    var stagedFile by remember { mutableStateOf<StagedLargeFile?>(null) }
    var targetLargePath by remember { mutableStateOf("") }
    var largeCommitMsg by remember { mutableStateOf("") }
    var isReadingLargeFile by remember { mutableStateOf(false) }
    var largeFileError by remember { mutableStateOf<String?>(null) }

    val largeFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isReadingLargeFile = true
            largeFileError = null
            val result = withContext(Dispatchers.IO) {
                var displayName = "upload.bin"
                var reportedSize = 0L
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) displayName = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
                    }
                }
                if (reportedSize > MAX_LARGE_FILE_BYTES) {
                    return@withContext Result.failure<StagedLargeFile>(
                        IllegalArgumentException("File exceeds 25 MB limit (${formatBytesLabel(reportedSize)}).")
                    )
                }
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val n = stream.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > MAX_LARGE_FILE_BYTES) {
                            return@withContext Result.failure<StagedLargeFile>(
                                IllegalArgumentException("File exceeds 25 MB limit.")
                            )
                        }
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                } ?: return@withContext Result.failure<StagedLargeFile>(
                    IllegalStateException("Could not open selected file.")
                )
                if (bytes.isEmpty()) {
                    return@withContext Result.failure<StagedLargeFile>(
                        IllegalArgumentException("Selected file is empty.")
                    )
                }
                Result.success(StagedLargeFile(name = displayName, bytes = bytes))
            }
            isReadingLargeFile = false
            result.onSuccess { staged ->
                stagedFile = staged
                targetLargePath = staged.name
                largeCommitMsg = "chore: commit ${staged.name} from Studio Mobile"
            }.onFailure { err ->
                largeFileError = err.localizedMessage ?: "Failed to read file."
            }
        }
    }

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

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item {
            LargeFileCommitCard(
                selectedRepo = state.selectedRepo,
                selectedBranch = state.selectedBranch,
                stagedFile = stagedFile,
                targetPath = targetLargePath,
                commitMessage = largeCommitMsg,
                isReading = isReadingLargeFile,
                isPushing = state.isPushingFile,
                errorText = largeFileError,
                onPickFile = { largeFilePicker.launch(arrayOf("*/*")) },
                onClearFile = {
                    stagedFile = null
                    targetLargePath = ""
                    largeCommitMsg = ""
                    largeFileError = null
                },
                onTargetPathChange = { targetLargePath = it },
                onCommitMessageChange = { largeCommitMsg = it },
                onCommit = {
                    val file = stagedFile ?: return@LargeFileCommitCard
                    onCommitLargeFile(targetLargePath, file.bytes, largeCommitMsg) {
                        stagedFile = null
                        targetLargePath = ""
                        largeCommitMsg = ""
                    }
                },
            )
        }

        if (projects.isNotEmpty()) {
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
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "No Studio project yet — you can still commit any file above, or save AI code into a project to push multiple files together.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
                val selRepo = state.selectedRepo
                val selBranch = state.selectedBranch.ifBlank { selRepo?.defaultBranch ?: "main" }
                if (activeProject != null && selRepo != null) {
                    val isLinked = activeProject.githubRepoFullName.equals(selRepo.fullName, ignoreCase = true)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isLinked) {
                                "Default for ${activeProject.name}: ${selRepo.fullName}"
                            } else {
                                "Selected: ${selRepo.fullName}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLinked) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (!isLinked) {
                            TextButton(
                                onClick = {
                                    onLinkRepoToProject(activeProject.id, selRepo.fullName, selBranch)
                                },
                                modifier = Modifier.testTag("push_link_repo_to_project_button"),
                            ) {
                                Text("Set for app")
                            }
                        }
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
                BeginnerFeedbackBanner(
                    isError = false,
                    rawMessage = "Pushed ${res.pushedFileCount} file(s) to ${res.repoFullName}.",
                    pushedFileCount = res.pushedFileCount,
                    repoFullName = res.repoFullName,
                    branch = res.branch,
                    commitSha = res.commitSha,
                    onAction = { action ->
                        if (action == GitHubFeedbackAction.OPEN_GITHUB_UPDATES) onOpenGitHubUpdates()
                    },
                )
            }
        }
    }
}

@Composable
private fun LargeFileCommitCard(
    selectedRepo: GitHubRepo?,
    selectedBranch: String,
    stagedFile: StagedLargeFile?,
    targetPath: String,
    commitMessage: String,
    isReading: Boolean,
    isPushing: Boolean,
    errorText: String?,
    onPickFile: () -> Unit,
    onClearFile: () -> Unit,
    onTargetPathChange: (String) -> Unit,
    onCommitMessageChange: (String) -> Unit,
    onCommit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Commit Any Large File (up to 25 MB)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (selectedRepo != null) {
                            "Binary or text → ${selectedRepo.name}@${selectedBranch.ifBlank { selectedRepo.defaultBranch }}"
                        } else {
                            "Select a target repository below first"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = "Bypasses the 48 KB GitHub Secrets limit using base64 Git blobs. Works for images, JSON, APKs, zips, keystores, and large source files.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedButton(
                onClick = onPickFile,
                enabled = !isReading && !isPushing,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_pick_large_file_button"),
            ) {
                if (isReading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Reading file…")
                } else {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (stagedFile == null) "Pick File (max 25 MB)" else "Pick Different File")
                }
            }

            errorText?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (stagedFile != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stagedFile.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatBytesLabel(stagedFile.bytes.size.toLong()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onClearFile) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear selected file", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = targetPath,
                    onValueChange = onTargetPathChange,
                    label = { Text("Repository path (e.g. app/google-services.json)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_large_file_path_input"),
                )
                OutlinedTextField(
                    value = commitMessage,
                    onValueChange = onCommitMessageChange,
                    label = { Text("Commit message") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = onCommit,
                    enabled = selectedRepo != null && targetPath.isNotBlank() && !isPushing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("github_commit_large_file_button"),
                ) {
                    if (isPushing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Committing file…")
                    } else {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Commit File to GitHub")
                    }
                }
            }
        }
    }
}

private fun formatBytesLabel(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

