package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.Forum
import com.example.ui.icons.outlined.History
import com.example.ui.icons.outlined.Image
import com.example.ui.icons.outlined.Key
import com.example.ui.icons.outlined.LibraryBooks
import com.example.ui.icons.outlined.NewReleases
import com.example.ui.icons.outlined.RocketLaunch
import com.example.ui.icons.outlined.Storage
import com.example.ui.icons.outlined.Visibility
import com.example.ui.icons.outlined.Widgets

/**
 * Side Navigation Drawer modeled directly after Google AI Studio's mobile drawer:
 * EXPLORE (Playground, Images, History) · BUILD (+ New app, My apps, Gallery) ·
 * MANAGE (GitHub, Database, Updates) + quick icon footer & user avatar.
 */
@Composable
fun StudioSideDrawerContent(
    userDisplayName: String?,
    userPhotoUrl: String?,
    hasUpdateBadge: Boolean,
    activeRouteKey: String,
    onClose: () -> Unit,
    onOpenPlayground: () -> Unit,
    onOpenImages: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewApp: () -> Unit,
    onOpenMyApps: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenGitHub: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenDatabase: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenArcade: () -> Unit = {},
    onShareApp: () -> Unit = {},
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(300.dp)
            .fillMaxHeight()
            .testTag("studio_side_drawer"),
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Drawer Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Studio Mobile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close drawer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
            ) {
                DrawerSectionLabel("EXPLORE")
                DrawerItemRow(
                    icon = Icons.Outlined.Forum,
                    label = "Playground",
                    selected = activeRouteKey == "chat",
                    onClick = { onClose(); onOpenPlayground() },
                    testTag = "drawer_playground",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.Image,
                    label = "Images",
                    selected = activeRouteKey == "images",
                    onClick = { onClose(); onOpenImages() },
                    testTag = "drawer_images",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.History,
                    label = "History",
                    selected = false,
                    onClick = { onClose(); onOpenHistory() },
                    testTag = "drawer_history",
                )

                Spacer(Modifier.height(10.dp))
                DrawerSectionLabel("BUILD")
                Surface(
                    onClick = { onClose(); onNewApp() },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .testTag("drawer_new_app"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "New app",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                DrawerItemRow(
                    icon = Icons.Outlined.Widgets,
                    label = "My apps",
                    selected = activeRouteKey == "projects",
                    onClick = { onClose(); onOpenMyApps() },
                    testTag = "drawer_my_apps",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.LibraryBooks,
                    label = "Gallery & Blueprints",
                    selected = activeRouteKey == "prompts",
                    onClick = { onClose(); onOpenGallery() },
                    testTag = "drawer_gallery",
                )

                Spacer(Modifier.height(10.dp))
                DrawerSectionLabel("MANAGE")
                DrawerItemRow(
                    icon = Icons.Outlined.Code,
                    label = "GitHub Repos",
                    selected = activeRouteKey == "github",
                    onClick = { onClose(); onOpenGitHub() },
                    testTag = "drawer_github",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.Storage,
                    label = "Database",
                    selected = activeRouteKey == "database",
                    onClick = { onClose(); onOpenDatabase() },
                    testTag = "drawer_database",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.NewReleases,
                    label = if (hasUpdateBadge) "App Updates ●" else "App Updates",
                    selected = activeRouteKey == "updates",
                    onClick = { onClose(); onOpenUpdates() },
                    testTag = "drawer_updates",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.Visibility,
                    label = "Preview",
                    selected = activeRouteKey == "preview",
                    onClick = { onClose(); onOpenPreview() },
                    testTag = "drawer_preview",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.RocketLaunch,
                    label = "Arcade (12 Games)",
                    selected = false,
                    onClick = { onClose(); onOpenArcade() },
                    testTag = "drawer_arcade",
                )
                DrawerItemRow(
                    icon = Icons.Outlined.Share,
                    label = "Share app",
                    selected = false,
                    onClick = { onClose(); onShareApp() },
                    testTag = "drawer_share_app",
                )
            }

            // Bottom Footer (icons + user avatar)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                IconButton(onClick = { onClose(); onOpenUpdates() }) {
                    Icon(Icons.Outlined.NewReleases, contentDescription = "Updates", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { onClose(); onOpenSettings() }) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { onClose(); onOpenSearch() }) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search apps", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = { onClose(); onOpenGitHub() }) {
                    Icon(Icons.Outlined.Key, contentDescription = "Tokens & keys", modifier = Modifier.size(19.dp))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClose(); onOpenSettings() }
                    .padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 14.dp),
            ) {
                AvatarActionButton(
                    photoUrl = userPhotoUrl,
                    displayName = userDisplayName,
                    onClick = { onClose(); onOpenSettings() },
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Studio User",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "AGENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun DrawerItemRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    if (!enabled) return
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
