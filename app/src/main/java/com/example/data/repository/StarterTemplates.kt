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
        SystemPreset(
            id = "firebase_arch",
            label = "Firebase + Auth",
            instruction = "You are a Firebase & Android security architect. Design Firestore schemas, zero-trust security rules, Google Sign-In via Credential Manager, and Firebase AI Logic + App Check setups.",
        ),
        SystemPreset(
            id = "ui_designer",
            label = "M3 Designer",
            instruction = "You are a principal product designer. Focus on Material 3 Expressive typography, generous spacing, visual hierarchy, dark/light tokens, accessibility, and motion polish.",
        ),
    )

    val quickPrompts: List<Pair<String, String>> = listOf(
        "Full Android App" to "Generate a complete multi-file Jetpack Compose app blueprint with navigation, ViewModel, UiState, Material 3 theme, and Firestore repository.",
        "Firebase Setup" to "Design a secure Firestore schema, zero-trust firestore.rules, and Google Sign-In Credential Manager setup for a multi-user Android app.",
        "Design System" to "Propose a bold Material 3 Expressive color palette, Google Font pairing, spacing scale, and card component hierarchy for a modern mobile app.",
        "SaaS Web App" to "Build a responsive React + TypeScript SaaS dashboard with sidebar nav, analytics cards, pricing table, and clean API layer.",
        "E-Commerce" to "Create a mobile shopping app flow with hero banners, product grid, filter chips, cart drawer, and checkout summary in Jetpack Compose.",
        "AI Agent Flow" to "Design a multi-step Gemini AI assistant with system prompt, structured JSON output schema, streaming UI, and error failover.",
        "GitHub CI/CD" to "Create a GitHub Actions workflow that builds a signed Android APK, restores secrets, generates a changelog, and publishes a release.",
        "JSON Schema" to "Extract structured release notes with title, version, breakingChanges, and highlights for an app launch.",
    )

    val builtInTemplates: List<PromptTemplate> = listOf(
        PromptTemplate(
            id = "builtin_compose_screen",
            title = "Compose M3 Full Screen Blueprint",
            category = TemplateCategory.CODING.name,
            promptText = "Design a production-grade Jetpack Compose Material 3 screen for [describe feature]. Include UiState sealed interface, ViewModel with StateFlow, empty/error states, 48dp touch targets, and labeled code blocks with file paths.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_fitness_tracker",
            title = "Fitness & Habit Tracker App",
            category = TemplateCategory.CODING.name,
            promptText = "Architect a complete mobile Habit & Workout Tracker app with daily streaks, ring progress charts, reminder toggles, quick log sheet, and cloud-synced history. Output file-by-file Kotlin/Compose code.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_finance_budget",
            title = "Personal Finance & Expense Vault",
            category = TemplateCategory.CODING.name,
            promptText = "Build a clean Budget & Expense Tracker blueprint with monthly spending breakdown, category chips, recurring bills, CSV export, and dark-first dashboard cards.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_api_spec",
            title = "REST API & Backend Blueprint",
            category = TemplateCategory.CODING.name,
            promptText = "Create an OpenAPI-style endpoint specification and server handler boilerplate for [resource] with request/response payloads, status codes, pagination, rate limiting, and auth middleware.",
            systemInstruction = systemPresets[2].instruction,
            recommendedModel = GeminiModelSpec.FLASH_38.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_design_tokens",
            title = "M3 Expressive Color & Type System",
            category = TemplateCategory.DESIGN.name,
            promptText = "Propose a cohesive dark-first Material 3 Expressive color palette, surface elevation tokens, and Google Font pairing for a [domain] mobile app. Include hex codes, contrast rationale, and Theme.kt code.",
            systemInstruction = systemPresets[6].instruction,
            recommendedModel = GeminiModelSpec.FLASH_38.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_bento_dashboard",
            title = "Bento Grid Analytics Dashboard",
            category = TemplateCategory.DESIGN.name,
            promptText = "Design a responsive Bento Grid dashboard UI for [product] with KPI cards, sparkline placeholders, quick-action tiles, and adaptive phone/tablet layout switching.",
            systemInstruction = systemPresets[6].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_onboarding_flow",
            title = "Premium 3-Step Onboarding UI",
            category = TemplateCategory.DESIGN.name,
            promptText = "Create a swipeable 3-screen onboarding carousel with animated page indicators, compelling headlines, skip/continue buttons, and Google Sign-In CTA in Jetpack Compose.",
            systemInstruction = systemPresets[6].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_firebase_rules",
            title = "Firestore Schema + Security Rules",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Design a scalable Cloud Firestore data model and zero-trust firestore.rules for [app idea]. Include user ownership guards, field validation, timestamps, and Kotlin repository CRUD methods.",
            systemInstruction = systemPresets[5].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_google_signin",
            title = "Google Sign-In + Credential Manager",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Write a complete Android Credential Manager Google Sign-In flow (interactive + silent auto sign-in) integrated with Firebase Auth, including SHA-1 diagnostics and clean error handling.",
            systemInstruction = systemPresets[5].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_appcheck_ai",
            title = "Firebase AI Logic + App Check Blueprint",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Generate a complete Firebase AI Logic integration guide with streaming Gemini responses, ThinkingLevel config, failover timeouts, App Check debug/release setup, and GitHub CI token injection.",
            systemInstruction = systemPresets[5].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ecommerce_store",
            title = "Mobile E-Commerce Storefront",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Build a complete storefront app blueprint for [brand/niche] with hero promo carousel, category filter chips, product cards, variant selector, cart badge, and checkout confirmation.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_saas_landing",
            title = "SaaS Web App & Pricing Blueprint",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Generate a conversion-focused SaaS landing page and dashboard skeleton for [product] with hero section, feature grid, interactive pricing toggle, FAQ accordion, and clean TypeScript React components.",
            systemInstruction = systemPresets[2].instruction,
            recommendedModel = GeminiModelSpec.FLASH_38.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ai_copilot",
            title = "Custom AI Assistant / Copilot",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Design a specialized Gemini-powered copilot for [workflow] with persona instructions, memory strategy, streaming chat UI, suggested prompt pills, and safe retry/failover handling.",
            systemInstruction = systemPresets[4].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_app_idea_gen",
            title = "Full App Idea & Blueprint Generator",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Act as a startup product architect. Generate 5 original app ideas for [audience/niche]. For the best one, output a complete build blueprint: core features, screen map, data schema, visual design direction, and starter files.",
            systemInstruction = systemPresets[4].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_canvas_game",
            title = "Compose Canvas Arcade Game",
            category = TemplateCategory.GAMES.name,
            promptText = "Build a smooth 60fps Jetpack Compose Canvas mini-game blueprint for [game concept] with game loop, collision detection, score/high-score state, haptic feedback hooks, and pause/restart overlays.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_quiz_game",
            title = "Interactive Trivia & Flashcards",
            category = TemplateCategory.GAMES.name,
            promptText = "Create an interactive Trivia & Spaced-Repetition Flashcard game with timed rounds, streak multiplier, flip card animation, and category picker using Material 3.",
            systemInstruction = systemPresets[1].instruction,
            recommendedModel = GeminiModelSpec.FLASH_LITE.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_json_extract",
            title = "Structured Task Breakdown JSON",
            category = TemplateCategory.DATA.name,
            promptText = "Break down the following product idea into a milestone JSON payload with summary, complexity, key risks, and actionable tasks:\n\n[paste idea]",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.JSON.name,
        ),
        PromptTemplate(
            id = "builtin_github_ci",
            title = "GitHub Actions APK Release Pipeline",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Generate a hardened GitHub Actions workflow (.github/workflows/android-release.yml) that restores debug.keystore and google-services.json from Actions Secrets, builds a versioned APK, and publishes a GitHub Release with changelog.",
            systemInstruction = systemPresets[4].instruction,
            recommendedModel = GeminiModelSpec.FLASH_38.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_readme",
            title = "GitHub README Generator",
            category = TemplateCategory.WRITING.name,
            promptText = "Write a clean README.md for my repository named [repo-name] that does [purpose]. Include overview, features, tech stack, setup steps, secrets table, and roadmap.",
            systemInstruction = "Output crisp GitHub-flavored Markdown ready to commit directly.",
            recommendedModel = GeminiModelSpec.FLASH_LITE.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ui_audit",
            title = "Screenshot UI & UX Audit",
            category = TemplateCategory.VISION.name,
            promptText = "Inspect this attached mobile screenshot. List the top 5 UX, contrast, spacing, and touch-target improvements, then provide the updated Compose layout code.",
            systemInstruction = "Be specific and practical, focusing on mobile ergonomics and accessibility.",
            recommendedModel = GeminiModelSpec.HYDROGEN.modelId,
            outputMode = OutputMode.TEXT.name,
        ),
    ) + expandedBlueprintsPart1() + expandedBlueprintsPart2()

    private val FENCE_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
    private val UNCLOSED_FENCE_REGEX = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]+)$")
    private val RAW_HTML_DOC_REGEX = Regex("(?is)(<!doctype\\s+html[\\s\\S]*?(?:</html>|$)|<html[\\s>][\\s\\S]*?(?:</html>|$))")
    private val ORPHAN_BACKTICKS_REGEX = Regex("(?m)^\\s*```+\\s*$")

    fun extractCodeBlocks(markdown: String): List<ExtractedCodeBlock> {
        val blocks = mutableListOf<ExtractedCodeBlock>()
        val coveredRanges = mutableListOf<IntRange>()

        for (match in FENCE_REGEX.findAll(markdown)) {
            val rawLang = match.groupValues[1].trim().lowercase().ifBlank { "text" }
            val code = match.groupValues[2].trimEnd()
            if (code.isNotBlank()) {
                val ext = extensionForLanguage(rawLang)
                val guessedName = guessFilename(code, rawLang, blocks.size + 1, ext)
                blocks.add(
                    ExtractedCodeBlock(
                        language = if (rawLang == "text" && looksLikeHtml(code)) "html" else rawLang,
                        suggestedPath = if (rawLang == "text" && looksLikeHtml(code)) "index.html" else guessedName,
                        code = code,
                    )
                )
            }
            coveredRanges.add(match.range)
        }

        // Catch truncated/unclosed trailing code fence (e.g. during streaming or MAX_TOKENS)
        val afterLastClosed = coveredRanges.lastOrNull()?.last?.plus(1) ?: 0
        if (afterLastClosed < markdown.length) {
            val tail = markdown.substring(afterLastClosed)
            val unclosed = UNCLOSED_FENCE_REGEX.find(tail)
            if (unclosed != null) {
                val rawLang = unclosed.groupValues[1].trim().lowercase().ifBlank { "text" }
                val code = unclosed.groupValues[2].replace(ORPHAN_BACKTICKS_REGEX, "").trimEnd()
                if (code.length >= 20) {
                    val effectiveLang = if (rawLang == "text" && looksLikeHtml(code)) "html" else rawLang
                    val ext = extensionForLanguage(effectiveLang)
                    val guessedName = if (effectiveLang == "html") "index.html" else guessFilename(code, effectiveLang, blocks.size + 1, ext)
                    blocks.add(
                        ExtractedCodeBlock(
                            language = effectiveLang,
                            suggestedPath = guessedName,
                            code = code,
                        )
                    )
                    val absStart = afterLastClosed + unclosed.range.first
                    coveredRanges.add(absStart..(afterLastClosed + unclosed.range.last))
                }
            }
        }

        // Catch standalone HTML documents accidentally dumped outside markdown fences
        if (blocks.isEmpty()) {
            for (match in RAW_HTML_DOC_REGEX.findAll(markdown)) {
                val overlaps = coveredRanges.any { it.first <= match.range.last && match.range.first <= it.last }
                if (overlaps) continue
                val code = match.value.replace(ORPHAN_BACKTICKS_REGEX, "").trim()
                if (code.length >= 40) {
                    blocks.add(
                        ExtractedCodeBlock(
                            language = "html",
                            suggestedPath = guessFilename(code, "html", blocks.size + 1, "html"),
                            code = code,
                        )
                    )
                }
            }
        }
        return blocks
    }

    private fun looksLikeHtml(code: String): Boolean {
        val sample = code.trimStart().lowercase().take(240)
        return sample.startsWith("<!doctype html") || sample.startsWith("<html") ||
            (sample.contains("<head") && sample.contains("<body"))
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
