package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OutputMode
import com.example.data.model.ProjectStack
import com.example.data.model.TemplateCategory
import com.example.data.repository.StudioDbDoc
import com.example.data.repository.StudioRepository
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.ContentCopy
import com.example.ui.icons.outlined.ExpandMore
import com.example.ui.icons.outlined.Storage
import com.example.ui.icons.outlined.Visibility
import com.example.ui.theme.CodeTextStyle
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Live Firestore Database browser mirroring Google AI Studio's Database tab:
 * collection selector with counts, + Add doc, delete, Optimize AI prompt, Settings,
 * and clean JSON document inspection modal.
 */
@Composable
fun DatabaseBrowserPanel(
    repository: StudioRepository,
    onOptimizeWithAi: (summaryPrompt: String) -> Unit,
    onOpenSettings: () -> Unit,
    onFeedback: (String) -> Unit,
    onBackToChat: () -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null,
    onOpenPreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val collections = remember { StudioRepository.ALLOWED_BROWSER_COLLECTIONS }
    var activeCollection by remember { mutableStateOf(collections.first()) }
    var showDropdown by remember { mutableStateOf(false) }
    var docs by remember { mutableStateOf<List<StudioDbDoc>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var inspectingDoc by remember { mutableStateOf<StudioDbDoc?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newDocTitle by remember { mutableStateOf("") }
    var newDocBody by remember { mutableStateOf("") }
    var confirmClearPrompt by remember { mutableStateOf(false) }

    fun refresh(col: String = activeCollection) {
        scope.launch {
            isLoading = true
            errorMessage = null
            repository.listUserCollectionDocs(col)
                .onSuccess { list -> docs = list }
                .onFailure { err -> errorMessage = err.localizedMessage ?: "Couldn't load $col." }
            isLoading = false
        }
    }

    LaunchedEffect(activeCollection) {
        refresh(activeCollection)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (onOpenDrawer != null) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("db_drawer_button"),
                ) {
                    Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                }
            } else {
                IconButton(
                    onClick = onBackToChat,
                    modifier = Modifier.testTag("db_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Chat")
                }
            }
            Spacer(Modifier.weight(1f))
            if (onOpenPreview != null) {
                TextButton(
                    onClick = onOpenPreview,
                    modifier = Modifier.testTag("db_open_preview_button"),
                ) {
                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Preview")
                }
            }
            TextButton(
                onClick = onBackToChat,
                modifier = Modifier.testTag("db_back_to_chat_button"),
            ) {
                Text("Chat")
            }
        }
        // Centered AI Studio-style Database Hero Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Database",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "Powered by",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Outlined.Storage,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Firebase Firestore",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val summary = "Review my Firestore collection `$activeCollection` (${docs.size} document(s)) and suggest concrete schema improvements, composite indexes, and zero-trust security rules."
                        onOptimizeWithAi(summary)
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("db_optimize_button"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Optimize")
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("db_settings_button"),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Settings")
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Collection Picker Row + Add & Delete Icons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box {
                Surface(
                    onClick = { showDropdown = true },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("db_collection_dropdown"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = activeCollection.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${docs.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = "Choose collection",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = showDropdown,
                    onDismissRequest = { showDropdown = false },
                ) {
                    collections.forEach { col ->
                        DropdownMenuItem(
                            text = { Text(col.replaceFirstChar { it.uppercase() }) },
                            onClick = {
                                showDropdown = false
                                activeCollection = col
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    newDocTitle = ""
                    newDocBody = ""
                    showAddDialog = true
                },
                modifier = Modifier.testTag("db_add_doc_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add document")
            }
            IconButton(
                onClick = {
                    if (docs.isNotEmpty()) confirmClearPrompt = true
                    else onFeedback("Collection is already empty.")
                },
                modifier = Modifier.testTag("db_delete_action_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Delete document",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            errorMessage != null -> {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            docs.isEmpty() -> {
                Text(
                    text = "No documents yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(docs, key = { it.id }) { doc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { inspectingDoc = doc }
                                .testTag("db_doc_card_${doc.id}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.displayTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${doc.id} · ${doc.fields.size} fields",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            repository.deleteUserCollectionDoc(activeCollection, doc.id)
                                                .onSuccess {
                                                    onFeedback("Deleted ${doc.displayTitle}")
                                                    refresh()
                                                }
                                                .onFailure { err ->
                                                    onFeedback(err.localizedMessage ?: "Delete failed.")
                                                }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Delete document",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingDoc?.let { doc ->
        val jsonPretty = remember(doc) {
            val obj = JSONObject()
            doc.fields.forEach { (k, v) -> obj.put(k, v ?: JSONObject.NULL) }
            runCatching { obj.toString(2) }.getOrElse { obj.toString() }
        }
        AlertDialog(
            onDismissRequest = { inspectingDoc = null },
            title = { Text(doc.displayTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = jsonPretty,
                        style = CodeTextStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(jsonPretty))
                        onFeedback("Copied document JSON")
                    },
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectingDoc = null }) { Text("Close") }
            },
        )
    }

    if (showAddDialog) {
        val label = activeCollection.removeSuffix("s").replaceFirstChar { it.uppercase() }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New $label document") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newDocTitle,
                        onValueChange = { newDocTitle = it },
                        label = { Text(if (activeCollection == "projects") "App Name" else "Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newDocBody,
                        onValueChange = { newDocBody = it },
                        label = { Text(if (activeCollection == "templates") "Prompt Text" else "Description") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = newDocTitle.isNotBlank(),
                    onClick = {
                        val title = newDocTitle.trim()
                        val body = newDocBody.trim()
                        showAddDialog = false
                        scope.launch {
                            val res = when (activeCollection) {
                                "projects" -> repository.createProject(title, body, ProjectStack.ANDROID)
                                "templates" -> repository.saveTemplate(
                                    existingId = null,
                                    title = title,
                                    category = TemplateCategory.CODING,
                                    promptText = body.ifBlank { title },
                                    systemInstruction = "",
                                    recommendedModel = "gemini-4-hydrogen",
                                    outputMode = OutputMode.TEXT,
                                )
                                else -> repository.saveSessionWithMessages(
                                    sessionId = null,
                                    projectId = null,
                                    title = title,
                                    modelName = "gemini-4-hydrogen",
                                    thinkingOption = com.example.data.model.ThinkingOption.LOW,
                                    systemInstruction = "",
                                    temperature = 0.7,
                                    outputMode = OutputMode.TEXT,
                                    messages = emptyList(),
                                )
                            }
                            res.onSuccess {
                                onFeedback("Added \"$title\" to $activeCollection")
                                refresh()
                            }.onFailure { err ->
                                onFeedback(err.localizedMessage ?: "Failed to add document.")
                            }
                        }
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (confirmClearPrompt) {
        AlertDialog(
            onDismissRequest = { confirmClearPrompt = false },
            title = { Text("Delete latest document?") },
            text = { Text("Deletes \"${docs.firstOrNull()?.displayTitle.orEmpty()}\" from $activeCollection.") },
            confirmButton = {
                Button(
                    onClick = {
                        val target = docs.firstOrNull()
                        confirmClearPrompt = false
                        if (target != null) {
                            scope.launch {
                                repository.deleteUserCollectionDoc(activeCollection, target.id)
                                    .onSuccess {
                                        onFeedback("Deleted ${target.displayTitle}")
                                        refresh()
                                    }
                                    .onFailure { err ->
                                        onFeedback(err.localizedMessage ?: "Delete failed.")
                                    }
                            }
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearPrompt = false }) { Text("Cancel") }
            },
        )
    }
}
