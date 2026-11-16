package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AnalyticsSnapshot
import com.example.model.ContentType
import com.example.model.DemoWeeklyReachPoint
import com.example.model.SocialPlatform
import com.example.ui.components.BackendNoticeBanner
import com.example.ui.components.BazaarCard
import com.example.ui.components.BazaarSubScreenTopBar
import com.example.ui.components.DemoDataBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarBlueSoft
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarSage
import com.example.ui.theme.BazaarYellow
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg

@Composable
fun AnalyticsScreen(
    businessName: String,
    analytics: AnalyticsSnapshot,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            BazaarSubScreenTopBar(
                title = "Business Analytics",
                subtitle = businessName.ifBlank { "Local & Demonstration Metrics" },
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // SECTION 1: ACTUAL LOCAL APP DATA
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "Actual Workspace Activity",
                            subtitle = "Measured directly from your app state",
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            label = "LIVE APP DATA",
                            containerColor = StatusSuccessBg,
                            contentColor = StatusSuccessFg
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsMetricTile(
                            label = "Presence Score",
                            value = "${analytics.livePresenceScore}/100",
                            note = "Calculated live",
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsMetricTile(
                            label = "Profile Setup",
                            value = "${analytics.liveProfileCompletion}%",
                            note = "Onboarding data",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsMetricTile(
                            label = "Saved Posts",
                            value = "${analytics.liveSavedPostsCount}",
                            note = "In local library",
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsMetricTile(
                            label = "Planned Posts",
                            value = "${analytics.liveScheduledPostsCount}",
                            note = "Queued in Planner",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsMetricTile(
                            label = "Creative Posters",
                            value = "${analytics.livePosterCount}",
                            note = "Designed in Studio",
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsMetricTile(
                            label = "Ready to Post",
                            value = "${analytics.liveReadyToPostCount}",
                            note = "Verified & ready",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Live Platform Coverage
                item {
                    BazaarCard {
                        Text(
                            text = "Platform Coverage in Workspace",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Actual distribution of your created campaign drafts across local channels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val totalPosts = analytics.liveSavedPostsCount.coerceAtLeast(1)
                        SocialPlatform.entries.forEach { platform ->
                            val count = analytics.livePlatformCounts[platform] ?: 0
                            val share = count.toFloat() / totalPosts
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = platform.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "$count post(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { share },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(MaterialTheme.shapes.small),
                                    color = if (count > 0) MaterialTheme.colorScheme.primary else BazaarBlueSoft,
                                    trackColor = BazaarBlueSoft.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }

                // SECTION 2: CLEARLY LABELED DEMONSTRATION INSIGHTS
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    BackendNoticeBanner(
                        title = "External Social Projections (Demonstration Only)",
                        description = "BazaarBuzz does not invent live social media metrics. The charts below are sample demonstration previews showing how connected platform insights will look once external social APIs and Firestore are integrated."
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sample Reach & Engagement",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        DemoDataBadge()
                    }
                }

                item {
                    BazaarCard(containerColor = BazaarYellow.copy(alpha = 0.22f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Weekly Reach", style = MaterialTheme.typography.labelSmall, color = BazaarOliveMuted)
                                Text(analytics.demoEstimatedWeeklyReach, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Engagement", style = MaterialTheme.typography.labelSmall, color = BazaarOliveMuted)
                                Text(analytics.demoEngagementRate, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BazaarBlue)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Map Views", style = MaterialTheme.typography.labelSmall, color = BazaarOliveMuted)
                                Text(analytics.demoLocalSearchViews, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = "7-Day Demonstration Trend (Sample Benchmark)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        WeeklyReachBarChart(points = analytics.demoWeeklyTrend)
                    }
                }

                item {
                    BazaarCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Demonstration Channel Mix",
                                style = MaterialTheme.typography.titleMedium
                            )
                            DemoDataBadge()
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        analytics.demoChannelMix.forEach { channel ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = channel.platform.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${channel.sharePercent}% share • ${channel.sampleEngagementRate} eng.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BazaarOliveMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { channel.sharePercent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(MaterialTheme.shapes.small),
                                    color = BazaarBlue,
                                    trackColor = BazaarBlueSoft
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun AnalyticsMetricTile(
    label: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier
) {
    BazaarCard(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = note, style = MaterialTheme.typography.labelSmall, color = BazaarBlue)
    }
}

@Composable
private fun WeeklyReachBarChart(points: List<DemoWeeklyReachPoint>) {
    val barPrimaryColor = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val barSlotWidth = size.width / points.size
            val barWidth = barSlotWidth * 0.48f

            points.forEachIndexed { index, point ->
                val clamped = point.relativeValue.coerceIn(0.05f, 1f)
                val barHeight = size.height * clamped
                val left = index * barSlotWidth + (barSlotWidth - barWidth) / 2f
                val top = size.height - barHeight

                drawRoundRect(
                    color = BazaarSage.copy(alpha = 0.45f),
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                drawRoundRect(
                    color = if (clamped >= 0.8f) BazaarBlue else barPrimaryColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}
