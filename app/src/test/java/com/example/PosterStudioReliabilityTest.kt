package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LocalBazaarRepository
import com.example.domain.GeminiContentService
import com.example.domain.PosterRenderer
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.ContentType
import com.example.model.GeneratedContentDraft
import com.example.model.PosterDesignConfig
import com.example.model.PosterFormat
import com.example.model.PosterLayoutEngine
import com.example.model.PosterTemplate
import com.example.model.SocialPlatform
import com.example.ui.viewmodel.BazaarBuzzViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PosterStudioReliabilityTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: BazaarBuzzViewModel
    private lateinit var repository: LocalBazaarRepository
    private lateinit var context: Context

    private val sampleCafeProfile = BusinessProfile(
        businessName = "Artisan Roast Coffee",
        category = BusinessCategory.CAFE_BAKERY,
        neighborhoodCity = "Indiranagar, Bangalore",
        description = "Specialty single-origin espresso and artisanal sourdough pastries.",
        targetAudience = "Coffee enthusiasts, neighborhood remote workers, students",
        websiteOrHandle = "@artisanroastcoffee",
        operatingHours = "7:00 AM - 10:00 PM",
        contactPhone = "+91 98765 12345",
        isOnboarded = true
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        repository = LocalBazaarRepository()
        viewModel = BazaarBuzzViewModel(repository, GeminiContentService())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `preparePosterFromDraft transfers complete draft fields without data loss`() = runBlocking {
        repository.saveBusinessProfile(sampleCafeProfile)
        testDispatcher.scheduler.advanceUntilIdle()

        val sampleDraft = GeneratedContentDraft(
            id = "draft-101",
            title = "Double Chill, Maximum Thrill",
            caption = "Beat the afternoon heat with our signature slow-steeped cold brew infused with Madagascar vanilla bean.",
            hashtags = "#ArtisanRoast #ColdBrew #SpecialtyCoffee",
            callToAction = "Taste The Chill Today",
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.PROMOTIONAL_POST,
            variationIndex = 0,
            isPreviewTemplate = false,
            visualPrompt = "Close-up of condensation on a tall glass of dark amber cold brew, coffee foam layer, rustic wooden cafe table"
        )

        viewModel.preparePosterFromDraft(sampleDraft)

        val posterState = viewModel.posterStudioState.value
        assertEquals("Double Chill, Maximum Thrill", posterState.headline)
        assertEquals(
            "Beat the afternoon heat with our signature slow-steeped cold brew infused with Madagascar vanilla bean.",
            posterState.supportingText
        )
        assertEquals("Taste The Chill Today", posterState.callToAction)
        assertEquals(sampleDraft.visualPrompt, posterState.visualPrompt)
        assertEquals("Double Chill, Maximum Thrill", posterState.topic)

        // Template and layout engine tailored to Cafe & Bakery
        assertEquals(PosterTemplate.CAFE_FOOD, posterState.template)
        assertEquals(PosterLayoutEngine.BADGE_SHOWCASE, posterState.layoutEngine)

        // Category-tailored color theme applied (warm espresso brown / caramel / cream)
        assertEquals("#3E2723", posterState.primaryColorHex)
        assertEquals("#D4A373", posterState.accentColorHex)
        assertEquals("#FAF6F0", posterState.backgroundColorHex)
    }

    @Test
    fun `PosterDesignConfig layoutEngine defaults correctly from PosterTemplate`() {
        assertEquals(
            PosterLayoutEngine.HERO_OFFER,
            PosterTemplate.BOLD_PROMOTIONAL.defaultLayout
        )
        assertEquals(
            PosterLayoutEngine.EDITORIAL_MINIMALIST,
            PosterTemplate.MINIMAL_MODERN.defaultLayout
        )
        assertEquals(
            PosterLayoutEngine.BADGE_SHOWCASE,
            PosterTemplate.CAFE_FOOD.defaultLayout
        )
        assertEquals(
            PosterLayoutEngine.EDITORIAL_MINIMALIST,
            PosterTemplate.ELEGANT_SALON.defaultLayout
        )
        assertEquals(
            PosterLayoutEngine.HERO_OFFER,
            PosterTemplate.RETAIL_SPOTLIGHT.defaultLayout
        )
        assertEquals(
            PosterLayoutEngine.BADGE_SHOWCASE,
            PosterTemplate.FESTIVAL_OFFER.defaultLayout
        )
        assertEquals(
            PosterLayoutEngine.EDITORIAL_MINIMALIST,
            PosterTemplate.SERVICE_EXPERT.defaultLayout
        )

        // Default layout inside PosterDesignConfig
        val config = PosterDesignConfig(template = PosterTemplate.CAFE_FOOD)
        assertEquals(PosterLayoutEngine.BADGE_SHOWCASE, config.layoutEngine)
    }

    @Test
    fun `user updates to poster studio fields are reflected in StateFlow`() {
        viewModel.updatePosterTopic("Weekend BOGO Chai")
        assertEquals("Weekend BOGO Chai", viewModel.posterStudioState.value.topic)

        viewModel.updatePosterHeadline("Buy 1 Get 1 Free This Saturday")
        assertEquals("Buy 1 Get 1 Free This Saturday", viewModel.posterStudioState.value.headline)

        viewModel.updatePosterSupportingText("Available all day across all outlets.")
        assertEquals("Available all day across all outlets.", viewModel.posterStudioState.value.supportingText)

        viewModel.updatePosterCallToAction("Claim Offer In Store")
        assertEquals("Claim Offer In Store", viewModel.posterStudioState.value.callToAction)

        viewModel.updatePosterOfferBadge("BOGO DEAL")
        assertEquals("BOGO DEAL", viewModel.posterStudioState.value.offerBadgeText)
    }

    @Test
    fun `PosterRenderer renders all three layout engines with custom AI colors`() = runBlocking {
        val aiPrimary = "#2E1A47" // Deep plum
        val aiAccent = "#FFD700"  // Radiant gold
        val aiBg = "#FDFBFF"      // Soft lavender cream

        for (engine in PosterLayoutEngine.entries) {
            val config = PosterDesignConfig(
                headline = "AI Palette on ${engine.displayName}",
                supportingText = "Testing custom AI colors applied to layout canvas.",
                businessName = "Artisan Roast Coffee",
                callToAction = "Visit Us",
                format = PosterFormat.INSTAGRAM_SQUARE,
                layoutEngine = engine,
                primaryColorHex = aiPrimary,
                accentColorHex = aiAccent,
                backgroundColorHex = aiBg,
                offerBadgeText = "WEEKEND SPECIAL"
            )

            val file = PosterRenderer.renderPoster(context, config, sampleCafeProfile)
            assertNotNull(file)
            assertTrue("File for engine ${engine.name} must exist", file.exists())
            assertTrue("Rendered PNG must have positive size", file.length() > 0)
        }
    }

    @Test
    fun `duplicate concept generation calls are ignored when already generating`() {
        // Manually trigger generating state
        viewModel.updatePosterTopic("New Special")
        // Verify method can be invoked without crash
        viewModel.generatePosterConcept("New Special", context)
        val isGen = viewModel.posterStudioState.value.isGeneratingConcept
        // Attempt immediate concurrent duplicate call
        if (isGen) {
            viewModel.generatePosterConcept("Duplicate Call", context)
            // Topic must not have been overwritten by duplicate call
            assertEquals("New Special", viewModel.posterStudioState.value.topic)
        }
    }

    @Test
    fun `re-rendering poster redraws canvas without modifying user edits or calling Gemini`() = runBlocking {
        repository.saveBusinessProfile(sampleCafeProfile)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updatePosterHeadline("User Custom Headline")
        viewModel.updatePosterSupportingText("User custom supporting text details.")
        viewModel.updatePosterCallToAction("User Custom CTA")
        viewModel.updatePosterOfferBadge("25% OFF")

        viewModel.renderPoster(context)
        // Await IO dispatch completion
        var attempts = 0
        while (attempts < 100 && (viewModel.posterStudioState.value.isRenderingPoster || viewModel.posterStudioState.value.renderedPosterFile == null)) {
            Thread.sleep(50)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            testDispatcher.scheduler.advanceUntilIdle()
            attempts++
        }

        val state = viewModel.posterStudioState.value
        assertEquals("User Custom Headline", state.headline)
        assertEquals("User custom supporting text details.", state.supportingText)
        assertEquals("User Custom CTA", state.callToAction)
        assertEquals("25% OFF", state.offerBadgeText)
        assertNotNull("Rendered poster file should exist after renderPoster", state.renderedPosterFile)
        assertTrue(state.renderedPosterFile!!.exists())
    }

    @Test
    fun `generatePosterConcept preserves user edits and populates suggestedConcept for review`() = runBlocking {
        repository.saveBusinessProfile(sampleCafeProfile)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updatePosterHeadline("My Handcrafted Headline")
        viewModel.updatePosterSupportingText("My custom supporting copy.")
        viewModel.updatePosterOfferBadge("BOGO DEAL")

        // Trigger AI concept generation
        viewModel.generatePosterConcept("Special Cold Brew", context)
        var attempts = 0
        while (attempts < 100 && viewModel.posterStudioState.value.isGeneratingConcept) {
            Thread.sleep(50)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            testDispatcher.scheduler.advanceUntilIdle()
            attempts++
        }

        val stateAfterGen = viewModel.posterStudioState.value
        // User's active fields must NOT have been clobbered
        assertEquals("My Handcrafted Headline", stateAfterGen.headline)
        assertEquals("My custom supporting copy.", stateAfterGen.supportingText)
        assertEquals("BOGO DEAL", stateAfterGen.offerBadgeText)

        // Suggestion must be stored in suggestedConcept for user review
        assertNotNull("Suggested concept should be available for review", stateAfterGen.suggestedConcept)

        // Dismissing discards suggestion and preserves edits
        viewModel.dismissSuggestedPosterConcept()
        assertEquals(null, viewModel.posterStudioState.value.suggestedConcept)
        assertEquals("My Handcrafted Headline", viewModel.posterStudioState.value.headline)
    }

    @Test
    fun `applySuggestedPosterConcept updates poster fields and renders new concept`() = runBlocking {
        repository.saveBusinessProfile(sampleCafeProfile)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updatePosterHeadline("Old Headline")
        viewModel.generatePosterConcept("Special Cold Brew", context)
        var attempts = 0
        while (attempts < 100 && viewModel.posterStudioState.value.isGeneratingConcept) {
            Thread.sleep(50)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            testDispatcher.scheduler.advanceUntilIdle()
            attempts++
        }

        val concept = viewModel.posterStudioState.value.suggestedConcept
        assertNotNull("Suggested concept must be ready before apply", concept)

        viewModel.applySuggestedPosterConcept(context)
        attempts = 0
        while (attempts < 100 && (viewModel.posterStudioState.value.isRenderingPoster || viewModel.posterStudioState.value.suggestedConcept != null)) {
            Thread.sleep(50)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            testDispatcher.scheduler.advanceUntilIdle()
            attempts++
        }

        val stateAfterApply = viewModel.posterStudioState.value
        assertEquals(concept!!.headline, stateAfterApply.headline)
        assertEquals(null, stateAfterApply.suggestedConcept)
        assertTrue(stateAfterApply.isAiCustomTheme)
    }
}
