package com.example.domain

import com.example.model.BusinessProfile
import com.example.model.ContentLanguage
import com.example.model.ContentStudioInput
import com.example.model.ContentType
import com.example.model.GeneratedContentDraft
import com.example.model.SocialPlatform
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.FirebaseAI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Service integrating Gemini AI via Firebase AI Logic.
 * Produces business-aware, platform-optimized marketing content.
 */
class GeminiContentService {

    private fun getModel() = runCatching {
        val app = FirebaseApp.getInstance()
        FirebaseAI.getInstance(app)
            .generativeModel("gemini-3.8-flash")
    }.getOrElse {
        val app = FirebaseApp.getInstance()
        FirebaseAI.getInstance(app)
            .generativeModel("gemini-3.8-flash")
    }

    suspend fun generateContent(
        input: ContentStudioInput,
        profile: BusinessProfile,
        variationIndex: Int
    ): GeneratedContentDraft = withContext(Dispatchers.IO) {
        val prompt = buildPrompt(input, profile, variationIndex)

        val rawResponseText = try {
            val response = getModel().generateContent(prompt)
            response.text?.trim() ?: ""
        } catch (e: Exception) {
            // When offline or if API quota/network is blocked, provide a graceful, intelligent fallback
            return@withContext ContentTemplateComposer.composePreview(input, profile, variationIndex)
        }

        if (rawResponseText.isBlank()) {
            return@withContext ContentTemplateComposer.composePreview(input, profile, variationIndex)
        }

        parseGeneratedOutput(rawResponseText, input, profile, variationIndex)
    }

    private fun buildPrompt(
        input: ContentStudioInput,
        profile: BusinessProfile,
        variationIndex: Int
    ): String {
        val bizName = profile.businessName.ifBlank { "Local Business" }
        val category = profile.category.displayName
        val location = profile.neighborhoodCity.ifBlank { "our local community" }
        val description = profile.description.ifBlank { "A neighborhood local business serving the community" }
        val audience = profile.targetAudience.ifBlank { "local neighbors and customers" }
        val handle = profile.websiteOrHandle.ifBlank { "" }
        val hours = profile.operatingHours.ifBlank { "" }
        val phone = profile.contactPhone.ifBlank { "" }

        val platformInstructions = when (input.platform) {
            SocialPlatform.INSTAGRAM ->
                "Platform: Instagram. Format with an eye-catching first line (hook), clean spacing with emojis, an engaging brand voice, and a strong call-to-action. Include 6-10 relevant local and niche hashtags."
            SocialPlatform.THREADS ->
                "Platform: Threads. Casual, punchy, conversational, and direct. Ask a discussion question or share an authentic behind-the-scenes thought. Minimal hashtags (1-2 max)."
            SocialPlatform.LINKEDIN ->
                "Platform: LinkedIn. Professional, community-oriented tone. Highlight business values, quality craft, entrepreneurship lessons, or team dedication. Use 3-5 professional hashtags."
            SocialPlatform.GOOGLE_BUSINESS ->
                "Platform: Google Business Profile (Local Maps Update). Clear, informative, and direct. Emphasize operating hours ($hours), location ($location), and phone ($phone). Clear call to action to visit in-store or call today. No hashtags."
            SocialPlatform.FACEBOOK ->
                "Platform: Facebook. Friendly community tone, good readability, inviting neighbors to comment, tag a friend, or visit."
            SocialPlatform.WHATSAPP ->
                "Platform: WhatsApp Status / Broadcast. Short, crisp, personal note that feels like a message from a friendly neighborhood store owner."
        }

        val languageInstruction = when (input.language) {
            ContentLanguage.ENGLISH -> "Write strictly in English."
            ContentLanguage.SPANISH -> "Write in natural, engaging Spanish suitable for local marketing."
            ContentLanguage.FRENCH -> "Write in elegant French suitable for local marketing."
            ContentLanguage.HINDI -> "Write in Hindi (Devanagari script or conversational Hinglish where natural for modern local retail)."
            ContentLanguage.BILINGUAL -> "Write in a bilingual style with English headline and supporting local phrasing."
        }

        return """
You are the senior marketing copywriter for $bizName, a $category located in $location.
Business Story & Context: $description
Target Audience: $audience
Social Handle: $handle
Store Hours: $hours
Phone: $phone

TASK:
Generate a high-converting ${input.contentType.displayName} for ${input.platform.displayName}.
Offer / Subject: ${input.productDescription}
Promotional Perk: ${input.promotionalOffer.ifBlank { "None specified" }}
Campaign Objective: ${input.objective.displayName}
Tone of Voice: ${input.tone.displayName}
$languageInstruction
$platformInstructions
Variation count: #${variationIndex + 1} (ensure fresh phrasing).

Output must strictly adhere to the following tagged format:
TITLE: [Concise 4-8 word headline]
CAPTION: [Complete social post caption matching platform guidelines]
CTA: [Clear, direct call to action sentence]
HASHTAGS: [Space-separated hashtags matching the platform rules]
""".trimIndent()
    }

    private fun parseGeneratedOutput(
        rawText: String,
        input: ContentStudioInput,
        profile: BusinessProfile,
        variationIndex: Int
    ): GeneratedContentDraft {
        var title = ""
        var caption = ""
        var cta = ""
        var hashtags = ""

        val lines = rawText.lines()
        val captionBuilder = StringBuilder()
        var currentSection = ""

        for (line in lines) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("TITLE:", ignoreCase = true) -> {
                    currentSection = "TITLE"
                    title = trimmed.substringAfter(":").trim()
                }
                trimmed.startsWith("CAPTION:", ignoreCase = true) -> {
                    currentSection = "CAPTION"
                    val rest = trimmed.substringAfter(":").trim()
                    if (rest.isNotBlank()) captionBuilder.appendLine(rest)
                }
                trimmed.startsWith("CTA:", ignoreCase = true) || trimmed.startsWith("CALL TO ACTION:", ignoreCase = true) -> {
                    currentSection = "CTA"
                    cta = trimmed.substringAfter(":").trim()
                }
                trimmed.startsWith("HASHTAGS:", ignoreCase = true) -> {
                    currentSection = "HASHTAGS"
                    hashtags = trimmed.substringAfter(":").trim()
                }
                else -> {
                    if (currentSection == "CAPTION") {
                        captionBuilder.appendLine(line)
                    } else if (currentSection == "HASHTAGS" && hashtags.isBlank()) {
                        hashtags = trimmed
                    }
                }
            }
        }

        caption = captionBuilder.toString().trim()

        // Fallbacks if parsing tags were omitted by the model
        if (title.isBlank()) {
            title = "${input.contentType.displayName}: ${input.productDescription.take(30)}"
        }
        if (caption.isBlank()) {
            caption = rawText.substringBefore("HASHTAGS:").trim()
        }
        if (hashtags.isBlank() && input.platform != SocialPlatform.GOOGLE_BUSINESS) {
            val bizTag = profile.businessName.replace(Regex("[^A-Za-z0-9]"), "")
            hashtags = "#$bizTag #SupportLocal #BazaarBuzz"
        }

        return GeneratedContentDraft(
            id = UUID.randomUUID().toString(),
            title = title,
            caption = caption,
            hashtags = hashtags,
            callToAction = cta,
            platform = input.platform,
            contentType = input.contentType,
            variationIndex = variationIndex,
            isPreviewTemplate = false
        )
    }

    suspend fun generatePosterConcept(
        topic: String,
        profile: BusinessProfile,
        preferredFormat: com.example.model.PosterFormat = com.example.model.PosterFormat.INSTAGRAM_SQUARE
    ): com.example.model.PosterDesignConfig = withContext(Dispatchers.IO) {
        val bizName = profile.businessName.ifBlank { "Local Business" }
        val category = profile.category.displayName

        val prompt = """
You are a senior graphic design director for local business marketing.
Business: $bizName ($category)
Product/Offer Topic: ${topic.ifBlank { "Special seasonal promotion" }}

Generate a high-impact poster concept. Provide:
HEADLINE: [Punchy 3-6 word main headline]
BODY: [1-2 concise sentences highlighting the offer or value]
CTA: [Action-oriented call to action like "Visit Today", "Taste The Freshness", "Claim 20% Off"]
TEMPLATE: [Choose ONE from: MINIMAL_MODERN, BOLD_PROMOTIONAL, ELEGANT_SALON, CAFE_FOOD, RETAIL_SPOTLIGHT, FESTIVAL_OFFER, SERVICE_EXPERT]
PRIMARY_COLOR: [A dark hex color like #1D3A2F or #8B0000 or #1A237E]
ACCENT_COLOR: [A bright accent hex color like #F5B731 or #00E676 or #FF9100]
BG_COLOR: [A clean light background hex like #FDFBF7 or #FFF8E1 or #F5F5F5]
""".trimIndent()

        val rawText = try {
            val response = getModel().generateContent(prompt)
            response.text?.trim() ?: ""
        } catch (_: Exception) {
            ""
        }

        var headline = "${bizName}: ${topic.take(24)}"
        var body = "Handcrafted with passion for our local neighborhood. Visit us today!"
        var cta = "Visit Us Today"
        var template = when (profile.category) {
            com.example.model.BusinessCategory.CAFE_BAKERY -> com.example.model.PosterTemplate.CAFE_FOOD
            com.example.model.BusinessCategory.SALON_WELLNESS -> com.example.model.PosterTemplate.ELEGANT_SALON
            com.example.model.BusinessCategory.RETAIL_BOUTIQUE -> com.example.model.PosterTemplate.RETAIL_SPOTLIGHT
            com.example.model.BusinessCategory.HOME_SERVICES -> com.example.model.PosterTemplate.SERVICE_EXPERT
            else -> com.example.model.PosterTemplate.BOLD_PROMOTIONAL
        }
        var primaryColor = "#1D3A2F"
        var accentColor = "#F5B731"
        var bgColor = "#FDFBF7"

        for (line in rawText.lines()) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("HEADLINE:", ignoreCase = true) ->
                    headline = trimmed.substringAfter(":").trim()
                trimmed.startsWith("BODY:", ignoreCase = true) ->
                    body = trimmed.substringAfter(":").trim()
                trimmed.startsWith("CTA:", ignoreCase = true) ->
                    cta = trimmed.substringAfter(":").trim()
                trimmed.startsWith("TEMPLATE:", ignoreCase = true) -> {
                    val name = trimmed.substringAfter(":").trim().uppercase()
                    template = runCatching { com.example.model.PosterTemplate.valueOf(name) }.getOrDefault(template)
                }
                trimmed.startsWith("PRIMARY_COLOR:", ignoreCase = true) -> {
                    val hex = trimmed.substringAfter(":").trim()
                    if (hex.startsWith("#")) primaryColor = hex
                }
                trimmed.startsWith("ACCENT_COLOR:", ignoreCase = true) -> {
                    val hex = trimmed.substringAfter(":").trim()
                    if (hex.startsWith("#")) accentColor = hex
                }
                trimmed.startsWith("BG_COLOR:", ignoreCase = true) -> {
                    val hex = trimmed.substringAfter(":").trim()
                    if (hex.startsWith("#")) bgColor = hex
                }
            }
        }

        com.example.model.PosterDesignConfig(
            headline = headline,
            supportingText = body,
            businessName = bizName,
            contactInfo = profile.contactPhone.ifBlank { profile.websiteOrHandle },
            callToAction = cta,
            format = preferredFormat,
            template = template,
            primaryColorHex = primaryColor,
            accentColorHex = accentColor,
            backgroundColorHex = bgColor
        )
    }
}
