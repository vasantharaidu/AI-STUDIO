package com.example.core

import com.example.data.model.GitHubRepo
import com.example.data.model.ProjectFile

data class RepoWorkspaceTarget(
    val token: String,
    val repo: GitHubRepo,
    val branch: String,
)

data class RepoFileChangeSummary(
    val path: String,
    val addedLines: Int,
    val removedLines: Int,
    val isNew: Boolean,
)

/**
 * Token-smart, local helper for repo-aware AI coding inside Build App mode.
 * Selects the most relevant files without extra LLM calls, formats compact context,
 * sanitizes paths before writing back to GitHub, and computes simple line diff stats.
 */
object RepoAgentHelper {

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "into", "add", "fix",
        "make", "create", "build", "update", "change", "edit", "app", "file", "files",
        "please", "want", "need", "like", "use", "using", "new", "mode", "can", "will",
    )

    private val KEY_ENTRY_FILES = listOf(
        "MainActivity.kt",
        "build.gradle.kts",
        "strings.xml",
        "AndroidManifest.xml",
        "App.tsx",
        "App.jsx",
        "index.html",
        "package.json",
        "README.md",
    )

    fun sanitizeRepoPath(rawPath: String): String? {
        val clean = rawPath.trim()
            .replace('\\', '/')
            .trimStart('/')
            .removePrefix("./")
        if (clean.isBlank() || clean.length > 260) return null
        if (clean.contains("..") || clean.contains('\u0000') || clean.contains('\n')) return null
        return clean
    }

    /**
     * Ranks repo file paths locally by keyword match against the user prompt,
     * falling back to key entry/config files so Gemini sees real project structure
     * without wasting tokens on an extra planning call.
     */
    fun pickRelevantFiles(
        prompt: String,
        treePaths: List<String>,
        maxFiles: Int = 5,
    ): List<String> {
        if (treePaths.isEmpty()) return emptyList()
        val keywords = prompt.lowercase()
            .split(Regex("[^a-z0-9_]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()

        val scored = treePaths.map { path ->
            val lowerPath = path.lowercase()
            val fileName = path.substringAfterLast('/')
            val lowerName = fileName.lowercase()
            var score = 0

            // Exact filename or substring match inside prompt
            if (lowerName.substringBeforeLast('.').length >= 4 && prompt.lowercase().contains(lowerName.substringBeforeLast('.'))) {
                score += 12
            }
            for (kw in keywords) {
                if (lowerName.contains(kw)) score += 6
                else if (lowerPath.contains(kw)) score += 3
            }
            if (fileName in KEY_ENTRY_FILES) score += 2
            if (path.startsWith("app/src/main/java/") || path.startsWith("src/")) score += 1
            if (path.endsWith(".md") && fileName != "README.md") score -= 2
            if (path.endsWith("Test.kt") || path.contains("/test/")) score -= 2

            path to score
        }

        val topMatches = scored
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.length })
            .map { it.first }
            .take(maxFiles)

        if (topMatches.isNotEmpty()) return topMatches

        return treePaths
            .sortedBy { p ->
                val idx = KEY_ENTRY_FILES.indexOf(p.substringAfterLast('/'))
                if (idx >= 0) idx else 100
            }
            .take(maxFiles)
    }

    /**
     * Builds a compact, token-efficient snapshot of the repo tree + loaded files.
     */
    fun buildRepoContextPrompt(
        repoFullName: String,
        branch: String,
        treePaths: List<String>,
        fileContents: Map<String, String>,
        maxTotalChars: Int = 18_000,
    ): String = buildString {
        appendLine("## CONNECTED GITHUB REPOSITORY")
        appendLine("Repo: $repoFullName | Branch: $branch")
        appendLine("Total readable files: ${treePaths.size}")
        appendLine()
        appendLine("### File Tree (key paths)")
        treePaths.take(120).forEach { appendLine("- $it") }
        if (treePaths.size > 120) {
            appendLine("- ... (${treePaths.size - 120} more files)")
        }

        if (fileContents.isNotEmpty()) {
            appendLine()
            appendLine("### Loaded Real Files (edit against exact paths & existing imports/APIs)")
            var used = 0
            for ((path, content) in fileContents) {
                val remaining = maxTotalChars - used
                if (remaining < 400) break
                val snippet = if (content.length > remaining) {
                    content.take(remaining) + "\n// ... [truncated for token efficiency]"
                } else {
                    content
                }
                val ext = path.substringAfterLast('.', "").lowercase()
                appendLine("```$ext")
                appendLine("// $path")
                appendLine(snippet)
                appendLine("```")
                used += snippet.length
            }
        }
    }

    fun computeLineChange(path: String, oldContent: String?, newContent: String): RepoFileChangeSummary {
        if (oldContent == null) {
            val count = newContent.lineSequence().count()
            return RepoFileChangeSummary(path = path, addedLines = count, removedLines = 0, isNew = true)
        }
        val oldLines = oldContent.lines()
        val newLines = newContent.lines()
        val oldCounts = oldLines.groupingBy { it }.eachCount().toMutableMap()
        var added = 0
        for (line in newLines) {
            val avail = oldCounts[line] ?: 0
            if (avail > 0) {
                oldCounts[line] = avail - 1
            } else {
                added++
            }
        }
        val removed = oldCounts.values.sum()
        return RepoFileChangeSummary(
            path = path,
            addedLines = added,
            removedLines = removed,
            isNew = false,
        )
    }

    fun buildCommitMessage(userPrompt: String, files: List<ProjectFile>): String {
        val summary = userPrompt.trim()
            .replace('\n', ' ')
            .replace(Regex("\\s+"), " ")
            .take(56)
            .ifBlank { "update ${files.size} file(s)" }
        return "feat(studio): $summary"
    }
}
