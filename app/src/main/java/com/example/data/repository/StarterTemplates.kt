package com.example.data.repository

import com.example.data.model.ExtractedCodeBlock
import com.example.data.model.GeminiModelSpec
import com.example.data.model.OutputMode
import com.example.data.model.PromptTemplate
import com.example.data.model.SystemPreset
import com.example.data.model.TemplateCategory

object StarterCatalog {
    val systemPresets: List<SystemPreset> = listOf(
        SystemPreset(
            id = "none",
            label = "Default",
            instruction = "",
        ),
        SystemPreset(
            id = "android",
            label = "Kotlin / Compose",
            instruction = "You are a senior Android engineer. Write clean, idiomatic Kotlin with Jetpack Compose and Material 3. Output complete, runnable code blocks with clear file paths.",
        ),
        SystemPreset(
            id = "fullstack",
            label = "Full-Stack Web",
            instruction = "You are a pragmatic full-stack engineer. Provide modern TypeScript, React, and clean API code. Always label code fences with language and concise filenames.",
        ),
        SystemPreset(
            id = "reviewer",
            label = "Code Reviewer",
            instruction = "Review code for correctness, security, edge cases, and performance. Be concise, list actionable issues first, then show the improved patch.",
        ),
        SystemPreset(
            id = "tutor",
            label = "Concise Architect",
            instruction = "Explain technical concepts with crisp bullet points, trade-offs, and one concrete example. Avoid fluff.",
        ),
    )

    val quickPrompts: List<Pair<String, String>> = listOf(
        "Compose UI" to "Build a polished Material 3 Jetpack Compose settings screen with dark/light toggle and profile card.",
        "JSON Schema" to "Extract structured release notes with title, version, breakingChanges, and highlights for an app launch.",
        "Refactor" to "Review a Kotlin repository pattern and suggest clean Coroutines + StateFlow improvements.",
        "GitHub README" to "Write a sharp, modern README.md with features, quickstart, architecture overview, and badges section.",
    )

    val builtInTemplates: List<PromptTemplate> = listOf(
        PromptTemplate(
            id = "builtin_compose_screen",
            title = "Compose M3 Screen",
            category = TemplateCategory.CODING.name,
            promptText = "Design a production-grade Jetpack Compose Material 3 screen for [describe feature]. Include UiState sealed interface, ViewModel stub, empty state, and accessible content descriptions.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_api_spec",
            title = "REST API Blueprint",
            category = TemplateCategory.CODING.name,
            promptText = "Create an OpenAPI-style endpoint specification for [resource] with request/response payloads, status codes, pagination, and auth notes.",
            systemInstruction = systemPresets[2].instruction,
            recommendedModel = GeminiModelSpec.FLASH_38.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_json_extract",
            title = "Structured Task Breakdown",
            category = TemplateCategory.DATA.name,
            promptText = "Break down the following product idea into a milestone JSON payload with summary, complexity, key risks, and actionable tasks:\n\n[paste idea]",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.JSON.name,
        ),
        PromptTemplate(
            id = "builtin_ui_audit",
            title = "Screenshot UI Audit",
            category = TemplateCategory.VISION.name,
            promptText = "Inspect this attached mobile screenshot. List the top 5 UX, contrast, spacing, and touch-target improvements, then provide the updated layout code.",
            systemInstruction = "Be specific and practical, focusing on mobile ergonomics and accessibility.",
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_readme",
            title = "GitHub README Generator",
            category = TemplateCategory.WRITING.name,
            promptText = "Write a clean README.md for my repository named [repo-name] that does [purpose]. Include overview, features, tech stack, setup steps, and roadmap.",
            systemInstruction = "Output crisp GitHub-flavored Markdown ready to commit directly.",
            recommendedModel = GeminiModelSpec.FLASH_LITE.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_design_tokens",
            title = "Color & Type System",
            category = TemplateCategory.DESIGN.name,
            promptText = "Propose a cohesive dark-first Material 3 color palette and Google Font pairing for a [domain] mobile app. Include hex codes and contrast rationale.",
            systemInstruction = systemPresets[4].instruction,
            recommendedModel = GeminiModelSpec.FLASH_38.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
    )

    private val FENCE_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")

    fun extractCodeBlocks(markdown: String): List<ExtractedCodeBlock> {
        return FENCE_REGEX.findAll(markdown).mapIndexedNotNull { idx, match ->
            val rawLang = match.groupValues[1].trim().lowercase().ifBlank { "text" }
            val code = match.groupValues[2].trimEnd()
            if (code.isBlank()) return@mapIndexedNotNull null
            val ext = extensionForLanguage(rawLang)
            val guessedName = guessFilename(code, rawLang, idx + 1, ext)
            ExtractedCodeBlock(
                language = rawLang,
                suggestedPath = guessedName,
                code = code,
            )
        }.toList()
    }

    fun extensionForLanguage(lang: String): String = when (lang.lowercase()) {
        "kotlin", "kt" -> "kt"
        "java" -> "java"
        "javascript", "js" -> "js"
        "typescript", "ts" -> "ts"
        "tsx" -> "tsx"
        "jsx" -> "jsx"
        "python", "py" -> "py"
        "json" -> "json"
        "xml" -> "xml"
        "html" -> "html"
        "css" -> "css"
        "markdown", "md" -> "md"
        "yaml", "yml" -> "yml"
        "sql" -> "sql"
        "bash", "sh", "shell" -> "sh"
        "gradle", "kts" -> "kts"
        "swift" -> "swift"
        "go" -> "go"
        "rust", "rs" -> "rs"
        else -> "txt"
    }

    private fun guessFilename(code: String, lang: String, index: Int, ext: String): String {
        val firstLine = code.lineSequence().firstOrNull()?.trim().orEmpty()
        val commentPath = Regex("(?:^//|^#|^<!--)\\s*([\\w./-]+\\.[a-zA-Z0-9]{1,6})").find(firstLine)
        if (commentPath != null) return commentPath.groupValues[1].trimStart('/')

        val ktClass = Regex("\\b(?:class|object|interface|fun)\\s+([A-Z][A-Za-z0-9_]+)").find(code)
        if (lang in listOf("kotlin", "kt", "java") && ktClass != null) {
            return "src/${ktClass.groupValues[1]}.$ext"
        }
        return when (lang) {
            "markdown", "md" -> if (index == 1) "README.md" else "docs/notes_$index.md"
            "json" -> "schema_$index.json"
            "html" -> "index.html"
            else -> "src/snippet_$index.$ext"
        }
    }
}
