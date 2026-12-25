package com.example.core

import com.example.core.ExportCodeLanguage
import com.example.data.model.GeminiModelSpec
import com.example.data.model.ImageAspectOption
import com.example.data.model.ImageSizeOption
import com.example.data.model.OutputMode
import com.example.data.model.SchemaFieldType
import com.example.ui.state.BuildUiState
import com.example.ui.state.ChatBubbleItem

enum class ExportCodeLanguage(val label: String, val extension: String) {
    KOTLIN("Kotlin", "kt"),
    CURL("cURL", "sh"),
    PYTHON("Python", "py"),
    JAVASCRIPT("JS", "mjs"),
}

object StudioCodeExporter {
    fun estimateTokens(text: String): Int {
        if (text.isBlank()) return 0
        return ((text.length + 3) / 4).coerceAtLeast(1)
    }

    fun estimateSessionTokens(state: BuildUiState): Int {
        val sysTok = estimateTokens(state.systemInstruction)
        val histTok = state.messages.filterNot { it.isError }.sumOf { estimateTokens(it.text) }
        val draftTok = estimateTokens(state.promptDraft)
        val filesTok = state.attachedFiles.sumOf { estimateTokens(it.textContent.take(60_000)) }
        return sysTok + histTok + draftTok + filesTok
    }

    fun formatSessionAsMarkdown(
        title: String,
        modelBadge: String,
        messages: List<ChatBubbleItem>,
    ): String = buildString {
        appendLine("# $title")
        appendLine("_Exported from Studio Mobile · Model: ${modelBadge}_")
        appendLine()
        for (msg in messages) {
            val heading = if (msg.role == "user") {
                "## You"
            } else {
                val badge = GeminiModelSpec.byId(msg.modelId.orEmpty()).shortBadge
                val lat = if (msg.latencyMs > 0L) " (${String.format("%.1fs", msg.latencyMs / 1000f)})" else ""
                "## $badge$lat"
            }
            appendLine(heading)
            appendLine(msg.text.ifBlank { if (msg.generatedBitmap != null) "_[Generated Image]_" else "" })
            if (msg.groundingSources.isNotEmpty()) {
                appendLine()
                appendLine("**Sources:**")
                msg.groundingSources.forEach { src ->
                    appendLine("- [${src.title.ifBlank { src.domain }}](${src.uri})")
                }
            }
            appendLine()
        }
    }.trimEnd()

    fun generateSnippet(state: BuildUiState, language: ExportCodeLanguage): String {
        val modelId = state.selectedModel.modelId
        val promptSample = state.promptDraft.trim()
            .ifBlank { state.messages.lastOrNull { it.role == "user" }?.text?.trim().orEmpty() }
            .ifBlank { "Build a clean Material 3 screen for my app." }
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
        val sysClean = state.systemInstruction.trim()
            .replace("\"", "\\\"")
            .replace("\n", "\\n")

        return when (language) {
            ExportCodeLanguage.KOTLIN -> buildKotlinSnippet(state, modelId, sysClean, promptSample)
            ExportCodeLanguage.CURL -> buildCurlSnippet(state, modelId, sysClean, promptSample)
            ExportCodeLanguage.PYTHON -> buildPythonSnippet(state, modelId, sysClean, promptSample)
            ExportCodeLanguage.JAVASCRIPT -> buildJsSnippet(state, modelId, sysClean, promptSample)
        }
    }

    private fun buildKotlinSnippet(
        state: BuildUiState,
        modelId: String,
        sysClean: String,
        promptSample: String,
    ): String = buildString {
        appendLine("import com.google.firebase.Firebase")
        appendLine("import com.google.firebase.ai.ai")
        appendLine("import com.google.firebase.ai.type.*")
        appendLine()
        if (state.selectedModel.isImageModel) {
            appendLine("val model = Firebase.ai.generativeModel(")
            appendLine("    modelName = \"$modelId\",")
            appendLine("    generationConfig = generationConfig {")
            appendLine("        responseModalities = listOf(ResponseModality.IMAGE)")
            val ratioConst = when (state.imageAspectRatio) {
                ImageAspectOption.SQUARE -> "SQUARE_1x1"
                ImageAspectOption.LANDSCAPE_16_9 -> "LANDSCAPE_16x9"
                ImageAspectOption.PORTRAIT_9_16 -> "PORTRAIT_9x16"
                ImageAspectOption.LANDSCAPE_4_3 -> "LANDSCAPE_4x3"
                ImageAspectOption.PORTRAIT_3_4 -> "PORTRAIT_3x4"
            }
            val sizeConst = when (state.imageSize) {
                ImageSizeOption.SIZE_1K -> "SIZE_1K"
                ImageSizeOption.SIZE_2K -> "SIZE_2K"
                ImageSizeOption.SIZE_4K -> "SIZE_4K"
            }
            appendLine("        imageConfig = ImageConfig.builder()")
            appendLine("            .setAspectRatio(AspectRatio.$ratioConst)")
            appendLine("            .setImageSize(ImageSize.$sizeConst)")
            appendLine("            .build()")
            appendLine("    },")
            appendLine(")")
            appendLine()
            appendLine("val response = model.generateContent(\"$promptSample\")")
            appendLine("val bitmap = response.candidates.firstOrNull()")
            appendLine("    ?.content?.parts?.filterIsInstance<ImagePart>()")
            appendLine("    ?.firstOrNull()?.image")
        } else {
            val activeTools = buildList {
                if (state.outputMode == OutputMode.TEXT) {
                    if (state.enableGoogleSearch) add("Tool.googleSearch()")
                    if (state.enableUrlContext) add("Tool.urlContext()")
                    if (state.enableCodeExecution) add("Tool.codeExecution()")
                }
            }
            appendLine("val model = Firebase.ai.generativeModel(")
            appendLine("    modelName = \"$modelId\",")
            appendLine("    generationConfig = generationConfig {")
            appendLine("        temperature = ${String.format("%.2f", state.temperature)}f")
            appendLine("        topP = ${String.format("%.2f", state.topP)}f")
            appendLine("        maxOutputTokens = ${state.maxOutputTokens}")
            if (state.outputMode == OutputMode.JSON) {
                appendLine("        responseMimeType = \"application/json\"")
                if (state.schemaFields.isNotEmpty()) {
                    appendLine("        responseSchema = Schema.obj(")
                    appendLine("            properties = mapOf(")
                    state.schemaFields.forEach { f ->
                        val ctor = when (f.type) {
                            SchemaFieldType.STRING -> "Schema.string()"
                            SchemaFieldType.INTEGER -> "Schema.integer()"
                            SchemaFieldType.DOUBLE -> "Schema.double()"
                            SchemaFieldType.BOOLEAN -> "Schema.boolean()"
                            SchemaFieldType.STRING_LIST -> "Schema.array(items = Schema.string())"
                        }
                        appendLine("                \"${f.name}\" to $ctor,")
                    }
                    appendLine("            ),")
                    appendLine("        )")
                }
            }
            appendLine("        thinkingConfig = thinkingConfig {")
            appendLine("            thinkingLevel = ThinkingLevel.${state.thinkingOption.wireName}")
            appendLine("        }")
            appendLine("    },")
            if (activeTools.isNotEmpty()) {
                appendLine("    tools = listOf(${activeTools.joinToString(", ")}),")
            }
            if (sysClean.isNotBlank()) {
                appendLine("    systemInstruction = content { text(\"$sysClean\") },")
            }
            appendLine(")")
            appendLine()
            appendLine("model.generateContentStream(\"$promptSample\").collect { chunk ->")
            appendLine("    print(chunk.text.orEmpty())")
            appendLine("}")
        }
    }

    private fun buildCurlSnippet(
        state: BuildUiState,
        modelId: String,
        sysClean: String,
        promptSample: String,
    ): String = buildString {
        appendLine("# Replace YOUR_API_KEY with your key stored securely in env")
        appendLine("curl \"https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent\" \\")
        appendLine("  -H \"Content-Type: application/json\" \\")
        appendLine("  -H \"X-goog-api-key: YOUR_API_KEY\" \\")
        appendLine("  -X POST -d '{")
        if (sysClean.isNotBlank()) {
            appendLine("    \"system_instruction\": { \"parts\": [{ \"text\": \"$sysClean\" }] },")
        }
        appendLine("    \"contents\": [{ \"parts\": [{ \"text\": \"$promptSample\" }] }],")
        val toolsJson = buildList {
            if (state.outputMode == OutputMode.TEXT) {
                if (state.enableGoogleSearch) add("{\"google_search\": {}}")
                if (state.enableUrlContext) add("{\"url_context\": {}}")
                if (state.enableCodeExecution) add("{\"code_execution\": {}}")
            }
        }
        if (toolsJson.isNotEmpty()) {
            appendLine("    \"tools\": [${toolsJson.joinToString(", ")}],")
        }
        appendLine("    \"generationConfig\": {")
        appendLine("      \"temperature\": ${String.format("%.2f", state.temperature)},")
        appendLine("      \"topP\": ${String.format("%.2f", state.topP)},")
        appendLine("      \"maxOutputTokens\": ${state.maxOutputTokens}")
        if (state.outputMode == OutputMode.JSON) {
            appendLine("      ,\"responseMimeType\": \"application/json\"")
        }
        appendLine("    }")
        appendLine("  }'")
    }

    private fun buildPythonSnippet(
        state: BuildUiState,
        modelId: String,
        sysClean: String,
        promptSample: String,
    ): String = buildString {
        appendLine("from google import genai")
        appendLine("from google.genai import types")
        appendLine()
        appendLine("client = genai.Client(api_key=\"YOUR_API_KEY\")")
        appendLine()
        appendLine("response = client.models.generate_content(")
        appendLine("    model=\"$modelId\",")
        appendLine("    contents=\"$promptSample\",")
        appendLine("    config=types.GenerateContentConfig(")
        appendLine("        temperature=${String.format("%.2f", state.temperature)},")
        appendLine("        top_p=${String.format("%.2f", state.topP)},")
        appendLine("        max_output_tokens=${state.maxOutputTokens},")
        if (sysClean.isNotBlank()) {
            appendLine("        system_instruction=\"$sysClean\",")
        }
        if (state.outputMode == OutputMode.JSON) {
            appendLine("        response_mime_type=\"application/json\",")
        }
        appendLine("    ),")
        appendLine(")")
        appendLine("print(response.text)")
    }

    private fun buildJsSnippet(
        state: BuildUiState,
        modelId: String,
        sysClean: String,
        promptSample: String,
    ): String = buildString {
        appendLine("import { GoogleGenAI } from \"@google/genai\";")
        appendLine()
        appendLine("const ai = new GoogleGenAI({ apiKey: \"YOUR_API_KEY\" });")
        appendLine()
        appendLine("const response = await ai.models.generateContent({")
        appendLine("  model: \"$modelId\",")
        appendLine("  contents: \"$promptSample\",")
        appendLine("  config: {")
        appendLine("    temperature: ${String.format("%.2f", state.temperature)},")
        appendLine("    topP: ${String.format("%.2f", state.topP)},")
        appendLine("    maxOutputTokens: ${state.maxOutputTokens},")
        if (sysClean.isNotBlank()) {
            appendLine("    systemInstruction: \"$sysClean\",")
        }
        if (state.outputMode == OutputMode.JSON) {
            appendLine("    responseMimeType: \"application/json\",")
        }
        appendLine("  },")
        appendLine("});")
        appendLine("console.log(response.text);")
    }
}
