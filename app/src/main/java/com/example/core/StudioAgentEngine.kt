package com.example.core

import com.example.data.model.GeminiModelSpec
import com.example.data.model.ProjectFile
import com.example.data.model.ThinkingOption
import com.example.data.remote.ChatTurnInput
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GitHubRepository
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.CancellationException
import org.json.JSONObject
import java.util.UUID

enum class AgentStepStatus { RUNNING, DONE, FAILED }

data class AgentToolStep(
    val id: String,
    val tool: String,
    val label: String,
    val status: AgentStepStatus,
)

data class AgentRunResult(
    val summary: String,
    val steps: List<AgentToolStep>,
    val writtenFiles: List<ProjectFile>,
    val fileChanges: List<RepoFileChangeSummary>,
    val commitMessage: String?,
    val commitSha: String?,
    val commitUrl: String?,
    val workflowTriggered: Boolean,
    val repoFullName: String,
    val repoBranch: String,
)

/**
 * Clean on-device interface mirroring a ChatGPT/Claude/AI Studio-style autonomous coding API.
 * Runs directly on the user's device using Firebase AI Logic + their connected GitHub API
 * (zero extra backend servers required).
 */
interface StudioAgentApi {
    suspend fun execute(
        goal: String,
        recentHistory: List<ChatTurnInput>,
        repoTarget: RepoWorkspaceTarget,
        modelSpec: GeminiModelSpec,
        thinkingOption: ThinkingOption,
        autoCommit: Boolean,
        onStepUpdate: (steps: List<AgentToolStep>, statusLabel: String) -> Unit,
    ): Result<AgentRunResult>
}

class StudioAgentEngine(
    private val geminiRepository: GeminiRepository,
    private val gitHubRepository: GitHubRepository,
    private val maxSteps: Int = 6,
) : StudioAgentApi {

    private val actionSchema: Schema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf(
                    "list_files",
                    "read_file",
                    "write_file",
                    "commit_and_push",
                    "trigger_apk_build",
                    "reply",
                ),
                description = "Next autonomous tool action to execute on the connected GitHub repository.",
            ),
            "thought" to Schema.string(description = "Short 1-sentence reason for this step."),
            "path" to Schema.string(description = "Relative file path in the repo (for read_file or write_file)."),
            "content" to Schema.string(description = "Complete file contents to write (for write_file only)."),
            "commit_message" to Schema.string(description = "Concise git commit message (for commit_and_push)."),
            "message" to Schema.string(description = "Final user-facing summary (for reply)."),
        ),
        optionalProperties = listOf("path", "content", "commit_message", "message"),
    )

    override suspend fun execute(
        goal: String,
        recentHistory: List<ChatTurnInput>,
        repoTarget: RepoWorkspaceTarget,
        modelSpec: GeminiModelSpec,
        thinkingOption: ThinkingOption,
        autoCommit: Boolean,
        onStepUpdate: (steps: List<AgentToolStep>, statusLabel: String) -> Unit,
    ): Result<AgentRunResult> {
        val steps = mutableListOf<AgentToolStep>()
        val originalFiles = linkedMapOf<String, String>()
        val stagedFiles = linkedMapOf<String, ProjectFile>()
        val observations = mutableListOf<String>()
        var treePaths: List<String> = emptyList()
        var commitSha: String? = null
        var commitUrl: String? = null
        var lastCommitMessage: String? = null
        var workflowTriggered = false

        fun pushStep(tool: String, label: String): String {
            val id = UUID.randomUUID().toString()
            steps.add(AgentToolStep(id = id, tool = tool, label = label, status = AgentStepStatus.RUNNING))
            onStepUpdate(steps.toList(), label)
            return id
        }

        fun finishStep(id: String, label: String, status: AgentStepStatus) {
            val idx = steps.indexOfFirst { it.id == id }
            if (idx >= 0) {
                steps[idx] = steps[idx].copy(label = label, status = status)
            }
            onStepUpdate(steps.toList(), label)
        }

        val repoName = repoTarget.repo.name
        val owner = repoTarget.repo.owner.login
        val branch = repoTarget.branch
        val token = repoTarget.token

        // Pre-seed the real file tree in step 0 so the agent immediately knows repo structure
        val treeStepId = pushStep("list_files", "Scanning $repoName ($branch)…")
        val initialTreeRes = gitHubRepository.fetchRepoTreePaths(token, owner, repoName, branch)
        initialTreeRes.onSuccess { paths ->
            treePaths = paths
            finishStep(treeStepId, "Listed ${paths.size} files in $repoName", AgentStepStatus.DONE)
            observations.add("TOOL list_files -> ${paths.size} files:\n${paths.take(120).joinToString("\n") { "- $it" }}")
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Failed to read repo tree."
            finishStep(treeStepId, "Couldn't scan $repoName", AgentStepStatus.FAILED)
            return Result.failure(IllegalStateException(msg))
        }

        val recentContextText = buildString {
            recentHistory.takeLast(6).forEach { turn ->
                val who = if (turn.role == "model") "Assistant" else "User"
                val snippet = if (turn.text.length > 2200) {
                    turn.text.take(1500) + "\n...[middle omitted]...\n" + turn.text.takeLast(600)
                } else {
                    turn.text
                }
                appendLine("$who: $snippet")
            }
        }.trim()

        val systemInstruction = """
            You are Studio Mobile Agent API, an autonomous software engineering engine working directly inside the user's connected GitHub repository (${repoTarget.repo.fullName}, branch: $branch).
            You operate in a multi-step tool loop. Respond with EXACTLY ONE JSON action per turn matching the schema.

            Available actions:
            - list_files: refresh the repository file tree.
            - read_file: read a file by relative `path` before modifying it.
            - write_file: create or replace a file at relative `path` with complete, compile-ready `content` (NO placeholders/TODOs/ellipsis).
            - commit_and_push: commit all staged files to branch `$branch` with a short `commit_message`.
            - trigger_apk_build: dispatch the GitHub Actions Android APK build workflow.
            - reply: finish and summarize concisely in `message` what was read, changed, committed, or built.

            Rules:
            1. Always inspect existing code with `read_file` before overwriting an existing file you haven't read yet.
            2. Infer the user's real goal from recent conversation context (e.g. "get the changes done", "apply it", "do it" means execute the exact edits discussed previously and commit/push them).
            3. ${if (autoCommit) "Auto-commit is ON: once all edits are staged, call `commit_and_push`." else "If the user explicitly asks to commit/push/get the changes done/apply/ship, call `commit_and_push` after staging edits; otherwise you may finish with `reply` and leave files staged for review."}
            4. Keep `reply` short, clear, and honest — report only real actions that succeeded in the tool log.
            5. You have a maximum of $maxSteps tool steps.
        """.trimIndent()

        var finalReply: String? = null

        for (stepNumber in 1..maxSteps) {
            val remaining = maxSteps - stepNumber + 1
            val prompt = buildString {
                appendLine("USER GOAL:")
                appendLine(goal)
                if (recentContextText.isNotEmpty()) {
                    appendLine()
                    appendLine("RECENT CONVERSATION CONTEXT:")
                    appendLine(recentContextText)
                }
                appendLine()
                appendLine("STAGED FILES READY TO COMMIT: ${if (stagedFiles.isEmpty()) "none" else stagedFiles.keys.joinToString(", ")}")
                appendLine("COMMITTED SHA: ${commitSha ?: "none"}")
                appendLine("APK BUILD TRIGGERED: $workflowTriggered")
                appendLine("REMAINING STEPS: $remaining (if 1, you MUST choose `reply` or `commit_and_push`)")
                appendLine()
                appendLine("TOOL LOG SO FAR:")
                observations.forEach { appendLine(it); appendLine("---") }
            }

            val jsonRes = geminiRepository.callAgentJson(
                modelSpec = modelSpec,
                systemInstruction = systemInstruction,
                promptText = prompt,
                schema = actionSchema,
                thinkingOption = thinkingOption,
            )

            val rawJson = jsonRes.getOrElse { err ->
                if (err is CancellationException) throw err
                val errId = pushStep("error", "Agent call interrupted")
                finishStep(errId, err.localizedMessage ?: "Agent call failed", AgentStepStatus.FAILED)
                if (stagedFiles.isNotEmpty()) {
                    finalReply = "I hit an error before finishing (${err.localizedMessage ?: "network error"}), but ${stagedFiles.size} staged file(s) are ready below to review and commit."
                    break
                }
                return Result.failure(err)
            }

            val obj = try {
                JSONObject(rawJson)
            } catch (e: Exception) {
                observations.add("ERROR: invalid JSON returned. Return strict JSON matching the schema.")
                continue
            }

            val action = obj.optString("action").trim().lowercase()
            val pathRaw = obj.optString("path").trim()
            val contentRaw = obj.optString("content")
            val commitMsgRaw = obj.optString("commit_message").trim()
            val messageRaw = obj.optString("message").trim()

            when (action) {
                "list_files" -> {
                    val sId = pushStep("list_files", "Refreshing file tree…")
                    gitHubRepository.fetchRepoTreePaths(token, owner, repoName, branch)
                        .onSuccess { paths ->
                            treePaths = paths
                            finishStep(sId, "Listed ${paths.size} files", AgentStepStatus.DONE)
                            observations.add("TOOL list_files -> ${paths.size} files:\n${paths.take(120).joinToString("\n") { "- $it" }}")
                        }
                        .onFailure { err ->
                            finishStep(sId, "Failed to list files", AgentStepStatus.FAILED)
                            observations.add("TOOL list_files ERROR -> ${err.localizedMessage}")
                        }
                }

                "read_file" -> {
                    val cleanPath = RepoAgentHelper.sanitizeRepoPath(pathRaw)
                    if (cleanPath == null) {
                        observations.add("TOOL read_file ERROR -> invalid path '$pathRaw'")
                        continue
                    }
                    val sId = pushStep("read_file", "Reading ${cleanPath.substringAfterLast('/')}…")
                    val cached = originalFiles[cleanPath]
                    if (cached != null) {
                        finishStep(sId, "Read $cleanPath", AgentStepStatus.DONE)
                        observations.add("TOOL read_file($cleanPath) [cached]:\n${cached.take(9000)}")
                    } else {
                        val fetched = gitHubRepository.fetchMultipleFiles(token, owner, repoName, branch, listOf(cleanPath))
                        val fileText = fetched[cleanPath]
                        if (fileText != null) {
                            originalFiles[cleanPath] = fileText
                            finishStep(sId, "Read $cleanPath", AgentStepStatus.DONE)
                            val clipped = if (fileText.length > 10_000) fileText.take(10_000) + "\n// ...[truncated]" else fileText
                            observations.add("TOOL read_file($cleanPath) -> ${fileText.length} chars:\n$clipped")
                        } else {
                            finishStep(sId, "File not found: $cleanPath", AgentStepStatus.FAILED)
                            observations.add("TOOL read_file($cleanPath) ERROR -> file not found or binary.")
                        }
                    }
                }

                "write_file" -> {
                    val cleanPath = RepoAgentHelper.sanitizeRepoPath(pathRaw)
                    if (cleanPath == null || contentRaw.isBlank()) {
                        observations.add("TOOL write_file ERROR -> provide a valid relative `path` and non-empty `content`.")
                        continue
                    }
                    val sId = pushStep("write_file", "Writing ${cleanPath.substringAfterLast('/')}…")
                    val ext = cleanPath.substringAfterLast('.', "txt").lowercase()
                    stagedFiles[cleanPath] = ProjectFile(path = cleanPath, language = ext, content = contentRaw)
                    val change = RepoAgentHelper.computeLineChange(cleanPath, originalFiles[cleanPath], contentRaw)
                    val diffTag = if (change.isNew) "new, +${change.addedLines}" else "+${change.addedLines} / -${change.removedLines}"
                    finishStep(sId, "Staged ${cleanPath.substringAfterLast('/')} ($diffTag)", AgentStepStatus.DONE)
                    observations.add("TOOL write_file($cleanPath) -> staged ($diffTag).")
                }

                "commit_and_push" -> {
                    if (stagedFiles.isEmpty()) {
                        observations.add("TOOL commit_and_push SKIPPED -> no staged files yet. Call `write_file` first.")
                        continue
                    }
                    val commitMessage = commitMsgRaw.ifBlank {
                        RepoAgentHelper.buildCommitMessage(goal, stagedFiles.values.toList())
                    }
                    val sId = pushStep("commit_and_push", "Committing ${stagedFiles.size} file(s) to $repoName…")
                    gitHubRepository.pushFiles(
                        token = token,
                        repo = repoTarget.repo,
                        branch = branch,
                        commitMessage = commitMessage,
                        files = stagedFiles.values.toList(),
                    ).onSuccess { res ->
                        commitSha = res.commitSha
                        commitUrl = res.commitUrl
                        lastCommitMessage = commitMessage
                        finishStep(sId, "Committed ${res.commitSha.take(7)} to $branch", AgentStepStatus.DONE)
                        observations.add("TOOL commit_and_push -> SUCCESS sha=${res.commitSha.take(7)} url=${res.commitUrl}")
                    }.onFailure { err ->
                        finishStep(sId, "Commit failed", AgentStepStatus.FAILED)
                        observations.add("TOOL commit_and_push ERROR -> ${err.localizedMessage}")
                    }
                }

                "trigger_apk_build" -> {
                    val sId = pushStep("trigger_apk_build", "Starting APK build on $repoName…")
                    gitHubRepository.triggerWorkflowDispatch(
                        token = token,
                        owner = owner,
                        repo = repoName,
                        branch = branch,
                        releaseNotes = lastCommitMessage ?: "Studio Mobile Agent build",
                    ).onSuccess {
                        workflowTriggered = true
                        finishStep(sId, "APK build dispatched", AgentStepStatus.DONE)
                        observations.add("TOOL trigger_apk_build -> SUCCESS workflow started.")
                    }.onFailure { err ->
                        finishStep(sId, "APK build trigger failed", AgentStepStatus.FAILED)
                        observations.add("TOOL trigger_apk_build ERROR -> ${err.localizedMessage}")
                    }
                }

                "reply" -> {
                    finalReply = messageRaw.ifBlank {
                        buildDefaultSummary(stagedFiles.size, commitSha, workflowTriggered, repoName, branch)
                    }
                    break
                }

                else -> {
                    observations.add("ERROR: unknown action '$action'. Choose one of the enum actions.")
                }
            }
        }

        val fileChanges = stagedFiles.values.map { pf ->
            RepoAgentHelper.computeLineChange(pf.path, originalFiles[pf.path], pf.content)
        }
        val summary = finalReply ?: buildDefaultSummary(stagedFiles.size, commitSha, workflowTriggered, repoName, branch)

        return Result.success(
            AgentRunResult(
                summary = summary,
                steps = steps.toList(),
                writtenFiles = stagedFiles.values.toList(),
                fileChanges = fileChanges,
                commitMessage = lastCommitMessage ?: stagedFiles.takeIf { it.isNotEmpty() }?.let {
                    RepoAgentHelper.buildCommitMessage(goal, it.values.toList())
                },
                commitSha = commitSha,
                commitUrl = commitUrl,
                workflowTriggered = workflowTriggered,
                repoFullName = repoTarget.repo.fullName,
                repoBranch = branch,
            )
        )
    }

    private fun buildDefaultSummary(
        stagedCount: Int,
        commitSha: String?,
        workflowTriggered: Boolean,
        repoName: String,
        branch: String,
    ): String = when {
        workflowTriggered && commitSha != null ->
            "Done! Committed **$stagedCount file(s)** (`${commitSha.take(7)}`) to `$repoName · $branch` and started your APK build."
        commitSha != null ->
            "Done! Committed **$stagedCount file(s)** (`${commitSha.take(7)}`) to `$repoName · $branch`."
        workflowTriggered ->
            "Started the APK build workflow on `$repoName · $branch`."
        stagedCount > 0 ->
            "Staged **$stagedCount file change(s)** for `$repoName · $branch`. Review the diff below and tap **Commit** when ready."
        else ->
            "Finished scanning `$repoName · $branch` — no files needed to be modified."
    }
}
