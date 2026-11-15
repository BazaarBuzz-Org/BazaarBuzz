package com.example.domain

import com.example.model.BusinessProfile
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.PresenceCategoryScore
import com.example.model.PresenceScoreReport
import com.example.model.RecommendationTarget
import com.example.model.ScoreRecommendation
import com.example.model.SocialPlatform

/**
 * Transparent local scoring engine out of 100 points across 4 categories (25 pts each).
 * Prepared to work seamlessly with Cloud Firestore persisted business metrics in Phase 2.
 */
object PresenceScoringEngine {

    fun evaluate(
        profile: BusinessProfile,
        posts: List<MarketingPost>,
        acknowledgedRecommendationIds: Set<String> = emptySet()
    ): PresenceScoreReport {
        val profileScore = calculateProfileCompletenessScore(profile)
        val consistencyScore = calculateContentConsistencyScore(posts)
        val channelScore = calculateChannelReadinessScore(profile, posts)
        val localScore = calculateLocalVisibilityScore(profile, posts)

        val categories = listOf(
            profileScore,
            consistencyScore,
            channelScore,
            localScore
        )

        val total = categories.sumOf { it.score }.coerceIn(0, 100)
        val rating = when {
            total >= 85 -> "Buzzing Strong"
            total >= 65 -> "Growing Momentum"
            total >= 40 -> "Building Foundation"
            else -> "Getting Started"
        }

        val strengths = buildList {
            if (profile.businessName.isNotBlank() && profile.description.length >= 20) {
                add("Clear business identity and local value proposition")
            }
            if (profile.neighborhoodCity.isNotBlank() && profile.operatingHours.isNotBlank()) {
                add("Customers can see where and when to visit you")
            }
            val scheduledCount = posts.count { it.scheduledDate != null }
            if (scheduledCount >= 2) {
                add("Active content cadence with $scheduledCount posts queued in Planner")
            }
            if (posts.map { it.platform }.distinct().size >= 2) {
                add("Multi-channel coverage across local discovery platforms")
            }
            if (isEmpty()) {
                add("Fresh workspace ready to establish your local brand voice")
            }
        }

        val weaknesses = buildList {
            if (profile.websiteOrHandle.isBlank()) {
                add("Missing website or primary social handle in Business Profile")
            }
            if (profile.targetAudience.isBlank()) {
                add("Target local audience isn't defined yet for tailored messaging")
            }
            if (posts.count { it.scheduledDate != null } < 3) {
                add("Fewer than 3 upcoming posts scheduled for the week")
            }
            if (posts.none { it.platform == SocialPlatform.GOOGLE_BUSINESS }) {
                add("No Google Business Profile updates planned for local map search")
            }
            if (profile.contactPhone.isBlank()) {
                add("No direct customer contact phone saved for local trust")
            }
        }

        val recommendations = buildRecommendations(profile, posts, acknowledgedRecommendationIds)

        return PresenceScoreReport(
            overallScore = total,
            ratingLabel = rating,
            categories = categories,
            strengths = strengths,
            weaknesses = weaknesses,
            recommendations = recommendations
        )
    }

    private fun calculateProfileCompletenessScore(profile: BusinessProfile): PresenceCategoryScore {
        var pts = 0
        if (profile.businessName.isNotBlank()) pts += 6
        if (profile.description.trim().length >= 15) pts += 6
        if (profile.targetAudience.isNotBlank()) pts += 5
        if (profile.operatingHours.isNotBlank()) pts += 4
        if (profile.contactPhone.isNotBlank()) pts += 4
        return PresenceCategoryScore(
            id = "profile_completeness",
            title = "Profile Completeness",
            subtitle = "Core business identity, hours & contact details",
            score = pts.coerceAtMost(25),
            maxScore = 25,
            statusNote = if (pts >= 21) "Well documented" else "Add missing profile fields"
        )
    }

    private fun calculateContentConsistencyScore(posts: List<MarketingPost>): PresenceCategoryScore {
        val savedCount = posts.count { it.isSaved }
        val scheduledCount = posts.count {
            it.scheduledDate != null && it.status != PostStatus.DRAFT
        }
        val pts = (savedCount.coerceAtMost(4) * 3) + (scheduledCount.coerceAtMost(3) * 4) +
            if (posts.any { it.status == PostStatus.READY || it.status == PostStatus.PUBLISHED_LOCAL }) 1 else 0
        return PresenceCategoryScore(
            id = "content_consistency",
            title = "Content Consistency",
            subtitle = "Saved drafts & upcoming scheduled posts",
            score = pts.coerceAtMost(25),
            maxScore = 25,
            statusNote = "$scheduledCount scheduled • $savedCount saved"
        )
    }

    private fun calculateChannelReadinessScore(
        profile: BusinessProfile,
        posts: List<MarketingPost>
    ): PresenceCategoryScore {
        var pts = 0
        if (profile.websiteOrHandle.isNotBlank()) pts += 10
        val distinctPlatforms = posts.map { it.platform }.distinct().size
        pts += (distinctPlatforms.coerceAtMost(3) * 5)
        return PresenceCategoryScore(
            id = "channel_readiness",
            title = "Channel Readiness",
            subtitle = "Social handles & multi-platform content mix",
            score = pts.coerceAtMost(25),
            maxScore = 25,
            statusNote = "$distinctPlatforms active platform formats"
        )
    }

    private fun calculateLocalVisibilityScore(
        profile: BusinessProfile,
        posts: List<MarketingPost>
    ): PresenceCategoryScore {
        var pts = 0
        if (profile.neighborhoodCity.isNotBlank()) pts += 10
        if (posts.any { it.platform == SocialPlatform.GOOGLE_BUSINESS }) pts += 8
        if (profile.operatingHours.isNotBlank() && profile.contactPhone.isNotBlank()) pts += 7
        return PresenceCategoryScore(
            id = "local_visibility",
            title = "Local Visibility Signals",
            subtitle = "Neighborhood focus & Google Business readiness",
            score = pts.coerceAtMost(25),
            maxScore = 25,
            statusNote = if (profile.neighborhoodCity.isNotBlank()) {
                "Targeted to ${profile.neighborhoodCity}"
            } else {
                "Set city or neighborhood"
            }
        )
    }

    private fun buildRecommendations(
        profile: BusinessProfile,
        posts: List<MarketingPost>,
        acknowledgedIds: Set<String>
    ): List<ScoreRecommendation> {
        val items = mutableListOf<ScoreRecommendation>()

        if (profile.completionPercentage < 100) {
            items += ScoreRecommendation(
                id = "rec_complete_profile",
                title = "Complete your business profile details",
                impactLabel = "+12 pts potential",
                description = "Add your operating hours, handle, and audience so posts match your storefront.",
                targetDestination = RecommendationTarget.ONBOARDING,
                isAcknowledged = "rec_complete_profile" in acknowledgedIds
            )
        }

        if (posts.none { it.platform == SocialPlatform.GOOGLE_BUSINESS }) {
            items += ScoreRecommendation(
                id = "rec_google_business",
                title = "Draft a Google Business local update",
                impactLabel = "+8 pts potential",
                description = "Posting weekly offers on Google Business helps nearby shoppers find you on Maps.",
                targetDestination = RecommendationTarget.CONTENT_STUDIO,
                isAcknowledged = "rec_google_business" in acknowledgedIds
            )
        }

        if (posts.count { it.scheduledDate != null } < 4) {
            items += ScoreRecommendation(
                id = "rec_plan_week",
                title = "Schedule at least 4 posts this week",
                impactLabel = "+9 pts potential",
                description = "Consistent spacing across Tuesday, Thursday, and weekend hours boosts recall.",
                targetDestination = RecommendationTarget.PLANNER,
                isAcknowledged = "rec_plan_week" in acknowledgedIds
            )
        }

        items += ScoreRecommendation(
            id = "rec_refresh_offer",
            title = "Create a seasonal weekend spotlight",
            impactLabel = "+6 pts potential",
            description = "Highlight a signature item or bundle in Content Studio and save it to your library.",
            targetDestination = RecommendationTarget.CONTENT_STUDIO,
            isAcknowledged = "rec_refresh_offer" in acknowledgedIds
        )

        return items
    }
}
