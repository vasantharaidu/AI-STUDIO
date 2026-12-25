package com.example.data.repository

import com.example.data.model.GeminiModelSpec
import com.example.data.model.OutputMode
import com.example.data.model.PromptTemplate
import com.example.data.model.TemplateCategory

internal fun expandedBlueprintsPart1(): List<PromptTemplate> {
    val kotlinSys = StarterCatalog.systemPresets[1].instruction
    val webSys = StarterCatalog.systemPresets[2].instruction
    val reviewSys = StarterCatalog.systemPresets[3].instruction
    val archSys = StarterCatalog.systemPresets[4].instruction
    val fbSys = StarterCatalog.systemPresets[5].instruction
    val designSys = StarterCatalog.systemPresets[6].instruction
    val hydro = GeminiModelSpec.HYDROGEN.modelId
    val flash = GeminiModelSpec.FLASH_38.modelId
    val lite = GeminiModelSpec.FLASH_LITE.modelId

    return listOf(
        // === CODING (9 more -> 13 total) ===
        PromptTemplate(
            id = "builtin_c_notes_app",
            title = "Offline-First Notes & Journal App",
            category = TemplateCategory.CODING.name,
            promptText = "Build a Kotlin/Compose Notes & Daily Journal app for [audience]. Include rich tags, markdown preview, full-text search, pinned notes, undo delete snackbar, and clean MVVM architecture with StateFlow.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_weather_app",
            title = "Hyperlocal Weather Dashboard",
            category = TemplateCategory.CODING.name,
            promptText = "Architect a mobile Weather App displaying hourly temperature curve, UV index, wind compass, 7-day forecast cards, saved cities, and Retrofit/Ktor weather client with sealed loading/error states.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_music_player",
            title = "Media3 Audio & Podcast Player",
            category = TemplateCategory.CODING.name,
            promptText = "Generate a complete Jetpack Compose + Media3 ExoPlayer audio player blueprint featuring mini-player bar, expandable now-playing sheet, playback speed toggle, queue list, and background playback service.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_recipe_book",
            title = "Smart Recipe & Meal Planner",
            category = TemplateCategory.CODING.name,
            promptText = "Create a Meal Planner & Recipe app with ingredient checklist, serving size multiplier, step-by-step cook timer, dietary filters, and auto-generated grocery list grouped by aisle.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_chat_app",
            title = "Real-Time Messaging UI + Backend",
            category = TemplateCategory.CODING.name,
            promptText = "Design a real-time chat app blueprint with conversation list, unread badges, typing indicators, grouped message bubbles, image attachments, and reply-to-message state handling.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_react_kanban",
            title = "React Kanban Task Board",
            category = TemplateCategory.CODING.name,
            promptText = "Build a TypeScript + React Kanban board for [team] with drag-and-drop columns, priority labels, due-date filters, keyboard shortcuts, local state persistence, and clean modular components.",
            systemInstruction = webSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_refactor_audit",
            title = "Deep Code Refactor & Bug Audit",
            category = TemplateCategory.CODING.name,
            promptText = "Audit the code I paste below for memory leaks, race conditions, null-safety risks, performance bottlenecks, and architecture smells. Prioritize critical fixes and return the cleaned code.\n\n[paste code]",
            systemInstruction = reviewSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_unit_tests",
            title = "Comprehensive Unit & ViewModel Tests",
            category = TemplateCategory.CODING.name,
            promptText = "Write thorough JUnit + Coroutines Test + Robolectric test cases covering happy paths, empty states, network failures, retries, and edge cases for this class:\n\n[paste class]",
            systemInstruction = kotlinSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_c_perf_guide",
            title = "Compose Recomposition Optimizer",
            category = TemplateCategory.CODING.name,
            promptText = "Inspect this Jetpack Compose screen for unnecessary recompositions, unstable lambda captures, missing LazyColumn keys, and heavy work on the main thread. Provide optimized code and rationale.\n\n[paste composable]",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),

        // === DESIGN (9 more -> 12 total) ===
        PromptTemplate(
            id = "builtin_d_motion_spec",
            title = "Spring Motion & Micro-Interaction Spec",
            category = TemplateCategory.DESIGN.name,
            promptText = "Design a complete Jetpack Compose motion choreography spec for [app type] covering screen transitions, shared element reveals, button press physics, loading shimmer, and haptic timing.",
            systemInstruction = designSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_dark_luxury",
            title = "Luxury Dark Fintech UI System",
            category = TemplateCategory.DESIGN.name,
            promptText = "Craft a dark luxury fintech design system with refined surface layering, crisp tabular numbers, emerald/rose delta badges, card gradients, and accessible contrast ratios. Output Theme.kt & Color.kt.",
            systemInstruction = designSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_empty_states",
            title = "Delightful Empty & Error State Kit",
            category = TemplateCategory.DESIGN.name,
            promptText = "Create 6 reusable Material 3 empty-state and error-state Composables (no internet, empty search, no projects, permission denied, session expired, maintenance) with clear hierarchy and recovery CTAs.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_bottom_sheets",
            title = "Modern Modal Bottom Sheet Patterns",
            category = TemplateCategory.DESIGN.name,
            promptText = "Build 4 polished M3 ModalBottomSheet layouts: filter & sort picker, quick creation form, account/profile switcher, and share/export sheet with 48dp touch targets and edge-to-edge padding.",
            systemInstruction = designSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_adaptive_tablet",
            title = "Foldable & Tablet Adaptive Layout",
            category = TemplateCategory.DESIGN.name,
            promptText = "Refactor a phone-only screen into a responsive Compact/Medium/Expanded Jetpack Compose layout switching cleanly between NavigationBar + single pane and NavigationRail + List-Detail panes.",
            systemInstruction = designSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_profile_hub",
            title = "Creator Profile & Portfolio Screen",
            category = TemplateCategory.DESIGN.name,
            promptText = "Design a standout creator profile page with hero cover gradient, circular avatar badge, follower stats strip, tabbed portfolio grid, and quick-message CTA in Jetpack Compose.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_settings_hub",
            title = "Grouped Settings & Diagnostics UI",
            category = TemplateCategory.DESIGN.name,
            promptText = "Design an ultra-clean Settings screen organized into Account, Appearance, AI Engine, Privacy & Security, and Diagnostics sections with switches, badges, and status indicators.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_a11y_checklist",
            title = "Accessibility & Contrast Audit Plan",
            category = TemplateCategory.DESIGN.name,
            promptText = "Review this UI description for TalkBack semantics, font scaling (200%), 48dp touch targets, color-blind safety, and WCAG AA contrast. Provide concrete Jetpack Compose fixes.\n\n[describe screen]",
            systemInstruction = designSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_d_widget_ui",
            title = "Home Screen Glance Widget Concepts",
            category = TemplateCategory.DESIGN.name,
            promptText = "Propose 3 compact, glanceable Android home-screen widget layouts (small 2x2, medium 4x2, large 4x4) for [app idea] with hierarchy, quick-action buttons, and dark/light adaptation.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),

        // === FIREBASE (9 more -> 12 total) ===
        PromptTemplate(
            id = "builtin_f_pagination",
            title = "Firestore Cursor Pagination + Caching",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Implement scalable Firestore cursor-based pagination (startAfterDocument) in Kotlin using Flow and ViewModel, including pull-to-refresh, offline cache handling, and duplicate prevention.",
            systemInstruction = fbSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_collab_rules",
            title = "Multi-User Workspace Security Rules",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Write zero-trust firestore.rules for a collaborative team workspace with owner/editor/viewer roles, invite tokens, strict field validation, immutable audit fields, and server timestamps.",
            systemInstruction = fbSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_storage_picker",
            title = "Zero-Permission Photo Upload Flow",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Create an Android Photo Picker (PickVisualMedia) + compression + Firebase upload blueprint with live progress bar, retry on failure, and safe deletion rules without broad storage permissions.",
            systemInstruction = fbSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_fcm_push",
            title = "Push Notification Architecture Guide",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Design an Android notification setup covering POST_NOTIFICATIONS runtime permission, notification channels, deep-link routing into Compose screens, and token refresh lifecycle.",
            systemInstruction = fbSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_crash_diag",
            title = "App Check & Auth Troubleshooting Guide",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Generate a step-by-step diagnostic checklist to debug HTTP 403 App Check token errors, SHA-1 mismatches in Google Sign-In, and Firestore PERMISSION_DENIED failures in Android debug vs release APKs.",
            systemInstruction = fbSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_data_migration",
            title = "Firestore Schema Migration Strategy",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Plan a zero-downtime Firestore schema migration from [old structure] to [new structure] with backward-compatible @IgnoreExtraProperties models, dual-read fallback, and rollout verification.",
            systemInstruction = fbSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_offline_sync",
            title = "Conflict-Free Offline Sync Pattern",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Design a robust offline-first write queue and conflict resolution strategy for a Firebase Firestore Android app where users edit documents on flaky mobile connections.",
            systemInstruction = fbSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_remote_config",
            title = "Feature Flags & Staged Rollout Design",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Architect a safe feature-flag system for [app name] supporting instant kill-switches, A/B experiments, minimum-supported-version gates, and graceful defaults when offline.",
            systemInstruction = fbSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_f_delete_account",
            title = "Play-Compliant Account Deletion Flow",
            category = TemplateCategory.FIREBASE.name,
            promptText = "Write a complete Google Play–compliant account deletion flow in Kotlin covering re-authentication, cascading user subcollection cleanup, clearing local tokens/DataStore, and confirmation UX.",
            systemInstruction = fbSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),

        // === ECOMMERCE (9 more -> 11 total) ===
        PromptTemplate(
            id = "builtin_e_checkout_ux",
            title = "One-Tap Checkout & Address Flow",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Design a frictionless mobile checkout flow with promo code validation, shipping speed selector, address autocomplete UI, itemized tax summary, and order confirmation receipt screen.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_food_delivery",
            title = "Food Delivery & Live Order Tracker",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Architect a food delivery mobile app with restaurant discovery carousel, dietary filters, modifier customization sheet, cart drawer, and animated 4-step live delivery tracker.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_booking_app",
            title = "Service & Appointment Booking App",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Build a salon/clinic/consultant booking blueprint featuring calendar slot picker, staff profile cards, reschedule/cancel rules, reminder banner, and booking history.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_sub_paywall",
            title = "Transparent Pro Subscription Screen",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Create an ethical, high-converting mobile Pro subscription screen with clear monthly/annual comparison, feature matrix, restore-purchases button, trial terms, and cancellation clarity.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_inventory_pos",
            title = "Retail Inventory & POS Companion",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Architect a lightweight shop inventory manager with low-stock alerts, barcode scan entry hook, supplier reorder list, daily sales KPIs, and quick stock adjustment steppers.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_marketplace",
            title = "Peer-to-Peer Marketplace Blueprint",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Design a local buy/sell marketplace app with listing creation wizard, photo grid upload, seller trust rating, saved searches, offer negotiation chat, and safety tips.",
            systemInstruction = kotlinSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_order_analytics",
            title = "Merchant Revenue Dashboard (Web)",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Build a React + TypeScript merchant dashboard with GMV chart cards, cohort retention table, refund rate alerts, top SKU leaderboard, and date-range switcher.",
            systemInstruction = webSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_loyalty_rewards",
            title = "Loyalty Points & Referral Program",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Design a loyalty & referral experience with tiered rewards progress ring, redeemable perk cards, shareable invite link generator, and points transaction ledger.",
            systemInstruction = designSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_e_product_copy",
            title = "High-Converting Product Listing Pack",
            category = TemplateCategory.ECOMMERCE.name,
            promptText = "Generate a complete storefront listing kit for [product]: attention headline, 5 benefit bullets, SEO meta description, FAQ objection handlers, and 3 short social ad hooks.",
            systemInstruction = archSys, recommendedModel = lite, outputMode = OutputMode.TEXT.name,
        ),

        // === AI_AGENTS (9 more -> 11 total) ===
        PromptTemplate(
            id = "builtin_a_study_coach",
            title = "Personalized AI Study & Exam Coach",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Design a Gemini-powered study coach app for [subject] that adapts quiz difficulty, generates spaced-repetition flashcards, explains wrong answers step-by-step, and tracks mastery.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_code_mentor",
            title = "Interactive Pair-Programmer Agent",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Create a system prompt, multi-turn conversation template, and tool-style response format for an AI coding mentor that asks clarifying questions, proposes patches, and explains trade-offs.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_meeting_notes",
            title = "Meeting Summarizer & Action Extractor",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Build a prompt + structured JSON workflow that converts raw meeting transcripts into executive summary, key decisions, open questions, and owner-assigned action items with due dates.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_support_bot",
            title = "Customer Support Triage Assistant",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Design a safe customer support assistant for [business] with strict tone rules, knowledge-boundary guardrails, sentiment detection, and clear escalation triggers to human agents.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_prompt_eval",
            title = "Prompt Quality Evaluator & Benchmark",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Evaluate my prompt below on clarity, grounding, ambiguity, edge-case safety, and output formatting. Score each dimension 1–10 and rewrite a sharper production version.\n\n[paste prompt]",
            systemInstruction = reviewSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_resume_coach",
            title = "Resume & Interview Prep Agent",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Build an AI career coach flow that tailors resume bullets to a target job description, runs realistic mock behavioral interviews, and delivers concise STAR-method feedback.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_travel_planner",
            title = "Smart Multi-Day Trip Itinerary Agent",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Create an AI travel planner prompt generating balanced day-by-day itineraries for [destination], respecting budget, travel pace, transit time, rainy-day swaps, and local food picks.",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_workout_coach",
            title = "Adaptive Strength & Cardio Planner",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Design a Gemini fitness planning agent that builds progressive weekly routines around available equipment, session length, injury constraints, and recovery feedback.",
            systemInstruction = archSys, recommendedModel = flash, outputMode = OutputMode.TEXT.name,
        ),
        PromptTemplate(
            id = "builtin_a_multi_agent",
            title = "Multi-Role Architecture Review Council",
            category = TemplateCategory.AI_AGENTS.name,
            promptText = "Simulate a 4-expert review panel (Mobile Architect, Security Engineer, Product Designer, Growth PM) critiquing my app idea below, then synthesize a prioritized v1 roadmap.\n\n[paste app idea]",
            systemInstruction = archSys, recommendedModel = hydro, outputMode = OutputMode.TEXT.name,
        ),
    )
}
