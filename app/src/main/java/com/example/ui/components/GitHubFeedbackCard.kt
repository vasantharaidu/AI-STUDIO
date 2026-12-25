package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldSync

enum class GitHubFeedbackAction {
    FIX_TOKEN,
    RETRY,
    PICK_REPO,
    OPEN_GITHUB_UPDATES,
}

data class ExplainedGitHubFeedback(
    val isError: Boolean,
    val title: String,
    val whatHappened: String,
    val nextSteps: List<String>,
    val primaryActionLabel: String? = null,
    val primaryAction: GitHubFeedbackAction? = null,
)

fun explainGitHubError(rawMessage: String): ExplainedGitHubFeedback {
    val msg = rawMessage.trim()
    val lower = msg.lowercase()

    return when {
        "401" in lower || "bad credentials" in lower || "unauthorized" in lower || "token expired" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "GitHub Token Invalid or Expired",
                whatHappened = "GitHub rejected your saved Personal Access Token, so this action could not run.",
                nextSteps = listOf(
                    "Tap Fix Token below to create a fresh token with repo + workflow checked.",
                    "Paste the new token and tap Save Token, then try again.",
                ),
                primaryActionLabel = "Fix Token",
                primaryAction = GitHubFeedbackAction.FIX_TOKEN,
            )
        }
        "403" in lower || "permission denied" in lower || "resource not accessible" in lower || "workflow scope" in lower || "forbidden" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Permission Needed on GitHub Token (403)",
                whatHappened = "Your GitHub token is connected, but it does not have permission for this action (such as writing code, workflows, or Secrets).",
                nextSteps = listOf(
                    "Tap Fix Token below to open GitHub with 'repo' and 'workflow' already selected.",
                    "If using a Fine-grained token, enable Contents (Read/Write), Actions (Read/Write), and Secrets (Read/Write).",
                    "Paste the updated token and retry your commit.",
                ),
                primaryActionLabel = "Fix Token",
                primaryAction = GitHubFeedbackAction.FIX_TOKEN,
            )
        }
        "404" in lower || "not found" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Repository, Branch, or File Not Found (404)",
                whatHappened = "GitHub couldn't find the selected repository, branch, or file path. This often happens with private repos or a typo in the repo name.",
                nextSteps = listOf(
                    "Double-check the owner/repo name and selected branch (for example, 'main' vs 'master').",
                    "If it's a private repo, make sure your token includes 'repo' access.",
                ),
                primaryActionLabel = "Pick Repo",
                primaryAction = GitHubFeedbackAction.PICK_REPO,
            )
        }
        "409" in lower || "empty" in lower || "conflict" in lower || "fast-forward" in lower || "non-fast-forward" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Branch Conflict or Empty Repository (409)",
                whatHappened = "Either the repo has no initial commit yet, or someone updated the branch on GitHub before your push finished.",
                nextSteps = listOf(
                    "If this is a brand-new empty repo, create a README on GitHub first (or re-create with 'Initialize with README').",
                    "Otherwise tap Refresh on the repository and try committing again.",
                ),
                primaryActionLabel = "Retry",
                primaryAction = GitHubFeedbackAction.RETRY,
            )
        }
        "413" in lower || "25 mb" in lower || "too large" in lower || "size limit" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "File Is Too Large",
                whatHappened = "This file exceeds the safe upload limit (25 MB for direct commits, or 48 KB for GitHub Secrets).",
                nextSteps = listOf(
                    "Compress images/archives or use GitHub Releases for APKs larger than 25 MB.",
                    "For config files like google-services.json, use 'Commit File' instead of Secrets if it's large.",
                ),
            )
        }
        "422" in lower || "validation" in lower || "invalid path" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Invalid File Path or Commit Details (422)",
                whatHappened = "GitHub couldn't accept the file path or branch name you sent (for example, starting with '/' or containing unsupported characters).",
                nextSteps = listOf(
                    "Remove any leading slash '/' from the file path (use 'app/Main.kt' instead of '/app/Main.kt').",
                    "Avoid spaces or double dots '..' inside the path, then commit again.",
                ),
                primaryActionLabel = "Retry",
                primaryAction = GitHubFeedbackAction.RETRY,
            )
        }
        "429" in lower || "rate limit" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Too Many Requests (Rate Limit)",
                whatHappened = "GitHub temporarily paused requests from your account because too many calls happened in a short time.",
                nextSteps = listOf(
                    "Wait about 1–2 minutes before tapping Retry.",
                    "Avoid tapping Refresh repeatedly while syncing.",
                ),
                primaryActionLabel = "Retry",
                primaryAction = GitHubFeedbackAction.RETRY,
            )
        }
        "timeout" in lower || "unable to resolve host" in lower || "network" in lower || "connection" in lower || "failed to connect" in lower -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Connection Interrupted",
                whatHappened = "Your phone couldn't reach GitHub cleanly during the upload.",
                nextSteps = listOf(
                    "Check your mobile data or Wi-Fi connection.",
                    "Tap Retry — your local changes are still safe and weren't lost.",
                ),
                primaryActionLabel = "Retry",
                primaryAction = GitHubFeedbackAction.RETRY,
            )
        }
        else -> {
            ExplainedGitHubFeedback(
                isError = true,
                title = "Commit Couldn't Finish",
                whatHappened = msg.ifBlank { "Something unexpected blocked the GitHub request." },
                nextSteps = listOf(
                    "Verify your selected repository and branch are correct.",
                    "Check your GitHub token permissions (repo + workflow) if the problem continues.",
                ),
                primaryActionLabel = "Retry",
                primaryAction = GitHubFeedbackAction.RETRY,
            )
        }
    }
}

fun explainGitHubSuccess(
    rawMessage: String,
    pushedFileCount: Int? = null,
    repoFullName: String? = null,
    branch: String? = null,
    commitSha: String? = null,
): ExplainedGitHubFeedback {
    val detail = buildString {
        if (pushedFileCount != null && !repoFullName.isNullOrBlank()) {
            append("Saved $pushedFileCount file(s) to $repoFullName")
            if (!branch.isNullOrBlank()) append(" on '$branch'")
            if (!commitSha.isNullOrBlank()) append(" (commit ${commitSha.take(7)})")
            append(".")
        } else {
            append(rawMessage.ifBlank { "Your change is now live on GitHub." })
        }
    }
    return ExplainedGitHubFeedback(
        isError = false,
        title = if (pushedFileCount != null) "Commit Successful!" else "GitHub Updated!",
        whatHappened = detail,
        nextSteps = listOf(
            "If CI auto-build is enabled, open Updates → GitHub Updates to watch your APK build.",
            "You can safely continue editing or link another app file.",
        ),
        primaryActionLabel = if (pushedFileCount != null) "View Builds" else null,
        primaryAction = if (pushedFileCount != null) GitHubFeedbackAction.OPEN_GITHUB_UPDATES else null,
    )
}

@Composable
fun BeginnerFeedbackBanner(
    isError: Boolean,
    rawMessage: String,
    pushedFileCount: Int? = null,
    repoFullName: String? = null,
    branch: String? = null,
    commitSha: String? = null,
    onAction: ((GitHubFeedbackAction) -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val explained = remember(isError, rawMessage, pushedFileCount, repoFullName, branch, commitSha) {
        if (isError) {
            explainGitHubError(rawMessage)
        } else {
            explainGitHubSuccess(rawMessage, pushedFileCount, repoFullName, branch, commitSha)
        }
    }

    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (isError) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
    } else {
        EmeraldSync.copy(alpha = 0.65f)
    }
    val accentColor = if (isError) MaterialTheme.colorScheme.error else EmeraldSync
    val textColor = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (isError) "github_error_feedback_card" else "github_success_feedback_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = explained.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )
                if (onDismiss != null) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss message",
                            tint = textColor.copy(alpha = 0.75f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = explained.whatHappened,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.92f),
            )

            if (explained.nextSteps.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isError) {
                        Color.Black.copy(alpha = 0.12f)
                    } else {
                        EmeraldSync.copy(alpha = 0.08f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "What to do next",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                            )
                        }
                        explained.nextSteps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }

            if (isError && rawMessage.isNotBlank() && !explained.whatHappened.equals(rawMessage.trim(), ignoreCase = true)) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Details: ${rawMessage.trim()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.65f),
                    maxLines = 2,
                )
            }

            if (explained.primaryAction != null && explained.primaryActionLabel != null && onAction != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isError) {
                        Button(
                            onClick = { onAction(explained.primaryAction) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("github_feedback_primary_action"),
                        ) {
                            Text(explained.primaryActionLabel)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onAction(explained.primaryAction) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("github_feedback_primary_action"),
                        ) {
                            Text(explained.primaryActionLabel)
                        }
                    }
                    if (isError && explained.primaryAction != GitHubFeedbackAction.RETRY) {
                        TextButton(onClick = { onAction(GitHubFeedbackAction.RETRY) }) {
                            Text("Retry", color = textColor)
                        }
                    }
                }
            }
        }
    }
}
