package com.example.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class AppDatabaseMode(
    val shortLabel: String,
    val title: String,
    val tierBadge: String,
    val isolationNote: String,
    val defaultEnvKey: String,
) {
    ROOM_LOCAL(
        shortLabel = "Room DB",
        title = "Dedicated Local Room SQLite",
        tierBadge = "FREE · ON-DEVICE",
        isolationNote = "Creates a private SQLite file strictly inside this app's sandbox — never shared with any other app.",
        defaultEnvKey = "LOCAL_ROOM_DB_NAME",
    ),
    FIRESTORE_SEPARATE(
        shortLabel = "Firestore",
        title = "Separate Firestore Database / Project",
        tierBadge = "FREE SPARK",
        isolationNote = "Uses its own Firebase project or named Firestore DB ID so rules, users & data stay completely isolated.",
        defaultEnvKey = "FIREBASE_DATABASE_ID",
    ),
    SUPABASE_SEPARATE(
        shortLabel = "Supabase",
        title = "Separate Supabase Postgres Project",
        tierBadge = "FREE 500 MB",
        isolationNote = "Gives this app its own Postgres project & Row-Level Security schema with zero shared tables.",
        defaultEnvKey = "SUPABASE_PROJECT_URL",
    ),
    POCKETBASE_SEPARATE(
        shortLabel = "PocketBase",
        title = "Dedicated PocketBase Instance",
        tierBadge = "FREE SELF-HOST",
        isolationNote = "Each app gets its own isolated PocketBase SQLite data directory & auth collection.",
        defaultEnvKey = "POCKETBASE_URL",
    ),
    POSTGRES_SEPARATE(
        shortLabel = "Neon PG",
        title = "Separate Neon / Postgres Database",
        tierBadge = "FREE 0.5 GB",
        isolationNote = "Provisions a dedicated Postgres database/branch for this app only.",
        defaultEnvKey = "DATABASE_URL",
    ),
}

data class ProjectIsolationConfig(
    val projectId: String,
    val dbMode: AppDatabaseMode,
    val dbNamespace: String,
    val customHostOrProjectId: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    fun summaryBadge(): String = "ISOLATED · ${dbMode.shortLabel.uppercase()}"

    fun shortDescription(): String = buildString {
        append("${dbMode.title} · DB ID: $dbNamespace")
        if (customHostOrProjectId.isNotBlank()) append(" ($customHostOrProjectId)")
    }
}

class ProjectIsolationStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(userId: String, config: ProjectIsolationConfig) {
        val key = configKey(userId, config.projectId)
        val json = JSONObject().apply {
            put("projectId", config.projectId)
            put("dbMode", config.dbMode.name)
            put("dbNamespace", config.dbNamespace)
            put("customHostOrProjectId", config.customHostOrProjectId)
            put("createdAtMs", config.createdAtMs)
        }
        prefs.edit().putString(key, json.toString()).apply()

        // Also update index so list views stay quick
        val map = loadAllConfigs(userId).toMutableMap()
        map[config.projectId] = config
        val index = JSONArray()
        map.values.forEach { item ->
            index.put(
                JSONObject().apply {
                    put("projectId", item.projectId)
                    put("dbMode", item.dbMode.name)
                    put("dbNamespace", item.dbNamespace)
                    put("customHostOrProjectId", item.customHostOrProjectId)
                    put("createdAtMs", item.createdAtMs)
                }
            )
        }
        prefs.edit().putString(indexKey(userId), index.toString()).apply()
    }

    fun getConfig(userId: String, projectId: String): ProjectIsolationConfig? {
        val raw = prefs.getString(configKey(userId, projectId), null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            ProjectIsolationConfig(
                projectId = json.optString("projectId", projectId),
                dbMode = AppDatabaseMode.entries.firstOrNull {
                    it.name == json.optString("dbMode")
                } ?: AppDatabaseMode.ROOM_LOCAL,
                dbNamespace = json.optString("dbNamespace", generateDbNamespace("app")),
                customHostOrProjectId = json.optString("customHostOrProjectId", ""),
                createdAtMs = json.optLong("createdAtMs", 0L),
            )
        }.getOrNull()
    }

    fun loadAllConfigs(userId: String): Map<String, ProjectIsolationConfig> {
        val raw = prefs.getString(indexKey(userId), null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val result = linkedMapOf<String, ProjectIsolationConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pid = obj.optString("projectId")
                if (pid.isNotBlank()) {
                    result[pid] = ProjectIsolationConfig(
                        projectId = pid,
                        dbMode = AppDatabaseMode.entries.firstOrNull {
                            it.name == obj.optString("dbMode")
                        } ?: AppDatabaseMode.ROOM_LOCAL,
                        dbNamespace = obj.optString("dbNamespace"),
                        customHostOrProjectId = obj.optString("customHostOrProjectId"),
                        createdAtMs = obj.optLong("createdAtMs", 0L),
                    )
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun removeConfig(userId: String, projectId: String) {
        prefs.edit().remove(configKey(userId, projectId)).apply()
        val map = loadAllConfigs(userId).toMutableMap()
        map.remove(projectId)
        val index = JSONArray()
        map.values.forEach { item ->
            index.put(
                JSONObject().apply {
                    put("projectId", item.projectId)
                    put("dbMode", item.dbMode.name)
                    put("dbNamespace", item.dbNamespace)
                    put("customHostOrProjectId", item.customHostOrProjectId)
                    put("createdAtMs", item.createdAtMs)
                }
            )
        }
        prefs.edit().putString(indexKey(userId), index.toString()).apply()
    }

    // Lightweight activity learner so the Linked-App AI Coach adapts to the user's real goals
    fun recordActivity(userId: String, signal: String) {
        val cleaned = signal.trim().replace(Regex("\\s+"), " ").take(90)
        if (cleaned.length < 4) return
        val existing = getRecentSignals(userId).toMutableList()
        existing.removeAll { it.equals(cleaned, ignoreCase = true) }
        existing.add(0, cleaned)
        val trimmed = existing.take(MAX_SIGNALS)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        prefs.edit().putString(signalsKey(userId), arr.toString()).apply()
    }

    fun getRecentSignals(userId: String): List<String> {
        val raw = prefs.getString(signalsKey(userId), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun configKey(userId: String, projectId: String) = "iso_${userId}_$projectId"
    private fun indexKey(userId: String) = "iso_index_$userId"
    private fun signalsKey(userId: String) = "coach_signals_$userId"

    companion object {
        private const val PREFS_NAME = "studio_project_isolation"
        private const val MAX_SIGNALS = 8

        fun generateDbNamespace(appName: String): String {
            val slug = appName
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(18)
                .ifBlank { "new_app" }
            val suffix = UUID.randomUUID().toString().replace("-", "").take(4)
            return "app_${slug}_$suffix"
        }

        fun buildIsolationManifest(
            projectName: String,
            stackLabel: String,
            config: ProjectIsolationConfig,
        ): String {
            val targetLine = if (config.customHostOrProjectId.isNotBlank()) {
                "- **Dedicated Target / Project ID:** `${config.customHostOrProjectId}`"
            } else {
                "- **Dedicated Target / Project ID:** *(Configure your own separate project ID or host before launch)*"
            }
            return """
                # Isolated Database Blueprint — $projectName

                This app is configured with **strict database isolation** so creating, testing, or updating it **never affects other apps** or any shared pooled database.

                ## Isolation Details
                - **App Name:** $projectName
                - **Stack:** $stackLabel
                - **Database Engine:** ${config.dbMode.title} (${config.dbMode.tierBadge})
                - **Unique Database ID / Namespace:** `${config.dbNamespace}`
                $targetLine
                - **Environment Key:** `${config.dbMode.defaultEnvKey}`

                ## Why Separate?
                ${config.dbMode.isolationNote}

                ## Safe Rules for This App
                1. Never write records to a shared global root collection or pooled default DB.
                2. Prefix all local DB files, tables, and cache keys with `${config.dbNamespace}`.
                3. Keep separate API keys, `google-services.json`, and security rules per app.
                4. When deploying to production, verify `${config.dbMode.defaultEnvKey}` points only to this app's instance.
            """.trimIndent()
        }

        fun isolationSystemPromptSnippet(
            projectName: String,
            config: ProjectIsolationConfig?,
        ): String {
            if (config == null) {
                return "Linked app: $projectName. Always design its database as isolated and standalone (never share a pooled database across apps)."
            }
            val hostPart = if (config.customHostOrProjectId.isNotBlank()) {
                " dedicated target='${config.customHostOrProjectId}'."
            } else {
                ""
            }
            return "Linked app: '$projectName'. STRICT ISOLATION: Use its own separate ${config.dbMode.title} with unique namespace/DB ID '${config.dbNamespace}'. Never mix tables, collections, or credentials with any pooled/shared database or other apps.$hostPart"
        }
    }
}
