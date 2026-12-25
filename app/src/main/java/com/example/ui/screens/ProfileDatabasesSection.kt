package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ProjectIsolationConfig
import com.example.data.model.StudioProject
import com.example.ui.theme.AmberThink
import com.example.ui.theme.EmeraldSync

private const val DB_CONNECTIONS_PREFS = "studio_db_connections"

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileDatabasesTabContent(
    userId: String,
    projects: List<StudioProject>,
    isolationConfigs: Map<String, ProjectIsolationConfig>,
    copiedKey: String?,
    onCopy: (key: String, label: String, value: String) -> Unit,
    onFeedback: (String) -> Unit,
    onOpenDatabasesHub: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(DB_CONNECTIONS_PREFS, Context.MODE_PRIVATE)
    }

    var supabaseUrl by remember(userId) {
        mutableStateOf(prefs.getString("supabase_url_$userId", "").orEmpty())
    }
    var supabaseProjectRef by remember(userId) {
        mutableStateOf(prefs.getString("supabase_ref_$userId", "").orEmpty())
    }
    var neonHost by remember(userId) {
        mutableStateOf(prefs.getString("neon_host_$userId", "").orEmpty())
    }
    var pocketBaseUrl by remember(userId) {
        mutableStateOf(prefs.getString("pocketbase_url_$userId", "").orEmpty())
    }
    var editingEndpoints by remember { mutableStateOf(false) }

    val hasSupabase = supabaseUrl.isNotBlank() || supabaseProjectRef.isNotBlank()
    val hasNeon = neonHost.isNotBlank()
    val hasPocketBase = pocketBaseUrl.isNotBlank()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ProfileSectionHeader(
            icon = Icons.Outlined.CloudQueue,
            title = "4. Supabase & External Databases",
            subtitle = "Save public project URLs & open consoles (no secret keys stored)",
        )

        ProfileCard {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileStatusBadge(label = "Supabase", connected = hasSupabase)
                ProfileStatusBadge(label = "Neon PG", connected = hasNeon)
                ProfileStatusBadge(label = "PocketBase", connected = hasPocketBase)
                ProfileStatusBadge(label = "${projects.size} Isolated Apps", connected = projects.isNotEmpty())
            }

            if (!editingEndpoints) {
                if (hasSupabase || hasNeon || hasPocketBase) {
                    if (supabaseUrl.isNotBlank()) {
                        ProfileCopyRow(
                            label = "Supabase Project URL",
                            value = supabaseUrl,
                            copied = copiedKey == "supa_url",
                            onCopy = { onCopy("supa_url", "Supabase URL", supabaseUrl) },
                            testTag = "profile_copy_supabase_url_button",
                        )
                    }
                    if (supabaseProjectRef.isNotBlank()) {
                        ProfileCopyRow(
                            label = "Supabase Project Ref",
                            value = supabaseProjectRef,
                            copied = copiedKey == "supa_ref",
                            onCopy = { onCopy("supa_ref", "Supabase Ref", supabaseProjectRef) },
                            testTag = "profile_copy_supabase_ref_button",
                        )
                    }
                    if (neonHost.isNotBlank()) {
                        ProfileCopyRow(
                            label = "Neon / Postgres Host",
                            value = neonHost,
                            copied = copiedKey == "neon_host",
                            onCopy = { onCopy("neon_host", "Neon Host", neonHost) },
                            testTag = "profile_copy_neon_host_button",
                        )
                    }
                    if (pocketBaseUrl.isNotBlank()) {
                        ProfileCopyRow(
                            label = "PocketBase Server URL",
                            value = pocketBaseUrl,
                            copied = copiedKey == "pb_url",
                            onCopy = { onCopy("pb_url", "PocketBase URL", pocketBaseUrl) },
                            testTag = "profile_copy_pocketbase_url_button",
                        )
                    }
                } else {
                    Text(
                        text = "Link your Supabase, Neon Postgres, or PocketBase project URL here for quick 1-tap access while keeping API secrets safely inside your server or GitHub Secrets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = { editingEndpoints = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_edit_db_connections_button"),
                    ) {
                        Icon(Icons.Outlined.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasSupabase || hasNeon || hasPocketBase) "Edit Links" else "Add DB Links", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenDatabasesHub,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_open_free_dbs_button"),
                    ) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Free DB Guide", maxLines = 1)
                    }
                }
            } else {
                OutlinedTextField(
                    value = supabaseUrl,
                    onValueChange = { supabaseUrl = it },
                    label = { Text("Supabase Project URL") },
                    placeholder = { Text("https://your-project.supabase.co") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_supabase_url_input"),
                )
                OutlinedTextField(
                    value = supabaseProjectRef,
                    onValueChange = { supabaseProjectRef = it },
                    label = { Text("Supabase Project Ref (optional)") },
                    placeholder = { Text("abcdefghijklmnop") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = neonHost,
                    onValueChange = { neonHost = it },
                    label = { Text("Neon / Postgres Host (no password)") },
                    placeholder = { Text("ep-cool-host.us-east-2.aws.neon.tech") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pocketBaseUrl,
                    onValueChange = { pocketBaseUrl = it },
                    label = { Text("PocketBase URL (optional)") },
                    placeholder = { Text("https://your-app.fly.dev") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Only save public project URLs or hostnames here. Never paste database passwords or service_role keys.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            supabaseUrl = prefs.getString("supabase_url_$userId", "").orEmpty()
                            supabaseProjectRef = prefs.getString("supabase_ref_$userId", "").orEmpty()
                            neonHost = prefs.getString("neon_host_$userId", "").orEmpty()
                            pocketBaseUrl = prefs.getString("pocketbase_url_$userId", "").orEmpty()
                            editingEndpoints = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            prefs.edit()
                                .putString("supabase_url_$userId", supabaseUrl.trim())
                                .putString("supabase_ref_$userId", supabaseProjectRef.trim())
                                .putString("neon_host_$userId", neonHost.trim())
                                .putString("pocketbase_url_$userId", pocketBaseUrl.trim())
                                .apply()
                            editingEndpoints = false
                            onFeedback("Database connections saved on this device.")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_save_db_connections_button"),
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Links")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "QUICK CONSOLES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { uriHandler.openUri("https://supabase.com/dashboard/projects") },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Supabase")
                }
                OutlinedButton(
                    onClick = { uriHandler.openUri("https://console.neon.tech/") },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Neon")
                }
                OutlinedButton(
                    onClick = { uriHandler.openUri("https://pocketbase.io/docs/") },
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PocketBase")
                }
            }
        }

        ProfileSectionHeader(
            icon = Icons.Outlined.Storage,
            title = "Isolated App Databases (${projects.size})",
            subtitle = "Each project uses its own separate DB namespace",
        )

        ProfileCard {
            if (projects.isEmpty()) {
                Text(
                    text = "No apps created yet. When you create an app in Projects, its isolated Room, Firestore, Supabase, PocketBase, or Neon database ID will appear here automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                projects.forEachIndexed { index, project ->
                    val cfg = isolationConfigs[project.id]
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (cfg != null) EmeraldSync.copy(alpha = 0.14f) else AmberThink.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = cfg?.dbMode?.shortLabel ?: "Pending DB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (cfg != null) EmeraldSync else AmberThink,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (cfg != null) {
                            ProfileCopyRow(
                                label = "${cfg.dbMode.title} · ${cfg.dbMode.tierBadge}",
                                value = cfg.dbNamespace,
                                copied = copiedKey == "iso_${project.id}",
                                onCopy = { onCopy("iso_${project.id}", "${project.name} DB ID", cfg.dbNamespace) },
                                testTag = "profile_copy_iso_${project.id}",
                            )
                            if (cfg.customHostOrProjectId.isNotBlank()) {
                                ProfileCopyRow(
                                    label = "Dedicated Target / Project",
                                    value = cfg.customHostOrProjectId,
                                    copied = copiedKey == "iso_host_${project.id}",
                                    onCopy = {
                                        onCopy("iso_host_${project.id}", "${project.name} Target", cfg.customHostOrProjectId)
                                    },
                                    testTag = "profile_copy_iso_host_${project.id}",
                                )
                            }
                        } else {
                            Text(
                                text = "Stack: ${project.stackEnum().shortLabel} · Open Projects to assign an isolated DB.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProfileSectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun ProfileCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            content()
        }
    }
}

@Composable
internal fun ProfileStatusBadge(label: String, connected: Boolean) {
    val tint: Color = if (connected) EmeraldSync else AmberThink
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(tint),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
    }
}

@Composable
internal fun ProfileCopyRow(
    label: String,
    value: String,
    copied: Boolean,
    onCopy: (() -> Unit)?,
    testTag: String,
    revealed: Boolean = true,
    onToggleReveal: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (copied) "$label · Copied!" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (copied) EmeraldSync else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onToggleReveal != null) {
                IconButton(onClick = onToggleReveal) {
                    Icon(
                        imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (revealed) "Hide value" else "Reveal value",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (onCopy != null) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag(testTag),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy $label",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
