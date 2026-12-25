package com.example.data.repository

import androidx.compose.ui.graphics.Color
import org.json.JSONObject

data class ThemePackSpec(
    val id: String,
    val name: String,
    val version: String,
    val tagline: String,
    val fontPairing: String,
    val primaryHex: String,
    val secondaryHex: String,
    val backgroundHex: String,
    val surfaceHex: String,
    val isRemoteUpdate: Boolean = false,
) {
    fun primaryColor(): Color = parseHexSafe(primaryHex, Color(0xFF38BDF8))
    fun secondaryColor(): Color = parseHexSafe(secondaryHex, Color(0xFF818CF8))
    fun backgroundColor(): Color = parseHexSafe(backgroundHex, Color(0xFF090E1A))
    fun surfaceColor(): Color = parseHexSafe(surfaceHex, Color(0xFF152036))

    fun toThemePrompt(): String = """
        Generate a complete Material 3 Jetpack Compose theme package (Color.kt, Type.kt, Theme.kt) inspired by the "$name" theme pack ($version):
        - Vibe: $tagline
        - Primary: $primaryHex
        - Secondary: $secondaryHex
        - Background (dark): $backgroundHex
        - Surface (dark): $surfaceHex
        - Suggested fonts: $fontPairing
        Include balanced light & dark ColorSchemes, accessible WCAG AA contrast ratios, subtle surface elevation tokens, Shapes.kt, and a sample preview Card component.
    """.trimIndent()
}

private fun parseHexSafe(hex: String, fallback: Color): Color = try {
    Color(android.graphics.Color.parseColor(hex.trim()))
} catch (_: IllegalArgumentException) {
    fallback
}

object ThemePackCatalog {
    const val CATALOG_VERSION = "2026.12"
    const val MANIFEST_FILENAME = "theme-packs.json"

    val builtInPacks: List<ThemePackSpec> = listOf(
        ThemePackSpec("tp_obsidian", "Obsidian Studio", "v1.3", "Developer obsidian with electric cyan & indigo", "Space Grotesk + JetBrains Mono", "#38BDF8", "#818CF8", "#090E1A", "#152036"),
        ThemePackSpec("tp_aurora", "Aurora Glass", "v1.2", "Northern emerald glow over deep pine slate", "Plus Jakarta Sans + Inter", "#34D399", "#2DD4BF", "#061412", "#102824"),
        ThemePackSpec("tp_solar", "Solar Sunset", "v1.1", "Warm ember orange paired with crisp rose coral", "Outfit + DM Sans", "#FB923C", "#F43F5E", "#160D0B", "#261713"),
        ThemePackSpec("tp_cyber", "Cyber Neon", "v1.2", "High-energy magenta & electric cyan dark UI", "Syne + JetBrains Mono", "#22D3EE", "#E879F9", "#0B0816", "#1A1330"),
        ThemePackSpec("tp_arctic", "Arctic Minimal", "v1.1", "Crisp glacier blue & icy neutral clarity", "Manrope + Inter", "#60A5FA", "#38BDF8", "#0A1220", "#16243A"),
        ThemePackSpec("tp_gold", "Midnight Gold", "v1.2", "Luxury fintech charcoal with brushed champagne gold", "Playfair Display + Inter", "#FBBF24", "#D97706", "#0D0D0D", "#1E1B16"),
        ThemePackSpec("tp_sakura", "Sakura Atelier", "v1.0", "Soft blossom pink & plum ink on velvety night", "Sora + Nunito Sans", "#F472B6", "#C084FC", "#140D16", "#251829"),
        ThemePackSpec("tp_oceanic", "Oceanic Depth", "v1.1", "Deep marine abyss with bioluminescent teal", "DM Sans + Roboto Mono", "#0EA5E9", "#14B8A6", "#06121E", "#0F2438"),
        ThemePackSpec("tp_emerald_term", "Emerald Terminal", "v1.2", "Hacker-inspired phosphor green & matte carbon", "JetBrains Mono + Inter", "#10B981", "#84CC16", "#07100B", "#112219"),
        ThemePackSpec("tp_sandstone", "Sandstone Editorial", "v1.0", "Warm literary terracotta & cream paper dark accents", "Newsreader + Work Sans", "#E07A5F", "#F2CC8F", "#1A1412", "#2C221E"),
        ThemePackSpec("tp_violet_pulse", "Violet Pulse", "v1.1", "Bold royal violet & electric lime highlights", "Clash Display + Inter", "#A78BFA", "#A3E635", "#0F0C1B", "#1F1936"),
        ThemePackSpec("tp_slate_pro", "Slate Enterprise", "v1.2", "Clean B2B cobalt & neutral steel hierarchy", "Inter + IBM Plex Mono", "#3B82F6", "#64748B", "#0B1120", "#1E293B"),
    )

    fun parseRemoteManifest(jsonText: String): List<ThemePackSpec> {
        return try {
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("packs") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val name = o.optString("name").trim()
                    if (id.isBlank() || name.isBlank()) continue
                    add(
                        ThemePackSpec(
                            id = id,
                            name = name,
                            version = o.optString("version", "v1.0"),
                            tagline = o.optString("tagline", "Remote community theme pack"),
                            fontPairing = o.optString("fontPairing", "Inter + JetBrains Mono"),
                            primaryHex = o.optString("primaryHex", "#38BDF8"),
                            secondaryHex = o.optString("secondaryHex", "#818CF8"),
                            backgroundHex = o.optString("backgroundHex", "#090E1A"),
                            surfaceHex = o.optString("surfaceHex", "#152036"),
                            isRemoteUpdate = true,
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun exportCatalogJson(): String {
        val packsJson = org.json.JSONArray()
        builtInPacks.forEach { p ->
            packsJson.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("version", p.version)
                    put("tagline", p.tagline)
                    put("fontPairing", p.fontPairing)
                    put("primaryHex", p.primaryHex)
                    put("secondaryHex", p.secondaryHex)
                    put("backgroundHex", p.backgroundHex)
                    put("surfaceHex", p.surfaceHex)
                }
            )
        }
        return JSONObject().apply {
            put("catalogVersion", CATALOG_VERSION)
            put("packs", packsJson)
        }.toString(2)
    }
}
