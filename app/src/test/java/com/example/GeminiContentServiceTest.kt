package com.example

import com.example.domain.ContentTemplateComposer
import com.example.domain.GeminiContentService
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.CampaignObjective
import com.example.model.ContentLanguage
import com.example.model.ContentStudioInput
import com.example.model.ContentTone
import com.example.model.ContentType
import com.example.model.SocialPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for Gemini Content Service:
 * - Structured prompt construction and platform/language/tone adaptation
 * - Structured response parsing (HEADLINE, BODY, HASHTAGS, CTA, VISUAL_PROMPT)
 * - Defensive resilience against malformed or missing fields
 * - Platform-specific formatting rules (e.g. Google Business zero hashtags)
 * - Offline template fallback behavior
 * - Model ID configuration verification
 *
 * NOTE: These are local JVM unit tests that test prompt generation, parsing logic,
 * and fallback composition without issuing live network calls to Firebase AI Logic.
 */
class GeminiContentServiceTest {

    private lateinit var service: GeminiContentService
    private lateinit var testProfile: BusinessProfile

    @Before
    fun setUp() {
        service = GeminiContentService()
        testProfile = BusinessProfile(
            businessName = "Deccan Chai",
            category = BusinessCategory.CAFE_BAKERY,
            neighborhoodCity = "Hyderabad, Telangana",
            description = "Authentic Irani chai and freshly baked Osmania biscuits.",
            targetAudience = "Chai lovers, college students, and professionals",
            websiteOrHandle = "@deccanchai",
            operatingHours = "7:00 AM – 11:00 PM",
            contactPhone = "+91 98765 43210",
            isOnboarded = true
        )
    }

    @Test
    fun `verify model configuration IDs are current and retired models removed`() {
        // Current official GA models for Firebase AI Logic (Gemini Developer API)
        assertEquals("gemini-3.8-flash", GeminiContentService.PRIMARY_MODEL)
        assertEquals("gemini-3.5-flash-lite", GeminiContentService.FALLBACK_MODEL)

        // Verify retired models are NOT used
        org.junit.Assert.assertNotEquals("gemini-2.0-flash", GeminiContentService.PRIMARY_MODEL)
        org.junit.Assert.assertNotEquals("gemini-2.0-flash", GeminiContentService.FALLBACK_MODEL)
        org.junit.Assert.assertNotEquals("gemini-1.5-flash", GeminiContentService.PRIMARY_MODEL)
        org.junit.Assert.assertNotEquals("gemini-1.5-flash", GeminiContentService.FALLBACK_MODEL)
        org.junit.Assert.assertNotEquals("gemini-2.5-flash", GeminiContentService.PRIMARY_MODEL)
        org.junit.Assert.assertNotEquals("gemini-2.5-flash", GeminiContentService.FALLBACK_MODEL)
    }

    @Test
    fun `health check returns unavailable when Firebase is uninitialized without crashing`() = kotlinx.coroutines.runBlocking {
        // In local JVM test environment without initialized FirebaseApp, health probe
        // must gracefully report Unavailable with the exact error message instead of crashing
        val status = service.checkGeminiHealth(forceRefresh = true)
        assertTrue("Status must be Unavailable when Firebase is uninitialized", status is com.example.domain.GeminiHealthStatus.Unavailable)
        val unavailable = status as com.example.domain.GeminiHealthStatus.Unavailable
        assertTrue("Error reason must be populated", unavailable.reason.isNotBlank())
    }

    @Test
    fun `buildPrompt adapts instructions for Instagram`() {
        val input = ContentStudioInput(
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.PROMOTIONAL_POST,
            productDescription = "Signature Irani Chai with Osmania Biscuit",
            promotionalOffer = "Buy 2 get 1 free before 10 AM",
            objective = CampaignObjective.FOOT_TRAFFIC,
            tone = ContentTone.WARM_FRIENDLY,
            language = ContentLanguage.ENGLISH
        )

        val prompt = service.buildPrompt(input, testProfile, 0)

        assertTrue("Should include business name", prompt.contains("Deccan Chai"))
        assertTrue("Should include location", prompt.contains("Hyderabad, Telangana"))
        assertTrue("Should specify Instagram instructions", prompt.contains("Platform: Instagram"))
        assertTrue("Should include hashtags instruction for Instagram", prompt.contains("6-10 relevant local and niche hashtags"))
        assertTrue("Should include promotional offer", prompt.contains("Buy 2 get 1 free before 10 AM"))
        assertTrue("Should request structured output tags", prompt.contains("HEADLINE:"))
        assertTrue("Should request BODY tag", prompt.contains("BODY:"))
        assertTrue("Should request HASHTAGS tag", prompt.contains("HASHTAGS:"))
        assertTrue("Should request CTA tag", prompt.contains("CTA:"))
        assertTrue("Should request VISUAL_PROMPT tag", prompt.contains("VISUAL_PROMPT:"))
    }

    @Test
    fun `buildPrompt adapts instructions for Google Business with zero hashtags`() {
        val input = ContentStudioInput(
            platform = SocialPlatform.GOOGLE_BUSINESS,
            contentType = ContentType.BUSINESS_ANNOUNCEMENT,
            productDescription = "Extended evening hours",
            objective = CampaignObjective.FOOT_TRAFFIC,
            tone = ContentTone.PROFESSIONAL,
            language = ContentLanguage.ENGLISH
        )

        val prompt = service.buildPrompt(input, testProfile, 0)

        assertTrue("Should specify Google Business", prompt.contains("Google Business Profile"))
        assertTrue("Should explicitly specify Zero hashtags", prompt.contains("Zero hashtags"))
        assertTrue("Should include store hours", prompt.contains(testProfile.operatingHours))
        assertTrue("Should include phone number", prompt.contains(testProfile.contactPhone))
    }

    @Test
    fun `buildPrompt adapts instructions for Threads with conversational style`() {
        val input = ContentStudioInput(
            platform = SocialPlatform.THREADS,
            contentType = ContentType.ENGAGEMENT_POST,
            productDescription = "Chai brewing secrets",
            objective = CampaignObjective.COMMUNITY_TRUST,
            tone = ContentTone.LOCAL_AUTHENTIC,
            language = ContentLanguage.HINDI
        )

        val prompt = service.buildPrompt(input, testProfile, 0)

        assertTrue("Should specify Threads", prompt.contains("Platform: Threads"))
        assertTrue("Should mention minimal hashtags", prompt.contains("1-2 max"))
        assertTrue("Should mention Hindi instructions", prompt.contains("Hindi"))
        assertTrue("Should mention authentic tone", prompt.contains("Local heritage") || prompt.contains("neighborhood"))
    }

    @Test
    fun `parseGeneratedOutput parses complete structured response successfully`() {
        val input = ContentStudioInput(
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.PROMOTIONAL_POST,
            productDescription = "Irani Chai & Osmania Biscuits"
        )

        val sampleGeminiResponse = """
HEADLINE: Morning Chai Calling You
BODY: Nothing beats the aroma of freshly brewed Irani Chai paired with warm, melt-in-your-mouth Osmania biscuits! ☕✨
Step into Deccan Chai this morning and experience the true taste of Hyderabad.
HASHTAGS: #DeccanChai #HyderabadFoodie #IraniChai #OsmaniaBiscuits #ChaiLovers #HyderabadCafes
CTA: Visit us in Hyderabad today or call +91 98765 43210!
VISUAL_PROMPT: Steaming cup of golden Irani Chai in traditional glass with golden Osmania biscuits on a rustic brass plate, warm morning sunlight.
        """.trimIndent()

        val draft = service.parseGeneratedOutput(sampleGeminiResponse, input, testProfile, 0)

        assertEquals("Morning Chai Calling You", draft.title)
        assertTrue("Caption should contain body text", draft.caption.contains("Nothing beats the aroma"))
        assertTrue("Hashtags should be parsed", draft.hashtags.contains("#DeccanChai"))
        assertEquals("Visit us in Hyderabad today or call +91 98765 43210!", draft.callToAction)
        assertTrue("Visual prompt should be parsed", draft.visualPrompt.contains("Steaming cup of golden Irani Chai"))
        assertFalse("Gemini-generated draft must NOT be flagged as preview template", draft.isPreviewTemplate)
        assertEquals(SocialPlatform.INSTAGRAM, draft.platform)
        assertEquals(ContentType.PROMOTIONAL_POST, draft.contentType)
    }

    @Test
    fun `parseGeneratedOutput handles multiline body properly`() {
        val input = ContentStudioInput(platform = SocialPlatform.FACEBOOK)
        val rawResponse = """
HEADLINE: Weekend Special at Deccan Chai!
BODY: Line 1 of the announcement.

Line 2 with additional details about the offer.
Line 3 with closing friendly remarks.
HASHTAGS: #DeccanChai #WeekendSpecial
CTA: Call today!
VISUAL_PROMPT: Weekend cafe atmosphere.
        """.trimIndent()

        val draft = service.parseGeneratedOutput(rawResponse, input, testProfile, 1)

        assertEquals("Weekend Special at Deccan Chai!", draft.title)
        assertTrue("Should contain Line 1", draft.caption.contains("Line 1"))
        assertTrue("Should contain Line 2", draft.caption.contains("Line 2"))
        assertTrue("Should contain Line 3", draft.caption.contains("Line 3"))
        assertEquals(1, draft.variationIndex)
    }

    @Test
    fun `parseGeneratedOutput suppresses hashtags for Google Business`() {
        val input = ContentStudioInput(platform = SocialPlatform.GOOGLE_BUSINESS)
        val rawResponse = """
HEADLINE: Fresh Morning Brew
BODY: Enjoy freshly brewed Irani Chai today.
HASHTAGS: #ShouldBeRemoved #LocalCafe
CTA: Visit us at Hyderabad
VISUAL_PROMPT: Fresh cup of chai
        """.trimIndent()

        val draft = service.parseGeneratedOutput(rawResponse, input, testProfile, 0)

        assertEquals("Google Business drafts must have zero hashtags", "", draft.hashtags)
    }

    @Test
    fun `parseGeneratedOutput handles missing tags gracefully`() {
        val input = ContentStudioInput(
            platform = SocialPlatform.INSTAGRAM,
            productDescription = "Signature Irani Chai"
        )
        // Completely unstructured text response
        val unstructuredText = "Come taste the best Irani Chai in Hyderabad! Open all day long."

        val draft = service.parseGeneratedOutput(unstructuredText, input, testProfile, 0)

        assertNotNull(draft.title)
        assertTrue("Draft title must not be blank", draft.title.isNotBlank())
        assertTrue("Caption must capture unstructured text", draft.caption.contains("Come taste the best Irani Chai"))
        assertTrue("Fallback CTA should be generated", draft.callToAction.isNotBlank())
        assertTrue("Fallback hashtags should be generated for Instagram", draft.hashtags.contains("#DeccanChai"))
        assertTrue("Fallback visual prompt should be generated", draft.visualPrompt.isNotBlank())
        assertFalse(draft.isPreviewTemplate)
    }

    @Test
    fun `fallback to ContentTemplateComposer produces labelled template draft`() {
        val input = ContentStudioInput(
            platform = SocialPlatform.LINKEDIN,
            contentType = ContentType.BUSINESS_ANNOUNCEMENT,
            productDescription = "Our 5th Anniversary Celebration"
        )

        val templateDraft = ContentTemplateComposer.composePreview(input, testProfile, 2)

        assertTrue("Template fallback must be clearly flagged as preview template", templateDraft.isPreviewTemplate)
        assertTrue("Must include visual prompt in template", templateDraft.visualPrompt.isNotBlank())
        assertTrue("Must include business name in title or caption", templateDraft.caption.contains("Deccan Chai"))
        assertEquals(2, templateDraft.variationIndex)
    }

    @Test
    fun `prompt builds correctly for all supported platforms`() {
        for (platform in SocialPlatform.entries) {
            val input = ContentStudioInput(platform = platform, productDescription = "Chai")
            val prompt = service.buildPrompt(input, testProfile, 0)
            assertTrue("Prompt must include platform name for ${platform.name}", prompt.contains(platform.displayName) || prompt.contains(platform.name))
        }
    }

    @Test
    fun `prompt builds correctly for all supported languages`() {
        for (language in ContentLanguage.entries) {
            val input = ContentStudioInput(language = language, productDescription = "Chai")
            val prompt = service.buildPrompt(input, testProfile, 0)
            assertTrue("Prompt must contain language instruction for ${language.name}", prompt.contains("Write"))
        }
    }

    @Test
    fun `sanitizeHexColor parses standard, 8-character, un-prefixed and verbose hex safely`() {
        val defaultColor = "#1D3A2F"

        // Standard 6-character hex with #
        assertEquals("#1D3A2F", service.sanitizeHexColor("#1D3A2F", defaultColor))

        // Standard 6-character hex without #
        assertEquals("#1D3A2F", service.sanitizeHexColor("1D3A2F", defaultColor))

        // 8-character hex with alpha
        assertEquals("#1D3A2F88", service.sanitizeHexColor("#1D3A2F88", defaultColor))

        // Verbose model output: extracts first valid 6-char hex
        assertEquals("#3E2723", service.sanitizeHexColor("#3E2723 (espresso brown)", defaultColor))

        // Malformed non-hex string safely falls back to default
        assertEquals(defaultColor, service.sanitizeHexColor("emerald-green", defaultColor))
        assertEquals(defaultColor, service.sanitizeHexColor("", defaultColor))
        assertEquals(defaultColor, service.sanitizeHexColor("   ", defaultColor))
    }

    @Test
    fun `parsePosterConceptOutput handles blank response and sets isTemplateFallback true`() {
        val config = service.parsePosterConceptOutput(
            rawText = "",
            topic = "Weekend Special",
            profile = testProfile
        )
        assertTrue("Blank response must be marked as template fallback", config.isTemplateFallback)
        assertTrue("Headline must have default value", config.headline.isNotBlank())
        assertTrue("Supporting text must have default value", config.supportingText.isNotBlank())
    }

    @Test
    fun `parsePosterConceptOutput handles malformed nonblank response and sets isTemplateFallback true`() {
        val malformedText = """
            Sorry, as an AI language model I cannot assist with that request.
            503 Service Unavailable or unexpected response text.
        """.trimIndent()

        val config = service.parsePosterConceptOutput(
            rawText = malformedText,
            topic = "Weekend Special",
            profile = testProfile
        )
        assertTrue("Malformed unstructured response must be marked as template fallback", config.isTemplateFallback)
        assertTrue("Headline must fall back to local default", config.headline.contains("Deccan Chai"))
    }

    @Test
    fun `parsePosterConceptOutput parses valid structured response and sets isTemplateFallback false`() {
        val validText = """
            HEADLINE: Sip the Authentic Irani Chai
            BODY: Brewed with fresh spices and served with crispy Osmania biscuits daily.
            CTA: Visit Today
            OFFER_BADGE: SPECIAL COMBO
            TEMPLATE: CAFE_FOOD
            PRIMARY_COLOR: #3E2723
            ACCENT_COLOR: #D4A373
            BG_COLOR: #FAF6F0
            VISUAL_PROMPT: Steaming glass of amber chai on a rustic cafe counter
        """.trimIndent()

        val config = service.parsePosterConceptOutput(
            rawText = validText,
            topic = "Authentic Irani Chai",
            profile = testProfile
        )
        assertFalse("Valid structured response must NOT be marked as template fallback", config.isTemplateFallback)
        assertEquals("Sip the Authentic Irani Chai", config.headline)
        assertEquals("Brewed with fresh spices and served with crispy Osmania biscuits daily.", config.supportingText)
        assertEquals("Visit Today", config.callToAction)
        assertEquals("SPECIAL COMBO", config.offerBadgeText)
        assertEquals(com.example.model.PosterTemplate.CAFE_FOOD, config.template)
        assertEquals("#3E2723", config.primaryColorHex)
        assertEquals("#D4A373", config.accentColorHex)
        assertEquals("#FAF6F0", config.backgroundColorHex)
    }
}
