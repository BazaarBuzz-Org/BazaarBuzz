package com.example

import com.example.data.LocalBazaarRepository
import com.example.domain.GeminiContentService
import com.example.domain.PresenceScoringEngine
import com.example.model.AnalyticsSnapshot
import com.example.model.AppPreferences
import com.example.model.BazaarDate
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.CampaignObjective
import com.example.model.ContentLanguage
import com.example.model.ContentStudioInput
import com.example.model.ContentTone
import com.example.model.ContentType
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.PosterFormat
import com.example.model.SocialPlatform
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/**
 * Phase 8: Comprehensive end-to-end regression and verification test suite.
 * Validates authentication validation & user isolation, Gemini AI generation & parsing,
 * Poster Studio formats & persistence, Content Planner date math & status lifecycles,
 * Presence Scoring edge cases, Analytics data separation, and Preferences.
 */
class PhaseEightComprehensiveTest {

    private val sampleProfile = BusinessProfile(
        businessName = "Artisan Bakery",
        category = BusinessCategory.CAFE_BAKERY,
        neighborhoodCity = "Austin, TX",
        description = "Fresh sourdough bread and artisanal pastries baked daily with organic heritage grains.",
        targetAudience = "Pastry enthusiasts, local foodies, and morning commuters",
        websiteOrHandle = "@artisanbakeryatx",
        operatingHours = "Tue-Sun 7:00 AM - 3:00 PM",
        contactPhone = "+1 512-555-0199",
        isOnboarded = true
    )

    private fun createPost(
        id: String = UUID.randomUUID().toString(),
        title: String = "Test Post",
        caption: String = "Test Caption",
        hashtags: String = "#Test",
        platform: SocialPlatform = SocialPlatform.INSTAGRAM,
        contentType: ContentType = ContentType.PRODUCT_SPOTLIGHT,
        scheduledDate: BazaarDate? = null,
        scheduledTime: String = "10:00 AM",
        status: PostStatus = PostStatus.READY,
        isSaved: Boolean = true,
        posterLocalPath: String? = null
    ): MarketingPost = MarketingPost(
        id = id,
        title = title,
        caption = caption,
        hashtags = hashtags,
        platform = platform,
        contentType = contentType,
        scheduledDate = scheduledDate,
        scheduledTime = scheduledTime,
        status = status,
        isSaved = isSaved,
        isDemonstrationItem = false,
        posterLocalPath = posterLocalPath
    )

    // =========================================================================
    // 1. AUTHENTICATION VALIDATION & ACCOUNT ISOLATION
    // =========================================================================

    @Test
    fun auth_registrationValidation_blankNameDefaultsSafely() = runBlocking {
        val repo = LocalBazaarRepository()
        val result = repo.register("   ", "owner@bakery.com", "password123")
        assertTrue("Registration with blank name should succeed with fallback", result.isSuccess)
        val account = repo.userAccount.value
        assertEquals("Business Owner", account.fullName)
        assertEquals("owner@bakery.com", account.email)
    }

    @Test
    fun auth_userIsolation_userBReceivesCleanStateAfterUserASignsOut() = runBlocking {
        val repo = LocalBazaarRepository()

        // 1. User A registers and saves profile and a post
        repo.register("Alice Baker", "alice@bakery.com", "secure123")
        repo.saveBusinessProfile(sampleProfile.copy(businessName = "Alice Bakery"))
        val postA = createPost(
            title = "Morning Croissants",
            caption = "Flaky buttery croissants fresh from our stone deck ovens.",
            scheduledDate = BazaarDate.today()
        )
        repo.addOrUpdatePost(postA)
        assertEquals("Alice Bakery", repo.businessProfile.value.businessName)
        assertEquals(1, repo.posts.value.size)

        // 2. User A signs out
        repo.signOut()
        assertFalse("Account must be signed out", repo.userAccount.value.isSignedIn)
        assertFalse("Profile must be reset", repo.businessProfile.value.isOnboarded)
        assertEquals("", repo.businessProfile.value.businessName)
        assertTrue("Posts must be cleared", repo.posts.value.isEmpty())

        // 3. User B registers
        repo.register("Bob Miller", "bob@mill.com", "password456")
        assertEquals("Bob Miller", repo.userAccount.value.fullName)
        assertFalse("User B must start not onboarded", repo.businessProfile.value.isOnboarded)
        assertEquals("User B must start with empty business name", "", repo.businessProfile.value.businessName)
        assertTrue("User B must not see User A's posts", repo.posts.value.isEmpty())
        assertNotEquals("User B must not see Alice Bakery", "Alice Bakery", repo.businessProfile.value.businessName)
    }

    @Test
    fun auth_guestModeIsolation_neverOverwritesRegisteredUserContext() = runBlocking {
        val repo = LocalBazaarRepository()

        // Guest mode loads Deccan Chai
        repo.continueAsPreviewGuest()
        assertTrue(repo.userAccount.value.isLocalPreviewMode)
        assertEquals("Deccan Chai Owner", repo.userAccount.value.fullName)
        assertEquals("Deccan Chai", repo.businessProfile.value.businessName)

        // Sign out must clear Deccan Chai completely
        repo.signOut()
        assertFalse(repo.userAccount.value.isSignedIn)
        assertEquals("", repo.businessProfile.value.businessName)
        assertTrue(repo.posts.value.isEmpty())

        // Registering a real user starts completely clean
        repo.register("Clara Wood", "clara@woodcraft.org", "clara789")
        assertEquals("Clara Wood", repo.userAccount.value.fullName)
        assertNotEquals("Deccan Chai", repo.businessProfile.value.businessName)
        assertFalse("New user must not be onboarded", repo.businessProfile.value.isOnboarded)
        assertTrue("New user must have empty posts", repo.posts.value.isEmpty())
    }

    // =========================================================================
    // 2. GEMINI AI INTEGRATION & CONTENT PARSING
    // =========================================================================

    @Test
    fun gemini_buildPrompt_includesBusinessContextAndPlatformRules() {
        val service = GeminiContentService()
        val input = ContentStudioInput(
            platform = SocialPlatform.GOOGLE_BUSINESS,
            contentType = ContentType.SPECIAL_OFFER,
            tone = ContentTone.WARM_FRIENDLY,
            objective = CampaignObjective.FOOT_TRAFFIC,
            language = ContentLanguage.ENGLISH,
            productDescription = "Sourdough Boule",
            promotionalOffer = "Buy 1 Get 1 Free on Sourdough today only"
        )

        val prompt = service.buildPrompt(input, sampleProfile, 0)

        assertTrue("Prompt must include business name", prompt.contains("Artisan Bakery"))
        assertTrue("Prompt must include category", prompt.contains(sampleProfile.category.displayName))
        assertTrue("Prompt must include city", prompt.contains("Austin, TX"))
        assertTrue("Prompt must include store phone", prompt.contains("+1 512-555-0199"))
        assertTrue("Prompt must include Google Business instructions", prompt.contains("Google Business Profile"))
        assertTrue("Google Business instructions must emphasize zero hashtags", prompt.contains("Zero hashtags"))
        assertTrue("Prompt must include promotional offer", prompt.contains("Buy 1 Get 1 Free on Sourdough"))
    }

    @Test
    fun gemini_parseGeneratedOutput_extractsAllStructuredSections() {
        val service = GeminiContentService()
        val rawGeminiResponse = """
            HEADLINE: Warm Fresh Sourdough Awaits You
            BODY: Nothing beats the aroma of freshly baked sourdough straight from our stone hearth. Made with organic heritage wheat and naturally fermented for 36 hours.
            Pair it with your favorite artisanal butter or morning coffee.
            HASHTAGS: #AustinBakery #SourdoughBread #ArtisanBaking #LocalATX
            CTA: Visit us today at Austin, TX or call +1 512-555-0199!
            VISUAL_PROMPT: Golden brown crusty sourdough boule with rustic flour dusting on dark reclaimed wood surface.
        """.trimIndent()

        val input = ContentStudioInput(
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.PRODUCT_SPOTLIGHT
        )

        val draft = service.parseGeneratedOutput(rawGeminiResponse, input, sampleProfile, 0)

        assertEquals("Warm Fresh Sourdough Awaits You", draft.title)
        assertTrue("Caption must contain body content", draft.caption.contains("aroma of freshly baked sourdough"))
        assertTrue("Hashtags must be parsed", draft.hashtags.contains("#AustinBakery"))
        assertEquals("Visit us today at Austin, TX or call +1 512-555-0199!", draft.callToAction)
        assertTrue("Visual prompt parsed", draft.visualPrompt.contains("Golden brown crusty sourdough"))
        assertFalse("AI-generated draft must not be marked as template fallback", draft.isPreviewTemplate)
    }

    @Test
    fun gemini_parseGeneratedOutput_googleBusinessStripsHashtags() {
        val service = GeminiContentService()
        val rawResponse = """
            HEADLINE: Weekly Bread Special
            BODY: Come visit our bakery this Tuesday through Sunday for fresh baguettes.
            HASHTAGS: #Baguette #Bread
            CTA: Visit us at Austin, TX today!
            VISUAL_PROMPT: Baguettes in basket.
        """.trimIndent()

        val input = ContentStudioInput(
            platform = SocialPlatform.GOOGLE_BUSINESS,
            contentType = ContentType.PRODUCT_SPOTLIGHT
        )

        val draft = service.parseGeneratedOutput(rawResponse, input, sampleProfile, 0)

        assertEquals("Google Business must have empty hashtags", "", draft.hashtags)
    }

    @Test
    fun gemini_parseGeneratedOutput_malformedResponseGracefullyFallsBack() {
        val service = GeminiContentService()
        val malformedResponse = "Just a raw unstructured paragraph without any HEADLINE or BODY tags."

        val input = ContentStudioInput(
            platform = SocialPlatform.FACEBOOK,
            contentType = ContentType.PRODUCT_SPOTLIGHT
        )

        val draft = service.parseGeneratedOutput(malformedResponse, input, sampleProfile, 0)

        assertTrue("Title must fallback gracefully", draft.title.isNotBlank())
        assertTrue("Caption must fallback to raw text", draft.caption.contains("Just a raw unstructured paragraph"))
        assertTrue("CTA must fallback to phone or location", draft.callToAction.contains("Austin, TX") || draft.callToAction.contains("+1 512-555-0199"))
        assertTrue("Hashtags must generate fallback tags", draft.hashtags.contains("#ArtisanBakery"))
    }

    // =========================================================================
    // 3. POSTER STUDIO FORMATS & ASYNC PERSISTENCE
    // =========================================================================

    @Test
    fun poster_allFourFormats_haveValidDimensionsAndAspectRatios() {
        val formats = listOf(
            PosterFormat.INSTAGRAM_SQUARE,
            PosterFormat.INSTAGRAM_PORTRAIT,
            PosterFormat.INSTAGRAM_STORY,
            PosterFormat.PROMO_BANNER
        )

        assertEquals(4, formats.size)

        // Verify Square 1:1
        assertEquals(1080, PosterFormat.INSTAGRAM_SQUARE.widthPx)
        assertEquals(1080, PosterFormat.INSTAGRAM_SQUARE.heightPx)
        assertEquals(1.0f, PosterFormat.INSTAGRAM_SQUARE.aspectRatio, 0.01f)

        // Verify Portrait 4:5
        assertEquals(1080, PosterFormat.INSTAGRAM_PORTRAIT.widthPx)
        assertEquals(1350, PosterFormat.INSTAGRAM_PORTRAIT.heightPx)
        assertEquals(0.8f, PosterFormat.INSTAGRAM_PORTRAIT.aspectRatio, 0.01f)

        // Verify Story 9:16
        assertEquals(1080, PosterFormat.INSTAGRAM_STORY.widthPx)
        assertEquals(1920, PosterFormat.INSTAGRAM_STORY.heightPx)
        assertEquals(0.5625f, PosterFormat.INSTAGRAM_STORY.aspectRatio, 0.01f)

        // Verify Flyer / Banner (3:4)
        assertEquals(1080, PosterFormat.PROMO_BANNER.widthPx)
        assertEquals(1440, PosterFormat.PROMO_BANNER.heightPx)
        assertEquals(0.75f, PosterFormat.PROMO_BANNER.aspectRatio, 0.01f)
    }

    @Test
    fun poster_savedPostPreservesPosterAttachmentWhenUpdatingCaption() = runBlocking {
        val repo = LocalBazaarRepository()
        val postId = UUID.randomUUID().toString()
        val mockPosterPath = "/mock/files/posters/poster_$postId.png"

        val originalPost = createPost(
            id = postId,
            title = "Weekend Pastry Box",
            caption = "Pre-order your assorted pastry box now!",
            scheduledDate = BazaarDate.today(),
            posterLocalPath = mockPosterPath
        )

        repo.addOrUpdatePost(originalPost)
        assertEquals(mockPosterPath, repo.posts.value.first().posterLocalPath)

        // Update post caption only
        val updatedPost = originalPost.copy(caption = "Updated caption with extra croissant details!")
        repo.addOrUpdatePost(updatedPost)

        val retrieved = repo.posts.value.first()
        assertEquals("Updated caption with extra croissant details!", retrieved.caption)
        assertEquals("Poster path must be preserved during text edits", mockPosterPath, retrieved.posterLocalPath)
    }

    // =========================================================================
    // 4. CONTENT PLANNER DATE MATH & STATUS LIFECYCLE
    // =========================================================================

    @Test
    fun planner_dateMath_handlesLeapYearsAndMonthBoundaries() {
        // Leap year 2024 (divisible by 4)
        assertEquals(29, BazaarDate.daysInMonth(year = 2024, month = 2))
        // Non-leap year 2026
        assertEquals(28, BazaarDate.daysInMonth(year = 2026, month = 2))
        // Leap year 2028
        assertEquals(29, BazaarDate.daysInMonth(year = 2028, month = 2))

        // Month day bounds
        assertEquals(31, BazaarDate.daysInMonth(year = 2026, month = 1))
        assertEquals(30, BazaarDate.daysInMonth(year = 2026, month = 4))
        assertEquals(31, BazaarDate.daysInMonth(year = 2026, month = 12))

        // First day of week offset must be within 0..6 (Sunday to Saturday)
        for (m in 1..12) {
            val offset = BazaarDate.firstDayOfWeekOffset(year = 2026, month = m)
            assertTrue("Month $m offset must be >= 0", offset >= 0)
            assertTrue("Month $m offset must be <= 6", offset <= 6)
        }
    }

    @Test
    fun planner_postStatusTransitions_fullLifecycle() = runBlocking {
        val repo = LocalBazaarRepository()
        val postId = UUID.randomUUID().toString()

        // 1. DRAFT
        val draft = createPost(
            id = postId,
            title = "Holiday Stollen Announcement",
            caption = "Our traditional German holiday stollen is baking soon.",
            platform = SocialPlatform.FACEBOOK,
            status = PostStatus.DRAFT
        )
        repo.addOrUpdatePost(draft)
        assertEquals(PostStatus.DRAFT, repo.posts.value.first().status)

        // 2. READY
        repo.addOrUpdatePost(draft.copy(status = PostStatus.READY))
        assertEquals(PostStatus.READY, repo.posts.value.first().status)

        // 3. SCHEDULED with a future date
        val scheduledDate = BazaarDate.plusDays(5)
        repo.addOrUpdatePost(draft.copy(status = PostStatus.SCHEDULED, scheduledDate = scheduledDate, scheduledTime = "2:00 PM"))
        assertEquals(PostStatus.SCHEDULED, repo.posts.value.first().status)
        assertEquals(scheduledDate, repo.posts.value.first().scheduledDate)

        // 4. PUBLISHED_LOCAL
        repo.addOrUpdatePost(draft.copy(status = PostStatus.PUBLISHED_LOCAL))
        assertEquals(PostStatus.PUBLISHED_LOCAL, repo.posts.value.first().status)
    }

    @Test
    fun planner_filterPostsByDate_returnsExactMatchesOnly() = runBlocking {
        val repo = LocalBazaarRepository()
        val today = BazaarDate.today()
        val tomorrow = BazaarDate.plusDays(1)
        val inThreeDays = BazaarDate.plusDays(3)

        val postToday = createPost(id = "p-today", title = "Today Post", scheduledDate = today)
        val postTomorrow = createPost(id = "p-tomorrow", title = "Tomorrow Post", scheduledDate = tomorrow)
        val postLater = createPost(id = "p-later", title = "Later Post", scheduledDate = inThreeDays)

        repo.addOrUpdatePost(postToday)
        repo.addOrUpdatePost(postTomorrow)
        repo.addOrUpdatePost(postLater)

        val all = repo.posts.value
        val todayFiltered = all.filter { it.scheduledDate == today }
        assertEquals(1, todayFiltered.size)
        assertEquals("p-today", todayFiltered.first().id)

        val tomorrowFiltered = all.filter { it.scheduledDate == tomorrow }
        assertEquals(1, tomorrowFiltered.size)
        assertEquals("p-tomorrow", tomorrowFiltered.first().id)
    }

    @Test
    fun planner_deletePost_removesOnlyTargetPost() = runBlocking {
        val repo = LocalBazaarRepository()
        val p1 = createPost(id = "keep-1", title = "Keep One")
        val p2 = createPost(id = "delete-me", title = "Delete Me")
        val p3 = createPost(id = "keep-2", title = "Keep Two")

        repo.addOrUpdatePost(p1)
        repo.addOrUpdatePost(p2)
        repo.addOrUpdatePost(p3)
        assertEquals(3, repo.posts.value.size)

        repo.deletePost("delete-me")
        val remaining = repo.posts.value
        assertEquals(2, remaining.size)
        assertFalse("Target post must be deleted", remaining.any { it.id == "delete-me" })
        assertTrue("Other posts must remain", remaining.any { it.id == "keep-1" })
        assertTrue("Other posts must remain", remaining.any { it.id == "keep-2" })
    }

    // =========================================================================
    // 5. PRESENCE SCORING EDGE CASES & ANALYTICS DATA SEPARATION
    // =========================================================================

    @Test
    fun presenceScore_emptyAndWhitespaceProfiles_handledGracefullyWithoutCrash() {
        val emptyProfile = BusinessProfile()
        val emptyReport = PresenceScoringEngine.evaluate(emptyProfile, emptyList())
        assertTrue("Overall score must be >= 0", emptyReport.overallScore >= 0)
        assertTrue("Overall score must be <= 100", emptyReport.overallScore <= 100)
        assertEquals(4, emptyReport.categories.size)

        val whitespaceProfile = BusinessProfile(
            businessName = "   ",
            description = "      ",
            neighborhoodCity = "   ",
            targetAudience = "    ",
            operatingHours = "   ",
            contactPhone = "   "
        )
        val wsReport = PresenceScoringEngine.evaluate(whitespaceProfile, emptyList())
        assertTrue("Whitespace profile must score similarly low (< 30)", wsReport.overallScore < 30)
        assertTrue("Weaknesses must highlight missing fields", wsReport.weaknesses.isNotEmpty())
    }

    @Test
    fun presenceScore_allFourPillarsBoundedStrictlyTo25Points() {
        // Complete profile + saturated posts
        val fullProfile = BusinessProfile(
            businessName = "Super Store",
            description = "A very long detailed business description explaining the store's full services and value.",
            neighborhoodCity = "Downtown",
            targetAudience = "Everyone",
            operatingHours = "Daily 9am-9pm",
            contactPhone = "1234567890",
            websiteOrHandle = "@superstore",
            isOnboarded = true
        )
        val platforms = SocialPlatform.values()
        val saturatedPosts = (1..15).map { i ->
            createPost(
                id = "p-$i",
                title = "Post $i",
                platform = platforms[i % platforms.size],
                scheduledDate = BazaarDate.plusDays(i)
            )
        }

        val report = PresenceScoringEngine.evaluate(fullProfile, saturatedPosts)

        report.categories.forEach { cat ->
            assertTrue("${cat.id} score (${cat.score}) must not exceed maxScore (${cat.maxScore})", cat.score <= cat.maxScore)
            assertEquals("Pillar max score must be 25", 25, cat.maxScore)
            assertTrue("${cat.id} score must be >= 0", cat.score >= 0)
        }
        assertTrue("Total score (${report.overallScore}) must be <= 100", report.overallScore <= 100)
    }

    @Test
    fun analyticsSnapshot_demoMetricsClearlyDistinguishedFromLiveState() {
        val livePosts = listOf(
            createPost(id = "p1", title = "P1", platform = SocialPlatform.INSTAGRAM, isSaved = true),
            createPost(id = "p2", title = "P2", platform = SocialPlatform.GOOGLE_BUSINESS, isSaved = true),
            createPost(id = "p3", title = "P3", platform = SocialPlatform.INSTAGRAM, isSaved = false)
        )

        val savedCount = livePosts.count { it.isSaved }
        val scheduledCount = livePosts.count { it.scheduledDate != null }

        val snapshot = AnalyticsSnapshot(
            liveSavedPostsCount = savedCount,
            liveScheduledPostsCount = scheduledCount,
            liveProfileCompletion = 100,
            livePresenceScore = 75,
            demoEstimatedWeeklyReach = "1,840",
            demoEngagementRate = "4.8%",
            demoLocalSearchViews = "620",
            demoWeeklyTrend = emptyList(),
            demoChannelMix = emptyList()
        )

        assertEquals("Live saved count must be exactly 2", 2, snapshot.liveSavedPostsCount)
        assertEquals("Live scheduled count must be 0", 0, snapshot.liveScheduledPostsCount)
        assertEquals("Live profile completion must be 100", 100, snapshot.liveProfileCompletion)
        assertEquals("Live presence score must be 75", 75, snapshot.livePresenceScore)

        // Verify demo metrics are labeled as demo and match formatted expectations (regression test)
        assertTrue(snapshot.demoEstimatedWeeklyReach.isNotBlank())
        assertTrue("Weekly reach must be formatted number", snapshot.demoEstimatedWeeklyReach.matches(Regex("[0-9,]+")))
        assertTrue(snapshot.demoEngagementRate.contains("%"))
        assertTrue("Engagement rate must end with %", snapshot.demoEngagementRate.endsWith("%"))
        assertTrue(snapshot.demoLocalSearchViews.isNotBlank())
        assertTrue("Local search views must be digits", snapshot.demoLocalSearchViews.matches(Regex("[0-9]+")))
    }

    // =========================================================================
    // 6. PREFERENCES & SETTINGS STATE MUTATION
    // =========================================================================

    @Test
    fun preferences_themeAndReminders_independentToggles() = runBlocking {
        val repo = LocalBazaarRepository()

        // Default state
        val initialPrefs = repo.preferences.value
        assertFalse("Dark theme is disabled by default", initialPrefs.useDarkTheme)
        assertTrue("Weekly reminders enabled by default", initialPrefs.weeklyPlannerReminders)
        assertTrue("Auto hashtags enabled by default", initialPrefs.autoHashtagsInStudio)

        // Toggle dark theme only
        repo.updatePreferences { it.copy(useDarkTheme = true) }
        val updated1 = repo.preferences.value
        assertTrue("Dark theme must now be true", updated1.useDarkTheme)
        assertTrue("Weekly reminders should remain unchanged", updated1.weeklyPlannerReminders)
        assertTrue("Auto hashtags should remain unchanged", updated1.autoHashtagsInStudio)

        // Toggle weekly reminders only
        repo.updatePreferences { it.copy(weeklyPlannerReminders = false) }
        val updated2 = repo.preferences.value
        assertTrue("Dark theme remains true", updated2.useDarkTheme)
        assertFalse("Weekly reminders now false", updated2.weeklyPlannerReminders)
        assertTrue("Auto hashtags remain true", updated2.autoHashtagsInStudio)
    }
}
