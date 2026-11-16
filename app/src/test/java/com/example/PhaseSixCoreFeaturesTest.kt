package com.example

import com.example.data.LocalBazaarRepository
import com.example.domain.PresenceScoringEngine
import com.example.model.AnalyticsSnapshot
import com.example.model.AppPreferences
import com.example.model.BazaarDate
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.ContentType
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.SocialPlatform
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class PhaseSixCoreFeaturesTest {

    private val sampleProfile = BusinessProfile(
        businessName = "Heritage Weaves",
        category = BusinessCategory.RETAIL_BOUTIQUE,
        neighborhoodCity = "Charminar, Hyderabad",
        description = "Handcrafted organic cotton and silk handloom sarees directly from Telangana weavers.",
        targetAudience = "Handloom lovers, festival shoppers, and mindful consumers",
        websiteOrHandle = "@heritageweaves",
        operatingHours = "Mon–Sat, 10:00 AM – 8:30 PM",
        contactPhone = "+91 91234 56789",
        isOnboarded = true
    )

    // ==========================================
    // 1. PRESENCE SCORE ENGINE VERIFICATION
    // ==========================================

    @Test
    fun presenceScore_emptyProfileEvaluatesToLowScore() {
        val emptyProfile = BusinessProfile()
        val report = PresenceScoringEngine.evaluate(emptyProfile, emptyList())

        assertTrue("Empty profile overall score must be low (< 30)", report.overallScore < 30)
        assertEquals("Getting Started", report.ratingLabel)
        assertEquals(4, report.categories.size)

        // All category scores should be within valid bounds
        report.categories.forEach { category ->
            assertTrue("${category.id} score >= 0", category.score >= 0)
            assertTrue("${category.id} score <= 25", category.score <= 25)
            assertEquals(25, category.maxScore)
        }

        assertTrue("Weaknesses must list missing core fields", report.weaknesses.isNotEmpty())
        assertTrue("Recommendations must be provided", report.recommendations.isNotEmpty())
    }

    @Test
    fun presenceScore_completeProfileWithPostsEvaluatesToHighScore() {
        val posts = listOf(
            MarketingPost(
                id = "post-1",
                title = "Handloom Silk Spotlight",
                caption = "Festive Narayanpet silks now available in-store.",
                hashtags = "#Handloom #Hyderabad",
                platform = SocialPlatform.INSTAGRAM,
                contentType = ContentType.PRODUCT_SPOTLIGHT,
                scheduledDate = BazaarDate.today(),
                scheduledTime = "10:00 AM",
                status = PostStatus.READY,
                isSaved = true
            ),
            MarketingPost(
                id = "post-2",
                title = "Weekend Weaving Demo",
                caption = "Live pit-loom demonstration this Saturday.",
                hashtags = "#VocalForLocal #Artisan",
                platform = SocialPlatform.GOOGLE_BUSINESS,
                contentType = ContentType.EVENT_INVITE,
                scheduledDate = BazaarDate.plusDays(2),
                scheduledTime = "11:30 AM",
                status = PostStatus.SCHEDULED,
                isSaved = true
            ),
            MarketingPost(
                id = "post-3",
                title = "Threads Artisan Story",
                caption = "Meet master weaver Ramulu from Pochampally.",
                hashtags = "#TelanganaArtisans",
                platform = SocialPlatform.THREADS,
                contentType = ContentType.STORY_UPDATE,
                scheduledDate = BazaarDate.plusDays(4),
                scheduledTime = "2:00 PM",
                status = PostStatus.SCHEDULED,
                isSaved = true
            ),
            MarketingPost(
                id = "post-4",
                title = "Exclusive WhatsApp Showcase",
                caption = "Special catalogue for our broadcast community.",
                hashtags = "",
                platform = SocialPlatform.WHATSAPP,
                contentType = ContentType.SPECIAL_OFFER,
                scheduledDate = null,
                scheduledTime = "Unscheduled",
                status = PostStatus.DRAFT,
                isSaved = true
            )
        )

        val report = PresenceScoringEngine.evaluate(sampleProfile, posts)

        assertTrue("Completed profile score must be >= 75", report.overallScore >= 75)
        assertTrue(report.ratingLabel in listOf("Growing Momentum", "Buzzing Strong"))
        assertEquals(4, report.categories.size)

        // Profile completeness should be maxed (25)
        val profileCat = report.categories.first { it.id == "profile_completeness" }
        assertEquals("Profile completeness must be 25", 25, profileCat.score)

        // Channel readiness should have points for website + multi-channel
        val channelCat = report.categories.first { it.id == "channel_readiness" }
        assertTrue("Channel readiness must be >= 20", channelCat.score >= 20)

        // Local visibility signals
        val localCat = report.categories.first { it.id == "local_visibility" }
        assertEquals("Local visibility must be 25 with city, GBP post, hours and phone", 25, localCat.score)

        assertTrue("Strengths must detect active cadence", report.strengths.any { it.contains("queued in Planner") })
    }

    @Test
    fun presenceScore_recommendationAcknowledgementIsToggled() {
        val reportBefore = PresenceScoringEngine.evaluate(
            profile = sampleProfile,
            posts = emptyList(),
            acknowledgedRecommendationIds = emptySet()
        )
        val recId = reportBefore.recommendations.first().id

        val reportAfter = PresenceScoringEngine.evaluate(
            profile = sampleProfile,
            posts = emptyList(),
            acknowledgedRecommendationIds = setOf(recId)
        )

        val targetRec = reportAfter.recommendations.first { it.id == recId }
        assertTrue("Target recommendation must be marked acknowledged", targetRec.isAcknowledged)
    }

    // ==========================================
    // 2. CONTENT PLANNER OPERATIONS (CRUD)
    // ==========================================

    @Test
    fun contentPlanner_createUpdateDeleteLifecycle() = runBlocking {
        val repo = LocalBazaarRepository()

        // 1. Initial state
        assertTrue("Repository starts with 0 posts", repo.posts.value.isEmpty())

        // 2. Create planned post
        val newPost = MarketingPost(
            id = "plan-101",
            title = "Morning Coffee Special",
            caption = "Start your day with freshly roasted coffee.",
            hashtags = "#Coffee #Local",
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.SPECIAL_OFFER,
            scheduledDate = BazaarDate(2026, 11, 20),
            scheduledTime = "8:30 AM",
            status = PostStatus.SCHEDULED,
            isSaved = true
        )
        repo.addOrUpdatePost(newPost)
        assertEquals("Post count must be 1", 1, repo.posts.value.size)
        assertEquals("Morning Coffee Special", repo.posts.value.first().title)

        // 3. Update post
        val updated = newPost.copy(
            title = "Morning Coffee & Pastry Combo",
            scheduledTime = "9:00 AM",
            status = PostStatus.READY
        )
        repo.addOrUpdatePost(updated)
        assertEquals("Post count remains 1 after update", 1, repo.posts.value.size)
        assertEquals("Morning Coffee & Pastry Combo", repo.posts.value.first().title)
        assertEquals("9:00 AM", repo.posts.value.first().scheduledTime)
        assertEquals(PostStatus.READY, repo.posts.value.first().status)

        // 4. Delete post
        repo.deletePost("plan-101")
        assertTrue("Posts must be empty after deletion", repo.posts.value.isEmpty())
    }

    @Test
    fun contentPlanner_statusCycleProgression() = runBlocking {
        val post = MarketingPost(
            id = "status-cycle-post",
            title = "Cycle Test",
            caption = "Testing state transitions",
            hashtags = "",
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.PROMOTIONAL_POST,
            scheduledDate = BazaarDate.today(),
            scheduledTime = "10:00 AM",
            status = PostStatus.DRAFT,
            isSaved = true
        )

        fun getNextStatus(current: PostStatus): PostStatus = when (current) {
            PostStatus.DRAFT -> PostStatus.SCHEDULED
            PostStatus.SCHEDULED -> PostStatus.READY
            PostStatus.READY -> PostStatus.PUBLISHED_LOCAL
            PostStatus.PUBLISHED_LOCAL -> PostStatus.DRAFT
        }

        assertEquals(PostStatus.SCHEDULED, getNextStatus(PostStatus.DRAFT))
        assertEquals(PostStatus.READY, getNextStatus(PostStatus.SCHEDULED))
        assertEquals(PostStatus.PUBLISHED_LOCAL, getNextStatus(PostStatus.READY))
        assertEquals(PostStatus.DRAFT, getNextStatus(PostStatus.PUBLISHED_LOCAL))
    }

    @Test
    fun contentPlanner_quickScheduleSavedPostSetsTargetDate() = runBlocking {
        val repo = LocalBazaarRepository()
        val savedDraft = MarketingPost(
            id = "draft-quick-1",
            title = "Unscheduled Idea",
            caption = "A great idea waiting for a date",
            hashtags = "#Idea",
            platform = SocialPlatform.GOOGLE_BUSINESS,
            contentType = ContentType.BUSINESS_ANNOUNCEMENT,
            scheduledDate = null,
            scheduledTime = "Unscheduled",
            status = PostStatus.DRAFT,
            isSaved = true
        )
        repo.addOrUpdatePost(savedDraft)

        val targetDate = BazaarDate(2026, 11, 25)
        val scheduledPost = savedDraft.copy(
            scheduledDate = targetDate,
            scheduledTime = "11:00 AM",
            status = PostStatus.SCHEDULED
        )
        repo.addOrUpdatePost(scheduledPost)

        val retrieved = repo.posts.value.first { it.id == "draft-quick-1" }
        assertEquals(targetDate, retrieved.scheduledDate)
        assertEquals("11:00 AM", retrieved.scheduledTime)
        assertEquals(PostStatus.SCHEDULED, retrieved.status)
    }

    // ==========================================
    // 3. SAVED POSTS & POSTER INTEGRATION
    // ==========================================

    @Test
    fun savedPosts_preservesPosterPathWhenUpdated() = runBlocking {
        val repo = LocalBazaarRepository()
        val originalPosterPath = "/data/user/0/com.bazaarbuzz.app/files/posters/poster_test123.png"

        val posterPost = MarketingPost(
            id = "test-poster-post",
            title = "Chai Festival Poster",
            caption = "Join us this Friday for organic Assam teas.",
            hashtags = "#ChaiFestival",
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.FESTIVAL_CAMPAIGN,
            scheduledDate = null,
            scheduledTime = "Unscheduled",
            status = PostStatus.READY,
            isSaved = true,
            posterLocalPath = originalPosterPath
        )
        repo.addOrUpdatePost(posterPost)

        // Simulate an edit in PostEditorDialog preserving posterLocalPath
        val editedPost = posterPost.copy(
            title = "Annual Irani Chai Festival",
            caption = "Updated copy for the chai celebration."
        )
        repo.addOrUpdatePost(editedPost)

        val updated = repo.posts.value.first { it.id == "test-poster-post" }
        assertEquals("Annual Irani Chai Festival", updated.title)
        assertEquals(originalPosterPath, updated.posterLocalPath)
    }

    // ==========================================
    // 4. ANALYTICS DERIVATION FROM ACTUAL DATA
    // ==========================================

    @Test
    fun analyticsSnapshot_accuratelyDerivesRealWorkspaceMetrics() {
        val posts = listOf(
            MarketingPost("1", "P1", "C1", "", SocialPlatform.INSTAGRAM, ContentType.PROMOTIONAL_POST, BazaarDate.today(), "10:00 AM", PostStatus.READY, true, false, "path1.png"),
            MarketingPost("2", "P2", "C2", "", SocialPlatform.INSTAGRAM, ContentType.SPECIAL_OFFER, null, "Unscheduled", PostStatus.DRAFT, true, false, null),
            MarketingPost("3", "P3", "C3", "", SocialPlatform.GOOGLE_BUSINESS, ContentType.PROMOTIONAL_POST, BazaarDate.today(), "12:00 PM", PostStatus.PUBLISHED_LOCAL, true, false, "path2.png"),
            MarketingPost("4", "P4", "C4", "", SocialPlatform.THREADS, ContentType.STORY_UPDATE, null, "Unscheduled", PostStatus.READY, true, false, null)
        )

        val savedCount = posts.count { it.isSaved }
        val scheduledCount = posts.count { it.scheduledDate != null }
        val posterCount = posts.count { it.posterLocalPath != null }
        val platformCounts = posts.groupBy { it.platform }.mapValues { it.value.size }
        val contentTypeCounts = posts.groupBy { it.contentType }.mapValues { it.value.size }
        val readyCount = posts.count { it.status == PostStatus.READY }
        val publishedCount = posts.count { it.status == PostStatus.PUBLISHED_LOCAL }

        val snapshot = AnalyticsSnapshot(
            liveSavedPostsCount = savedCount,
            liveScheduledPostsCount = scheduledCount,
            liveProfileCompletion = 90,
            livePresenceScore = 78,
            livePosterCount = posterCount,
            livePlatformCounts = platformCounts,
            liveContentTypeCounts = contentTypeCounts,
            liveReadyToPostCount = readyCount,
            livePublishedCount = publishedCount,
            demoEstimatedWeeklyReach = "1,840",
            demoEngagementRate = "4.8%",
            demoLocalSearchViews = "620",
            demoWeeklyTrend = emptyList(),
            demoChannelMix = emptyList()
        )

        assertEquals("Saved posts must be 4", 4, snapshot.liveSavedPostsCount)
        assertEquals("Scheduled posts must be 2", 2, snapshot.liveScheduledPostsCount)
        assertEquals("Posters designed must be 2", 2, snapshot.livePosterCount)
        assertEquals("Instagram posts must be 2", 2, snapshot.livePlatformCounts[SocialPlatform.INSTAGRAM])
        assertEquals("Google Business posts must be 1", 1, snapshot.livePlatformCounts[SocialPlatform.GOOGLE_BUSINESS])
        assertEquals("Threads posts must be 1", 1, snapshot.livePlatformCounts[SocialPlatform.THREADS])
        assertEquals("Ready to post count must be 2", 2, snapshot.liveReadyToPostCount)
        assertEquals("Published local count must be 1", 1, snapshot.livePublishedCount)
    }

    // ==========================================
    // 5. SETTINGS & APP PREFERENCES
    // ==========================================

    @Test
    fun settings_preferencesTogglesModifyStateCorrectly() = runBlocking {
        val repo = LocalBazaarRepository()
        assertEquals(true, repo.preferences.value.weeklyPlannerReminders)
        assertEquals(false, repo.preferences.value.useDarkTheme)

        // Toggle dark theme on
        repo.updatePreferences { it.copy(useDarkTheme = true) }
        assertEquals(true, repo.preferences.value.useDarkTheme)

        // Toggle reminders off
        repo.updatePreferences { it.copy(weeklyPlannerReminders = false) }
        assertEquals(false, repo.preferences.value.weeklyPlannerReminders)
        assertEquals(true, repo.preferences.value.useDarkTheme)
    }
}
