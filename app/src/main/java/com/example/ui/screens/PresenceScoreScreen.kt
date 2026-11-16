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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.PresenceScoreReport
import com.example.model.RecommendationTarget
import com.example.ui.components.BackendNoticeBanner
import com.example.ui.components.BazaarCard
import com.example.ui.components.BazaarGradientHeroCard
import com.example.ui.components.BazaarSubScreenTopBar
import com.example.ui.components.PresenceScoreGauge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BazaarBlue
import com.example.ui.theme.BazaarBlueSoft
import com.example.ui.theme.BazaarCream
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarYellow
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg

@Composable
fun PresenceScoreScreen(
    businessName: String,
    report: PresenceScoreReport,
    onNavigateBack: () -> Unit,
    onNavigateTarget: (RecommendationTarget) -> Unit,
    onToggleRecommendationAck: (String) -> Unit
) {
    Scaffold(
        topBar = {
            BazaarSubScreenTopBar(
                title = "Online Presence Score",
                subtitle = businessName.ifBlank { "Transparent Score Breakdown" },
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
                // Main Score Card
                item {
                    BazaarGradientHeroCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            PresenceScoreGauge(
                                score = report.overallScore,
                                size = 124.dp,
                                strokeWidth = 12.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    label = report.ratingLabel,
                                    containerColor = BazaarCream,
                                    contentColor = BazaarOlive
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${report.overallScore} out of 100",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = BazaarOlive,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Calculated transparently from 4 weighted categories (25 pts each) based on your live local profile and planned posts.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BazaarOlive.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Scoring Methodology Card
                item {
                    BazaarCard(containerColor = BazaarYellow.copy(alpha = 0.22f)) {
                        Text(
                            text = "How Your Score is Calculated",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Online Presence Score is evaluated out of 100 points across 4 pillars (25 pts each). It measures storefront profile completeness, weekly planning cadence, multi-channel readiness, and local search visibility signals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• Profile Completeness (25 pts): Business name, description (15+ chars), target audience, operating hours & contact phone.\n• Content Consistency (25 pts): Saved library drafts, scheduled planner posts & active publication readiness.\n• Channel Readiness (25 pts): Public website or primary social handle & multi-channel platform coverage.\n• Local Visibility Signals (25 pts): Neighborhood/city anchor, Google Business local updates & verified hours/contact.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4 Scoring Categories
                item {
                    SectionHeader(
                        title = "Four Scoring Categories",
                        subtitle = "Each pillar contributes up to 25 points"
                    )
                }

                items(report.categories, key = { it.id }) { category ->
                    BazaarCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = category.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = "${category.score} / ${category.maxScore}",
                                containerColor = BazaarYellow,
                                contentColor = BazaarOlive
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { category.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(MaterialTheme.shapes.small),
                            color = if (category.progress >= 0.75f) MaterialTheme.colorScheme.primary else BazaarBlue,
                            trackColor = BazaarBlueSoft
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = category.statusNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Strengths & Weaknesses
                item {
                    SectionHeader(
                        title = "Strengths & Weaknesses",
                        subtitle = "Derived directly from your current inputs"
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BazaarCard(containerColor = StatusSuccessBg.copy(alpha = 0.55f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ThumbUp,
                                    contentDescription = null,
                                    tint = StatusSuccessFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Current Strengths",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusSuccessFg
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            report.strengths.forEach { strength ->
                                Text(
                                    text = "• $strength",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusSuccessFg,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }

                        BazaarCard(containerColor = StatusWarningBg.copy(alpha = 0.5f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = StatusWarningFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Opportunities to Improve",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StatusWarningFg
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            if (report.weaknesses.isEmpty()) {
                                Text(
                                    text = "No major gaps detected in your local profile!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusWarningFg
                                )
                            } else {
                                report.weaknesses.forEach { weakness ->
                                    Text(
                                        text = "• $weakness",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = StatusWarningFg,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Actionable Recommendations
                item {
                    SectionHeader(
                        title = "Improvement Recommendations",
                        subtitle = "Tap an action to boost your score"
                    )
                }

                items(report.recommendations, key = { it.id }) { rec ->
                    BazaarCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleRecommendationAck(rec.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("score_ack_${rec.id}")
                                ) {
                                    Icon(
                                        imageVector = if (rec.isAcknowledged) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = "Mark recommendation reviewed",
                                        tint = if (rec.isAcknowledged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column {
                                    Text(
                                        text = rec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = rec.impactLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BazaarBlue
                                    )
                                }
                            }
                            TextButton(
                                onClick = { onNavigateTarget(rec.targetDestination) },
                                modifier = Modifier.testTag("score_action_${rec.id}")
                            ) {
                                Text("Go →", color = BazaarBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = rec.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 48.dp)
                        )
                    }
                }

                item {
                    BackendNoticeBanner(
                        title = "Transparent Profile Readiness Evaluation",
                        description = "Scores evaluate your actual business profile data, planner scheduling cadence, and local channels. External engagement figures or follower counts are never simulated or guessed."
                    )
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
