package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppPreferences
import com.example.ui.components.BazaarCard
import com.example.ui.components.SecondaryOutlinedButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarBlueSoft
import com.example.ui.theme.BazaarCream
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarYellow
import com.example.ui.viewmodel.BazaarUiState

@Composable
fun SettingsScreen(
    state: BazaarUiState,
    onEditBusinessProfile: () -> Unit,
    onOpenPresenceScore: () -> Unit,
    onOpenSavedPosts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenPosterStudio: () -> Unit = {},
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onResetDemoWorkspace: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.businessProfile
    val prefs = state.preferences

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Profile & Settings",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Manage your business profile, app preferences & cloud services",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Business & Account Card
            item {
                BazaarCard(containerColor = BazaarYellow.copy(alpha = 0.32f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = if (state.userAccount.isLocalPreviewMode) "LOCAL PREVIEW ACCOUNT" else "AUTHENTICATED ACCOUNT",
                                containerColor = if (state.userAccount.isLocalPreviewMode) BazaarOlive else BazaarBlue,
                                contentColor = BazaarCream
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = profile.businessName.ifBlank { "Business Not Set" },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${profile.category.displayName} • ${profile.neighborhoodCity.ifBlank { "Set location" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.userAccount.fullName.ifBlank { "Business Owner" }} (${state.userAccount.email.ifBlank { "local preview" }})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    SecondaryOutlinedButton(
                        text = "Edit Business Profile (${profile.completionPercentage}%)",
                        icon = Icons.Filled.Edit,
                        testTag = "settings_edit_business_button",
                        onClick = onEditBusinessProfile,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Quick Navigation to Secondary Screens
            item {
                SectionHeader(title = "Workspace Tools")
            }

            item {
                BazaarCard(contentPadding = PaddingValues(6.dp)) {
                    SettingsNavRow(
                        icon = Icons.Filled.Speed,
                        title = "Online Presence Score",
                        subtitle = "Current score: ${state.presenceScore.overallScore}/100",
                        testTag = "settings_open_score_row",
                        onClick = onOpenPresenceScore
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsNavRow(
                        icon = Icons.Filled.Bookmark,
                        title = "Saved Posts Library",
                        subtitle = "${state.savedPosts.size} saved campaign drafts",
                        testTag = "settings_open_saved_row",
                        onClick = onOpenSavedPosts
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsNavRow(
                        icon = Icons.Filled.Image,
                        title = "AI Poster & Flyer Studio",
                        subtitle = "Render multi-format marketing graphics",
                        testTag = "settings_open_poster_studio_row",
                        onClick = onOpenPosterStudio
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                    SettingsNavRow(
                        icon = Icons.Filled.Analytics,
                        title = "Business Analytics",
                        subtitle = "Live workspace activity & projections",
                        testTag = "settings_open_analytics_row",
                        onClick = onOpenAnalytics
                    )
                }
            }

            // App Preferences
            item {
                SectionHeader(title = "Preferences")
            }

            item {
                BazaarCard {
                    PreferenceToggleRow(
                        title = "Weekly Planner Reminders",
                        subtitle = "Nudge when upcoming week has fewer than 3 posts",
                        checked = prefs.weeklyPlannerReminders,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(weeklyPlannerReminders = checked) }
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    PreferenceToggleRow(
                        title = "Auto-Include Local Hashtags",
                        subtitle = "Append neighborhood tags in Content Studio drafts",
                        checked = prefs.autoHashtagsInStudio,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(autoHashtagsInStudio = checked) }
                        }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    PreferenceToggleRow(
                        title = "Dark Theme Preview",
                        subtitle = "Switch between warm cream light & olive dark modes",
                        checked = prefs.useDarkTheme,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(useDarkTheme = checked) }
                        }
                    )
                }
            }

            // Integrated Cloud & AI Services
            item {
                SectionHeader(
                    title = "Integrated Cloud & AI Services",
                    subtitle = "Live Firebase, App Check & Gemini service status"
                )
            }

            items(state.integrationChecklist, key = { it.serviceName }) { item ->
                BazaarCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.serviceName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.purpose,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                        StatusPill(
                            label = item.statusLabel,
                            containerColor = BazaarBlueSoft,
                            contentColor = BazaarBlue
                        )
                    }
                }
            }

            // Workspace Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryOutlinedButton(
                        text = "Restore Sample Shop Data",
                        icon = Icons.Filled.Refresh,
                        testTag = "settings_reset_demo_button",
                        onClick = onResetDemoWorkspace,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SecondaryOutlinedButton(
                        text = "Sign Out to Login",
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        testTag = "settings_sign_out_button",
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = BazaarBlue)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("→", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}
