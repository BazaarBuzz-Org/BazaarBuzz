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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RecommendationTarget
import com.example.ui.components.AccentActionButton
import com.example.ui.components.BazaarCard
import com.example.ui.components.BazaarGradientHeroCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PostStatusBadge
import com.example.ui.components.PresenceScoreGauge
import com.example.ui.components.PrimaryActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarBlueSoft
import com.example.ui.theme.BazaarCream
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarSage
import com.example.ui.theme.BazaarYellow
import com.example.ui.viewmodel.BazaarUiState

@Composable
fun DashboardScreen(
    state: BazaarUiState,
    onOpenPresenceScore: () -> Unit,
    onOpenContentStudio: () -> Unit,
    onOpenPosterStudio: () -> Unit = {},
    onOpenPlanner: () -> Unit,
    onOpenSavedPosts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBusinessProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.businessProfile
    val ownerFirstName = state.userAccount.fullName.substringBefore(" ").ifBlank { "there" }
    val businessTitle = profile.businessName.ifBlank { "Your Local Business" }
    val upcoming = state.upcomingPlannedPosts.take(3)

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
            // Welcome & Business Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hello, $ownerFirstName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = businessTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.neighborhoodCity.isNotBlank()) {
                            Text(
                                text = "${profile.category.displayName} • ${profile.neighborhoodCity}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = BazaarYellow,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = BazaarOlive,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Local",
                                style = MaterialTheme.typography.labelSmall,
                                color = BazaarOlive
                            )
                        }
                    }
                }
            }

            // Online Presence Score Hero Card
            item {
                BazaarGradientHeroCard(
                    onClick = onOpenPresenceScore,
                    modifier = Modifier.testTag("dashboard_presence_score_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        PresenceScoreGauge(
                            score = state.presenceScore.overallScore,
                            size = 104.dp,
                            strokeWidth = 10.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = state.presenceScore.ratingLabel,
                                containerColor = BazaarCream.copy(alpha = 0.85f),
                                contentColor = BazaarOlive
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Online Presence Score",
                                style = MaterialTheme.typography.titleLarge,
                                color = BazaarOlive
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Transparent 4-pillar score. Tap to inspect breakdown & tips.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BazaarOlive.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Quick Metrics Grid: Profile Completion & Saved Posts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BazaarCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_profile_completion_card"),
                        onClick = onOpenBusinessProfile,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "Profile Setup",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${profile.completionPercentage}%",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { profile.completionPercentage / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(MaterialTheme.shapes.small),
                            color = BazaarBlue,
                            trackColor = BazaarBlueSoft
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (profile.completionPercentage >= 100) "Complete" else "Tap to finish",
                            style = MaterialTheme.typography.labelSmall,
                            color = BazaarBlue
                        )
                    }

                    BazaarCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_saved_posts_card"),
                        onClick = onOpenSavedPosts,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmark,
                                contentDescription = null,
                                tint = BazaarBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Saved Posts",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${state.savedPosts.size}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${state.upcomingPlannedPosts.size} scheduled in Planner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Open library →",
                            style = MaterialTheme.typography.labelSmall,
                            color = BazaarBlue
                        )
                    }
                }
            }

            // Quick Access to AI Content Studio & Analytics Shortcut
            item {
                BazaarCard(
                    containerColor = BazaarOlive,
                    borderColor = BazaarOlive
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = "CONTENT STUDIO",
                                containerColor = BazaarYellow,
                                contentColor = BazaarOlive,
                                icon = Icons.Filled.AutoAwesome
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Craft today's neighborhood post",
                                style = MaterialTheme.typography.titleLarge,
                                color = BazaarCream
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose platform, tone, and offer to compose an editable campaign draft.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BazaarCream.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccentActionButton(
                            text = "Open Content Studio",
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            testTag = "dashboard_open_studio_button",
                            onClick = onOpenContentStudio,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = onOpenAnalytics,
                            shape = MaterialTheme.shapes.medium,
                            color = BazaarCream.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("dashboard_open_analytics_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Analytics,
                                    contentDescription = "Open Analytics",
                                    tint = BazaarYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Insights",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BazaarCream
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated AI Poster Studio Card
            item {
                BazaarCard(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            StatusPill(
                                label = "POSTER STUDIO",
                                containerColor = BazaarYellow,
                                contentColor = BazaarOlive,
                                icon = Icons.Filled.Image
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "AI Poster & Flyer Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Render multi-format graphics (1:1, 4:5, 9:16, 3:4) with Gemini design concepts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PrimaryActionButton(
                        text = "Open Poster Studio",
                        icon = Icons.Filled.Image,
                        testTag = "dashboard_open_poster_studio_button",
                        onClick = onOpenPosterStudio,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Upcoming Planned Posts Section
            item {
                SectionHeader(
                    title = "Upcoming Planned Posts",
                    subtitle = "Next scheduled items from your Content Planner",
                    actionLabel = "Planner",
                    onActionClick = onOpenPlanner
                )
            }

            if (upcoming.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.CalendarMonth,
                        title = "No upcoming posts scheduled",
                        message = "Draft a post in Content Studio or tap Planner to schedule your week.",
                        actionLabel = "Schedule a Post",
                        onActionClick = onOpenPlanner
                    )
                }
            } else {
                items(upcoming, key = { it.id }) { post ->
                    BazaarCard(
                        onClick = onOpenPlanner,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlatformBadge(platform = post.platform)
                                PostStatusBadge(status = post.status)
                            }
                            Text(
                                text = "${post.scheduledDate?.shortLabel() ?: ""} • ${post.scheduledTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Improvement Recommendations
            item {
                SectionHeader(
                    title = "Top Recommendations",
                    subtitle = "High-impact actions to lift your score",
                    actionLabel = "Score Details",
                    onActionClick = onOpenPresenceScore
                )
            }

            items(state.presenceScore.recommendations.take(3), key = { it.id }) { rec ->
                BazaarCard(
                    onClick = {
                        when (rec.targetDestination) {
                            RecommendationTarget.ONBOARDING -> onOpenBusinessProfile()
                            RecommendationTarget.CONTENT_STUDIO -> onOpenContentStudio()
                            RecommendationTarget.PLANNER -> onOpenPlanner()
                            RecommendationTarget.SAVED_POSTS -> onOpenSavedPosts()
                        }
                    },
                    containerColor = if (rec.isAcknowledged) {
                        BazaarSage.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (rec.isAcknowledged) Icons.Filled.CheckCircle else Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = if (rec.isAcknowledged) BazaarOlive else BazaarBlue,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rec.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(
                                    label = rec.impactLabel,
                                    containerColor = BazaarYellow,
                                    contentColor = BazaarOlive
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = rec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
