package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import com.example.ui.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.CrashGuard
import com.example.data.remote.GitHubRepository
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.ContentCopy
import com.example.ui.icons.outlined.Forum
import com.example.ui.theme.AmberThink
import com.example.ui.theme.EmeraldSync
import kotlinx.coroutines.launch

private const val OWNER_FEEDBACK_EMAIL = "vasantharaidu@gmail.com"
private val FEEDBACK_CATEGORIES = listOf("Bug / Crash", "Speed / Lag", "Feature Idea", "General")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileFeedbackCard(
    targetRepoFullName: String,
    gitHubToken: String?,
    onCopy: (key: String, label: String, value: String) -> Unit,
    onFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gitHubRepo = remember { GitHubRepository() }

    var crashHistory by remember(context) { mutableStateOf(CrashGuard.getCrashHistory(context)) }
    val latestCrash = crashHistory.firstOrNull()

    var selectedCategory by remember(latestCrash) {
        mutableStateOf(if (latestCrash != null) "Bug / Crash" else "General")
    }
    var feedbackText by remember { mutableStateOf("") }
    var includeCrashReport by remember(latestCrash) { mutableStateOf(latestCrash != null) }
    var isSendingIssue by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    fun buildFullReport(): String = buildString {
        appendLine("## Studio Mobile Feedback — $selectedCategory")
        appendLine("- **App:** v${BuildConfig.VERSION_NAME} (${BuildConfig.BUILD_TYPE})")
        appendLine("- **Device:** ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
        appendLine()
        appendLine(feedbackText.trim().ifBlank { "Please review the attached diagnostic report for the next update fix." })
        if (includeCrashReport && latestCrash != null) {
            appendLine()
            appendLine(latestCrash.toReportMarkdown())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileSectionHeader(
            icon = Icons.Outlined.Forum,
            title = "Feedback & Crash Diagnosis",
            subtitle = if (latestCrash != null) {
                "Crash diagnosis captured — send to owner for next fix"
            } else {
                "Send ideas, lag reports, or bugs directly to the owner"
            },
        )
        ProfileCard {
            if (latestCrash != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberThink.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberThink.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = AmberThink,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Last crash captured (${latestCrash.formattedTime()})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    CrashGuard.clearCrashes(context)
                                    crashHistory = emptyList()
                                    includeCrashReport = false
                                    onFeedback("Crash logs cleared.")
                                },
                            ) {
                                Text("Clear")
                            }
                        }
                        Text(
                            text = "${latestCrash.exceptionType.substringAfterLast('.')} on ${latestCrash.lastScreen}: ${latestCrash.message.ifBlank { "No message" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Attach diagnosis to feedback",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = includeCrashReport,
                                onCheckedChange = { includeCrashReport = it },
                                modifier = Modifier.testTag("feedback_attach_crash_switch"),
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FEEDBACK_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }

            OutlinedTextField(
                value = feedbackText,
                onValueChange = {
                    feedbackText = it
                    statusMsg = null
                },
                label = { Text("Describe issue, lag, or idea") },
                placeholder = { Text("Tell the owner what happened or what to improve…") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("feedback_message_input"),
            )

            val canSendIssue = !gitHubToken.isNullOrBlank() && targetRepoFullName.contains("/")
            val hasContent = feedbackText.isNotBlank() || (includeCrashReport && latestCrash != null)

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = {
                        val subject = "[Studio Mobile] $selectedCategory (v${BuildConfig.VERSION_NAME})"
                        val body = buildFullReport()
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$OWNER_FEEDBACK_EMAIL")
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, body)
                        }
                        runCatching {
                            context.startActivity(intent)
                            statusMsg = "Opened email draft to owner."
                        }.onFailure {
                            onCopy("feedback_report", "Feedback Report", body)
                            statusMsg = "No email app found — report copied instead."
                        }
                    },
                    enabled = hasContent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("feedback_email_owner_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Email Owner", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onCopy("feedback_report", "Feedback & Diagnosis", buildFullReport()) },
                    enabled = hasContent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("feedback_copy_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy report", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
            }

            if (canSendIssue) {
                OutlinedButton(
                    onClick = {
                        val parts = targetRepoFullName.trim().split("/")
                        if (parts.size != 2 || gitHubToken.isNullOrBlank()) return@OutlinedButton
                        val title = "[$selectedCategory] ${feedbackText.trim().lineSequence().firstOrNull()?.take(60)?.ifBlank { "Crash diagnosis v${BuildConfig.VERSION_NAME}" } ?: "Feedback v${BuildConfig.VERSION_NAME}"}"
                        val body = buildFullReport()
                        val label = when (selectedCategory) {
                            "Bug / Crash" -> "bug"
                            "Feature Idea" -> "enhancement"
                            else -> "feedback"
                        }
                        scope.launch {
                            isSendingIssue = true
                            statusMsg = null
                            gitHubRepo.createIssue(
                                token = gitHubToken,
                                owner = parts[0],
                                repo = parts[1],
                                title = title,
                                body = body,
                                labels = listOf(label),
                            ).onSuccess { created ->
                                isSendingIssue = false
                                feedbackText = ""
                                statusMsg = "Sent as GitHub Issue #${created.number} — tracked for the next update fix!"
                                onFeedback("Feedback sent to owner (#${created.number})")
                            }.onFailure { err ->
                                isSendingIssue = false
                                statusMsg = err.localizedMessage ?: "Couldn't create GitHub Issue. Try Email Owner or Copy."
                            }
                        }
                    },
                    enabled = hasContent && !isSendingIssue,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("feedback_github_issue_button"),
                ) {
                    if (isSendingIssue) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Send to Owner Repo ($targetRepoFullName)", maxLines = 1)
                }
            }

            statusMsg?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msg.startsWith("Sent as")) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
