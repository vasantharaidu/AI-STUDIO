package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.GitHubRepo
import com.example.data.model.StudioProject
import com.example.ui.icons.outlined.Key
import com.example.ui.icons.outlined.Sync
import com.example.ui.theme.EmeraldSync

data class ProjectRepoTarget(
    val projectId: String,
    val repoFullName: String,
    val branch: String,
)

/**
 * Bulk-switch GitHub repository links for all apps at once:
 * 1) Move linked apps from one GitHub owner/org to another (keeping each app's repo name)
 * 2) Point selected apps to a single target repository
 * Optionally updates the App Updates release repo at the same time.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwitchAllReposSheet(
    projects: List<StudioProject>,
    connectedRepos: List<GitHubRepo>,
    connectedLogin: String?,
    currentUpdateRepo: String,
    onApplyUpdates: (targets: List<ProjectRepoTarget>, newUpdateRepo: String?) -> Unit,
    onOpenReplaceToken: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 0 = Switch Owner / Account, 1 = Point All to One Repo
    var mode by remember { mutableIntStateOf(0) }

    val distinctOwners = remember(connectedRepos, connectedLogin) {
        buildList {
            connectedLogin?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
            connectedRepos.mapNotNull { it.owner.login.trim().takeIf { l -> l.isNotBlank() } }.forEach { add(it) }
        }.distinctBy { it.lowercase() }
    }

    var newOwner by remember(connectedLogin) {
        mutableStateOf(connectedLogin.orEmpty())
    }
    var branchOverride by remember { mutableStateOf("") }

    var singleRepoInput by remember { mutableStateOf(currentUpdateRepo) }
    var singleBranchInput by remember { mutableStateOf("main") }
    var repoSearch by remember { mutableStateOf("") }

    var selectedIds by remember(projects) {
        mutableStateOf(projects.map { it.id }.toSet())
    }
    var alsoUpdateReleaseRepo by remember { mutableStateOf(currentUpdateRepo.isNotBlank()) }

    val filteredRepos = remember(connectedRepos, repoSearch) {
        val q = repoSearch.trim()
        if (q.isEmpty()) connectedRepos
        else connectedRepos.filter {
            it.fullName.contains(q, ignoreCase = true) || it.name.contains(q, ignoreCase = true)
        }
    }

    fun computeTarget(project: StudioProject): Pair<String, String>? {
        return if (mode == 0) {
            val owner = newOwner.trim().removePrefix("@").trim('/')
            if (owner.isBlank()) return null
            val existing = project.githubRepoFullName?.trim().orEmpty()
            val repoName = if (existing.contains("/")) {
                existing.substringAfter("/")
            } else {
                // Skip unlinked apps during owner-swap unless they already have a repo name
                return null
            }
            val branch = branchOverride.trim()
                .ifBlank { project.githubBranch?.takeIf { it.isNotBlank() } ?: "main" }
            "$owner/$repoName" to branch
        } else {
            val target = singleRepoInput.trim()
            if (!target.contains("/")) return null
            target to singleBranchInput.trim().ifBlank { "main" }
        }
    }

    val previewTargets = remember(projects, selectedIds, mode, newOwner, branchOverride, singleRepoInput, singleBranchInput) {
        projects
            .filter { it.id in selectedIds }
            .mapNotNull { proj ->
                computeTarget(proj)?.let { (repo, branch) ->
                    ProjectRepoTarget(proj.id, repo, branch)
                }
            }
    }

    val computedUpdateRepo: String? = remember(alsoUpdateReleaseRepo, mode, currentUpdateRepo, newOwner, singleRepoInput) {
        if (!alsoUpdateReleaseRepo) return@remember null
        if (mode == 0) {
            val owner = newOwner.trim().removePrefix("@").trim('/')
            if (owner.isBlank() || !currentUpdateRepo.contains("/")) return@remember null
            val repoName = currentUpdateRepo.substringAfter("/")
            "$owner/$repoName"
        } else {
            singleRepoInput.trim().takeIf { it.contains("/") }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("switch_all_repos_sheet"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Switch All Repos",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${projects.size} app(s) · ${connectedRepos.size} connected repo(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onOpenReplaceToken != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenReplaceToken()
                        },
                        modifier = Modifier.testTag("switch_all_replace_token_button"),
                    ) {
                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Account")
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("switch_all_mode_owner"),
                ) {
                    Text("Change Owner", maxLines = 1)
                }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("switch_all_mode_single"),
                ) {
                    Text("One Repo", maxLines = 1)
                }
            }

            if (mode == 0) {
                Text(
                    text = "Moves every linked app from its old GitHub owner/org to the new owner while keeping each app's repo name.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = newOwner,
                    onValueChange = { newOwner = it },
                    label = { Text("New GitHub owner / org") },
                    placeholder = { Text("username or organization") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("switch_all_owner_input"),
                )
                if (distinctOwners.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        distinctOwners.forEach { owner ->
                            FilterChip(
                                selected = newOwner.trim().equals(owner, ignoreCase = true),
                                onClick = { newOwner = owner },
                                label = { Text("@$owner", maxLines = 1) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = branchOverride,
                    onValueChange = { branchOverride = it },
                    label = { Text("Branch override (optional)") },
                    placeholder = { Text("Leave blank to keep each app's branch") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Text(
                    text = "Points every selected app to the same GitHub repository and branch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = singleRepoInput,
                    onValueChange = { singleRepoInput = it },
                    label = { Text("Target repository (owner/repo)") },
                    placeholder = { Text("username/my-repo") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("switch_all_single_repo_input"),
                )
                OutlinedTextField(
                    value = singleBranchInput,
                    onValueChange = { singleBranchInput = it },
                    label = { Text("Branch") },
                    placeholder = { Text("main") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (connectedRepos.isNotEmpty()) {
                    OutlinedTextField(
                        value = repoSearch,
                        onValueChange = { repoSearch = it },
                        placeholder = { Text("Search ${connectedRepos.size} repos…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        filteredRepos.forEach { repo ->
                            FilterChip(
                                selected = singleRepoInput.trim().equals(repo.fullName, ignoreCase = true),
                                onClick = {
                                    singleRepoInput = repo.fullName
                                    singleBranchInput = repo.defaultBranch.ifBlank { "main" }
                                },
                                label = { Text(repo.name, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            if (currentUpdateRepo.isNotBlank() || mode == 1) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Also switch App Updates repo",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = computedUpdateRepo?.let { "→ $it" }
                                    ?: if (currentUpdateRepo.isBlank()) "No release repo set yet"
                                    else "Current: $currentUpdateRepo",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (computedUpdateRepo != null) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = alsoUpdateReleaseRepo,
                            onCheckedChange = { alsoUpdateReleaseRepo = it },
                            modifier = Modifier.testTag("switch_all_updates_repo_switch"),
                        )
                    }
                }
            }

            if (projects.isEmpty()) {
                Text(
                    text = "No apps created yet. Updating App Updates repo above will still switch releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Apps (${selectedIds.size}/${projects.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            selectedIds = if (selectedIds.size == projects.size) emptySet()
                            else projects.map { it.id }.toSet()
                        },
                    ) {
                        Text(if (selectedIds.size == projects.size) "None" else "All")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    projects.forEach { proj ->
                        val checked = proj.id in selectedIds
                        val nextTarget = computeTarget(proj)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (checked && nextTarget != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    selectedIds = if (checked) selectedIds - proj.id else selectedIds + proj.id
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedIds = if (isChecked) selectedIds + proj.id else selectedIds - proj.id
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subtitle = when {
                                        nextTarget != null && checked ->
                                            "${proj.githubRepoFullName?.takeIf { it.isNotBlank() } ?: "Unlinked"} → ${nextTarget.first}@${nextTarget.second}"
                                        proj.githubRepoFullName.isNullOrBlank() ->
                                            if (mode == 0) "Unlinked (skipped in owner swap)" else "Not linked yet"
                                        else -> proj.githubRepoFullName
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (nextTarget != null && checked) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onApplyUpdates(previewTargets, computedUpdateRepo)
                        onDismiss()
                    },
                    enabled = previewTargets.isNotEmpty() || !computedUpdateRepo.isNullOrBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("switch_all_apply_button"),
                ) {
                    val count = previewTargets.size
                    Text(
                        when {
                            count > 0 -> "Switch $count App(s)"
                            !computedUpdateRepo.isNullOrBlank() -> "Switch Updates Repo"
                            else -> "Switch Repos"
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
