package com.example.data.repository

import com.example.data.model.GeminiModelSpec
import com.example.data.model.OutputMode
import com.example.data.model.PromptTemplate
import com.example.data.model.TemplateCategory

internal fun expandedBlueprintsPart2(): List<PromptTemplate> {
    val kotlinSys = StarterCatalog.systemPresets[1].instruction
    val webSys = StarterCatalog.systemPresets[2].instruction
    val archSys = StarterCatalog.systemPresets[4].instruction
    val designSys = StarterCatalog.systemPresets[6].instruction
    val hydro = GeminiModelSpec.HYDROGEN.modelId
    val flash = GeminiModelSpec.FLASH_38.modelId
    val lite = GeminiModelSpec.FLASH_LITE.modelId

    return listOf(
        // === GAMES (9 more -> 11 total) ===
        PromptTemplate(
            id = "builtin_g_word_puzzle",
            title = "Daily Word & Crossword Mini-Game",
            category = TemplateCategory.GAMES.name,
            promptText = "Build a daily 5-letter word guessing game in Jetpack Compose with flip-tile animations, keyboard state coloring, streak statistics, shareable emoji grid, and dark/light theme support.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_memory_match",
            title = "Neon Card Memory Match Game",
            category = TemplateCategory.GAMES.name,
            promptText = "Create a sleek Memory Match game with 3D card-flip animations, combo multiplier, move counter, difficulty grid picker (4x4, 4x6, 6x6), and best-time tracking.",
            systemInstruction = kotlinSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_snake_modern",
            title = "Modern Minimal Snake with Power-Ups",
            category = TemplateCategory.GAMES.name,
            promptText = "Generate a Compose Canvas Snake game with swipe & D-pad controls, smooth interpolated movement, speed boost/shield power-ups, particle burst on eat, and high-score persistence.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_physics_pong",
            title = "Brick Breaker / Paddle Arcade",
            category = TemplateCategory.GAMES.name,
            promptText = "Architect a 60fps Jetpack Compose Canvas brick-breaker game with drag paddle input, multi-hit bricks, angle-based rebound physics, bonus balls, and level progression.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_number_merge",
            title = "2048-Style Tile Merge Puzzle",
            category = TemplateCategory.GAMES.name,
            promptText = "Build a silky-smooth tile-merge puzzle game with spring slide animations, undo last move, score popups, game-over detection, and swipe gesture handling.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_chess_tactics",
            title = "Chess Tactics & Puzzle Trainer",
            category = TemplateCategory.GAMES.name,
            promptText = "Design a mobile Chess Tactics trainer with interactive 8x8 Compose board, legal move highlight dots, hint reveal, rating counter, and daily puzzle streak.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_idle_tycoon",
            title = "Cozy Idle Clicker / Tycoon Spec",
            category = TemplateCategory.GAMES.name,
            promptText = "Design a balanced game economy, upgrade tree, prestige multiplier formula, offline progress calculator, and UI layout for a cozy mobile idle game themed around [theme].",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_rpg_quest",
            title = "Branching Text Adventure Engine",
            category = TemplateCategory.GAMES.name,
            promptText = "Build a data-driven branching story RPG engine in Kotlin with inventory items, stat checks, choice history, atmospheric card styling, and save-state serialization.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_g_level_design",
            title = "Game Concept & Core Loop Pitch",
            category = TemplateCategory.GAMES.name,
            promptText = "Create a crisp 1-page game design document for [game idea] detailing core 30-second loop, progression hooks, audio/visual style, monetization ethics, and MVP build milestones.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),

        // === DATA (9 more -> 10 total) ===
        PromptTemplate(
            id = "builtin_j_api_models",
            title = "JSON to Kotlin + Moshi Data Classes",
            category = TemplateCategory.DATA.name,
            promptText = "Convert the raw JSON payload below into clean, null-safe Kotlin data classes annotated for Moshi & kotlinx.serialization, with sensible defaults and a brief field doc.\n\n[paste JSON]",
            systemInstruction = kotlinSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_j_invoice_parse",
            title = "Receipt & Invoice Structured Extractor",
            category = TemplateCategory.DATA.name,
            promptText = "Extract vendor name, invoice date, currency, line items (name, qty, price), tax, and total from the following receipt text into strict JSON.\n\n[paste text]",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = flash, outputMode = OutputMode.JSON.name,
        ),
        PromptTemplate(
            id = "builtin_j_feature_spec",
            title = "PRD & Ticket Breakdown JSON",
            category = TemplateCategory.DATA.name,
            promptText = "Transform this product request into structured engineering tickets with title, priority, effortSize, acceptanceCriteria, and dependencies:\n\n[paste request]",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = hydro, outputMode = OutputMode.JSON.name,
        ),
        PromptTemplate(
            id = "builtin_j_sql_queries",
            title = "SQL Schema & Analytics Query Builder",
            category = TemplateCategory.DATA.name,
            promptText = "Design normalized SQL tables, indexes, and 5 analytical queries (retention, top categories, rolling 7-day trend, churn risk, cohort summary) for [domain].",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_j_chart_data",
            title = "Mobile Chart & KPI Metric Blueprint",
            category = TemplateCategory.DATA.name,
            promptText = "Design clean data models, aggregation helpers, and Compose Canvas / Vico chart configurations for tracking [metrics] over day/week/month/year windows.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_j_csv_clean",
            title = "Data Cleaning & Validation Pipeline",
            category = TemplateCategory.DATA.name,
            promptText = "Write a robust CSV/JSON importer and sanitizer in Kotlin that trims whitespace, detects malformed dates/numbers, reports row-level errors, and outputs validated records.",
            systemInstruction = kotlinSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_j_openapi",
            title = "OpenAPI 3.1 YAML Generator",
            category = TemplateCategory.DATA.name,
            promptText = "Generate a complete OpenAPI 3.1 specification for [service] including CRUD endpoints, bearer auth, pagination parameters, error schemas, and realistic request examples.",
            systemInstruction = webSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_j_mock_dataset",
            title = "Realistic Test Fixture JSON Generator",
            category = TemplateCategory.DATA.name,
            promptText = "Generate 10 realistic, diverse sample records in JSON for testing [entity] edge cases including long titles, unicode characters, zero/null optional fields, and boundary dates.",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = lite, outputMode = OutputMode.JSON.name,
        ),
        PromptTemplate(
            id = "builtin_j_sentiment",
            title = "User Feedback Classifier JSON",
            category = TemplateCategory.DATA.name,
            promptText = "Classify the app reviews below into category (Bug/UX/Feature/Praise/Performance), sentiment, urgency score, and concise summary in JSON:\n\n[paste reviews]",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = lite, outputMode = OutputMode.JSON.name,
        ),

        // === AUTOMATION (9 more -> 10 total) ===
        PromptTemplate(
            id = "builtin_ci_pr_checks",
            title = "GitHub PR Lint, Test & Build Gate",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Write a fast GitHub Actions pull-request workflow that runs Gradle unit tests, Android Lint, Kotlin style check, caches dependencies, and fails cleanly with readable summaries.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_signed_aab",
            title = "Play Store Signed AAB Release Flow",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Generate a hardened GitHub Actions workflow that decodes release keystore from repository secrets, bumps versionCode, builds an Android App Bundle (.aab), and archives mapping files.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_web_deploy",
            title = "React/Vite Automated Deploy Pipeline",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Create a GitHub Actions workflow for a TypeScript + Vite web app that installs with npm ci, runs typecheck + tests + production build, and deploys on pushes to main.",
            systemInstruction = webSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_secrets_audit",
            title = "GitHub Repository Secrets Setup Guide",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Generate a clean checklist and bash helper commands to encode keystore files safely, add GitHub Actions Secrets, prevent accidental secret commits in .gitignore, and rotate compromised keys.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_dependabot",
            title = "Automated Dependency & Security Updates",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Write a .github/dependabot.yml config for Gradle, GitHub Actions, and npm with weekly grouped PRs, version cooldowns, and a concise maintainer review checklist.",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_changelog",
            title = "Conventional Commits Auto-Changelog",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Write a bash script and workflow step that reads git log since the previous tag, groups feat/fix/perf/refactor commits cleanly, and generates a crisp Markdown release changelog.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_docker",
            title = "Production Multi-Stage Dockerfile",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Create a minimal, secure multi-stage Dockerfile and docker-compose.yml for [service stack] with non-root user, health checks, small image footprint, and .dockerignore.",
            systemInstruction = webSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_git_recovery",
            title = "Git Rescue & Branch Strategy Guide",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Provide exact safe git commands and workflow rules to handle [describe issue: rebase conflict, accidental commit, detached HEAD, branch sync] without losing work.",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_ci_issue_tpl",
            title = "GitHub Bug & Feature Issue Templates",
            category = TemplateCategory.AUTOMATION.name,
            promptText = "Generate crisp GitHub YAML issue form templates (.github/ISSUE_TEMPLATE/) for Bug Report, Feature Request, and Release Blocker including repro steps and Android version fields.",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),

        // === WRITING (9 more -> 10 total) ===
        PromptTemplate(
            id = "builtin_w_play_store",
            title = "Google Play Store Listing Copy Pack",
            category = TemplateCategory.WRITING.name,
            promptText = "Write policy-compliant Google Play listing copy for [app name]: title (<=30 chars, no buzzwords/emojis), short description (<=80 chars), full description, and screenshot captions.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_release_notes",
            title = "Engaging App Release Notes Writer",
            category = TemplateCategory.WRITING.name,
            promptText = "Turn these technical git commits into friendly, exciting, plain-English release notes grouped into New, Improved, and Fixed:\n\n[paste commits]",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_privacy_policy",
            title = "Plain-English Privacy Policy Draft",
            category = TemplateCategory.WRITING.name,
            promptText = "Draft a clear, transparent privacy policy template for an Android app using [Firebase Auth / Firestore / AI Logic / GitHub token stored locally], noting data deletion and contact email.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_ux_microcopy",
            title = "Sharp In-App UX Microcopy Rewrite",
            category = TemplateCategory.WRITING.name,
            promptText = "Tighten the button labels, dialog headlines, tooltips, and error messages below so they sound calm, human, clear, and scannable on mobile screens:\n\n[paste copy]",
            systemInstruction = designSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_pitch_deck",
            title = "10-Slide Startup Pitch Outline",
            category = TemplateCategory.WRITING.name,
            promptText = "Draft a punchy 10-slide investor/demo pitch outline for [app idea] covering problem, wedge, product demo moments, market size, traction plan, moat, and ask.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_launch_post",
            title = "Product Launch Thread & Announcement",
            category = TemplateCategory.WRITING.name,
            promptText = "Write a launch announcement kit for [product]: concise LinkedIn post, 5-part X/social thread, developer forum summary, and short founder video script.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_tech_spec",
            title = "Engineering RFC / Tech Design Doc",
            category = TemplateCategory.WRITING.name,
            promptText = "Write a structured Engineering Design Doc (RFC) for [feature] covering context, goals/non-goals, architecture diagram text, trade-offs, failure modes, and rollout plan.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_onboarding_email",
            title = "3-Email User Onboarding Sequence",
            category = TemplateCategory.WRITING.name,
            promptText = "Create a warm 3-email onboarding drip for new users of [app]: Welcome & First Win (Day 0), Hidden Power Feature (Day 3), and Feedback Check-in (Day 7).",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_w_translation",
            title = "Android strings.xml Localization Helper",
            category = TemplateCategory.WRITING.name,
            promptText = "Translate the Android strings.xml entries below into [target language] while keeping placeholders (%1\$s, %d), XML escaping, and crisp mobile UI lengths intact:\n\n[paste XML]",
            systemInstruction = kotlinSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),

        // === VISION (9 more -> 10 total) ===
        PromptTemplate(
            id = "builtin_v_screenshot_to_compose",
            title = "Screenshot to Jetpack Compose UI",
            category = TemplateCategory.VISION.name,
            promptText = "Recreate the attached UI screenshot as clean Jetpack Compose Material 3 code with proper Column/Row/LazyColumn structure, spacing, typography hierarchy, and semantic color tokens.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_wireframe_expand",
            title = "Whiteboard Sketch to App Architecture",
            category = TemplateCategory.VISION.name,
            promptText = "Read the attached hand-drawn sketch or wireframe. List every screen, navigation arrow, interactive button, and state model, then generate a starter Compose screen map.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_error_debug",
            title = "Error Screenshot Instant Debugger",
            category = TemplateCategory.VISION.name,
            promptText = "Inspect this attached screenshot of a build error, stack trace, or broken UI. Identify the exact root cause, explain why it happened in 2 sentences, and give the minimal code fix.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_color_extract",
            title = "Image Moodboard to M3 Palette",
            category = TemplateCategory.VISION.name,
            promptText = "Extract a cohesive Material 3 dark & light color scheme inspired by the attached image. Output primary, secondary, tertiary, surface layers, contrast notes, and Color.kt code.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_chart_read",
            title = "Chart & Dashboard Insight Analyst",
            category = TemplateCategory.VISION.name,
            promptText = "Analyze the attached graph, analytics screenshot, or metric table. Highlight trends, anomalies, likely drivers, and 3 concrete actions worth taking next.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_receipt_ocr",
            title = "Photo Receipt Expense Extractor",
            category = TemplateCategory.VISION.name,
            promptText = "Read the attached receipt or bill photo carefully. Extract merchant, date, line items, tax, tip, and total into clean structured JSON suitable for an expense tracker.",
            systemInstruction = "Return valid structured JSON matching the configured schema.",
            recommendedModel = flash, outputMode = OutputMode.JSON.name,
        ),
        PromptTemplate(
            id = "builtin_v_diagram_to_sql",
            title = "ER Diagram Photo to Schema Code",
            category = TemplateCategory.VISION.name,
            promptText = "Convert the attached database/architecture diagram photo into clean Firestore collection specs or SQL CREATE TABLE statements with relationships and indexes.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_design_compare",
            title = "Before/After UI Visual QA Review",
            category = TemplateCategory.VISION.name,
            promptText = "Compare the two attached screen designs for visual polish, alignment, clipping, touch-target density, and text readability. List regressions and praise improvements.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_v_doc_summary",
            title = "Document / Slide Photo Key Takeaways",
            category = TemplateCategory.VISION.name,
            promptText = "Transcribe key points from the attached document, poster, or slide photo and produce a crisp summary, action checklist, and any dates or deadlines shown.",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
    )
}
