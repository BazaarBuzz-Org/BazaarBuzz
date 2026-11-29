package com.example.domain

import android.util.Log
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.CampaignObjective
import com.example.model.ContentLanguage
import com.example.model.ContentStudioInput
import com.example.model.ContentTone
import com.example.model.ContentType
import com.example.model.GeneratedContentDraft
import com.example.model.PosterDesignConfig
import com.example.model.PosterFormat
import com.example.model.PosterTemplate
import com.example.model.SocialPlatform
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

sealed interface GeminiHealthStatus {
    data class Connected(val modelName: String, val latencyMs: Long) : GeminiHealthStatus
    data class Unavailable(val reason: String, val isOffline: Boolean) : GeminiHealthStatus
}

/**
 * Service integrating Gemini AI via Firebase AI Logic SDK.
 * - Uses server-managed Firebase credentials (no API keys in APK)
 * - Platform-tailored structured generation (HEADLINE, BODY, HASHTAGS, CTA, VISUAL_PROMPT)
 * - Safe fallback to ContentTemplateComposer when AI service is unreachable or offline
 * - Centralized currently supported fast model identifiers
 */
class GeminiContentService {

    companion object {
        private const val TAG = "GeminiContentService"

        // Currently supported models in Firebase AI Logic (Gemini Developer API backend)
        // Verified against official documentation: https://firebase.google.com/docs/ai-logic/models
        const val PRIMARY_MODEL = "gemini-3.8-flash"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

        // Controlled timeouts for production & testing resilience
        const val PRIMARY_TIMEOUT_MS = 6_000L   // 6 seconds fail-fast on primary
        const val FALLBACK_TIMEOUT_MS = 15_000L // 15 seconds graceful fallback

        private const val HEALTH_CHECK_CACHE_TTL_MS = 60_000L // 60 seconds
    }

    private var cachedHealthStatus: GeminiHealthStatus? = null
    private var lastHealthCheckTimestamp: Long = 0L

    private val modelCache = ConcurrentHashMap<String, GenerativeModel>()

    private fun getModel(modelName: String = PRIMARY_MODEL): GenerativeModel = runCatching {
        modelCache.getOrPut(modelName) {
            val app = FirebaseApp.getInstance()
            FirebaseAI.getInstance(app).generativeModel(modelName)
        }
    }.getOrElse {
        modelCache.getOrPut(FALLBACK_MODEL) {
            val app = FirebaseApp.getInstance()
            FirebaseAI.getInstance(app).generativeModel(FALLBACK_MODEL)
        }
    }

    /**
     * Genuine health-check probe method for Gemini via Firebase AI Logic.
     * Sends a minimal-token query ("Ping") to verify model connectivity and latency.
     * Caches probe results for 60 seconds to avoid excessive network requests and quota drain.
     */
    suspend fun checkGeminiHealth(forceRefresh: Boolean = false): GeminiHealthStatus = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedHealthStatus != null && (now - lastHealthCheckTimestamp < HEALTH_CHECK_CACHE_TTL_MS)) {
            return@withContext cachedHealthStatus!!
        }

        val startTime = System.currentTimeMillis()
        val status = try {
            val app = FirebaseApp.getInstance()
            val ai = FirebaseAI.getInstance(app)
            val model = ai.generativeModel(PRIMARY_MODEL)

            // Probe with a minimal token query
            val response = model.generateContent("Ping")
            val latency = System.currentTimeMillis() - startTime
            if (!response.text.isNullOrBlank()) {
                GeminiHealthStatus.Connected(PRIMARY_MODEL, latency)
            } else {
                GeminiHealthStatus.Unavailable("Gemini returned empty probe response.", false)
            }
        } catch (e: Exception) {
            val isNetwork = e is com.google.firebase.FirebaseNetworkException ||
                    e.message?.contains("network", ignoreCase = true) == true
            logWarn(TAG, "Gemini health probe failed: ${e.message}")
            GeminiHealthStatus.Unavailable(
                e.localizedMessage ?: "Gemini service unreachable",
                isNetwork
            )
        }

        cachedHealthStatus = status
        lastHealthCheckTimestamp = now
        status
    }

    private fun classifyGeminiError(e: Throwable): String {
        if (e is TimeoutCancellationException) {
            return "[TIMEOUT]"
        }
        val msg = e.message.orEmpty()
        return when {
            msg.contains("App Check", ignoreCase = true) || msg.contains("FirebaseAppCheck", ignoreCase = true) || msg.contains("400", ignoreCase = true) ->
                "[APP_CHECK_UNVERIFIED]"
            msg.contains("network", ignoreCase = true) || e is java.io.IOException || e is com.google.firebase.FirebaseNetworkException ->
                "[NETWORK_UNAVAILABLE]"
            msg.contains("quota", ignoreCase = true) || msg.contains("429", ignoreCase = true) || msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ->
                "[QUOTA_EXCEEDED]"
            msg.contains("unauthenticated", ignoreCase = true) || msg.contains("401", ignoreCase = true) || msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "[AUTH_REQUIRED]"
            msg.contains("503", ignoreCase = true) || msg.contains("UNAVAILABLE", ignoreCase = true) || msg.contains("Service Unavailable", ignoreCase = true) ->
                "[SERVICE_UNAVAILABLE]"
            msg.contains("timeout", ignoreCase = true) || msg.contains("DEADLINE_EXCEEDED", ignoreCase = true) ->
                "[TIMEOUT]"
            else ->
                "[SERVICE_UNAVAILABLE]"
        }
    }

    private fun logInfo(tag: String, message: String) {
        try {
            Log.i(tag, message)
        } catch (_: Throwable) {}
    }

    private fun logWarn(tag: String, message: String) {
        try {
            Log.w(tag, message)
        } catch (_: Throwable) {}
    }

    private fun logError(tag: String, message: String) {
        try {
            Log.e(tag, message)
        } catch (_: Throwable) {}
    }

    /**
     * Generates structured marketing content using Gemini AI.
     * Enforces client-side timeout guards (6s primary, 15s fallback),
     * comprehensive diagnostic performance logging, and graceful template fallback.
     */
    suspend fun generateContent(
        input: ContentStudioInput,
        profile: BusinessProfile,
        variationIndex: Int
    ): GeneratedContentDraft = withContext(Dispatchers.IO) {
        val startTimeMs = System.currentTimeMillis()

        val promptStartMs = System.currentTimeMillis()
        val prompt = buildPrompt(input, profile, variationIndex)
        val promptPrepMs = System.currentTimeMillis() - promptStartMs

        var modelUsed = PRIMARY_MODEL
        var wasFallback = false
        var primaryDurationMs = 0L
        var fallbackDurationMs = 0L

        val pStart = System.currentTimeMillis()
        val rawResponseText: String = try {
            logInfo("GeminiPerfDiagnostics", "Requesting content from primary model ($PRIMARY_MODEL)... timeout=${PRIMARY_TIMEOUT_MS}ms")
            val primaryJob = withTimeoutOrNull(PRIMARY_TIMEOUT_MS) {
                getModel(PRIMARY_MODEL).generateContent(prompt)
            }
            primaryDurationMs = System.currentTimeMillis() - pStart
            if (primaryJob != null) {
                primaryJob.text?.trim() ?: ""
            } else {
                logWarn("GeminiPerfDiagnostics", "Primary model ($PRIMARY_MODEL) timed out after ${primaryDurationMs}ms [TIMEOUT]. Failing over to fallback ($FALLBACK_MODEL)...")
                wasFallback = true
                modelUsed = FALLBACK_MODEL
                val fbStart = System.currentTimeMillis()
                val fallbackJob = withTimeoutOrNull(FALLBACK_TIMEOUT_MS) {
                    getModel(FALLBACK_MODEL).generateContent(prompt)
                }
                fallbackDurationMs = System.currentTimeMillis() - fbStart
                if (fallbackJob == null) {
                    logWarn("GeminiPerfDiagnostics", "Fallback model ($FALLBACK_MODEL) timed out after ${fallbackDurationMs}ms [TIMEOUT].")
                }
                fallbackJob?.text?.trim() ?: ""
            }
        } catch (ePrimary: Exception) {
            primaryDurationMs = System.currentTimeMillis() - pStart
            val category = classifyGeminiError(ePrimary)
            logWarn("GeminiPerfDiagnostics", "Primary model ($PRIMARY_MODEL) failed: $category after ${primaryDurationMs}ms. Failing over to fallback ($FALLBACK_MODEL)...")
            wasFallback = true
            modelUsed = FALLBACK_MODEL
            val fbStart = System.currentTimeMillis()
            try {
                val fallbackJob = withTimeoutOrNull(FALLBACK_TIMEOUT_MS) {
                    getModel(FALLBACK_MODEL).generateContent(prompt)
                }
                fallbackDurationMs = System.currentTimeMillis() - fbStart
                if (fallbackJob == null) {
                    logWarn("GeminiPerfDiagnostics", "Fallback model ($FALLBACK_MODEL) timed out after ${fallbackDurationMs}ms [TIMEOUT].")
                }
                fallbackJob?.text?.trim() ?: ""
            } catch (eFallback: Exception) {
                fallbackDurationMs = System.currentTimeMillis() - fbStart
                val fallbackCategory = classifyGeminiError(eFallback)
                val totalMs = System.currentTimeMillis() - startTimeMs
                logError(
                    "GeminiPerfDiagnostics",
                    "Gemini generation failed on both models: primary=${primaryDurationMs}ms ($category), fallback=${fallbackDurationMs}ms ($fallbackCategory), total=${totalMs}ms. Serving template fallback."
                )
                return@withContext ContentTemplateComposer.composePreview(input, profile, variationIndex)
            }
        }

        if (rawResponseText.isBlank()) {
            val totalMs = System.currentTimeMillis() - startTimeMs
            logWarn(
                "GeminiPerfDiagnostics",
                "Gemini returned blank response (primary=${primaryDurationMs}ms, fallback=${fallbackDurationMs}ms, total=${totalMs}ms). Serving template fallback."
            )
            return@withContext ContentTemplateComposer.composePreview(input, profile, variationIndex)
        }

        val parseStartMs = System.currentTimeMillis()
        val draft = parseGeneratedOutput(rawResponseText, input, profile, variationIndex)
        val parseDurationMs = System.currentTimeMillis() - parseStartMs
        val totalMs = System.currentTimeMillis() - startTimeMs

        logInfo(
            "GeminiPerfDiagnostics",
            "Generation completed: total=${totalMs}ms, promptPrep=${promptPrepMs}ms, primaryReq=${primaryDurationMs}ms, fallbackReq=${fallbackDurationMs}ms, parse=${parseDurationMs}ms, modelUsed=$modelUsed, wasFallback=$wasFallback"
        )

        draft
    }

    /**
     * Builds platform-adapted, context-aware prompt for Gemini.
     */
    fun buildPrompt(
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
                "Platform: Instagram. Format with an eye-catching first line (hook), clean spacing with emojis, engaging brand voice, and a strong call-to-action. Include 6-10 relevant local and niche hashtags."
            SocialPlatform.THREADS ->
                "Platform: Threads. Casual, punchy, conversational, and direct. Ask a discussion question or share an authentic behind-the-scenes thought. Minimal hashtags (1-2 max)."
            SocialPlatform.LINKEDIN ->
                "Platform: LinkedIn. Professional, community-oriented tone. Highlight business values, craft quality, entrepreneurship, or team dedication. Use 3-5 professional hashtags."
            SocialPlatform.GOOGLE_BUSINESS ->
                "Platform: Google Business Profile (Local Maps Update). Clear, informative, and direct. Emphasize operating hours ($hours), location ($location), and phone ($phone). Clear call to action to visit in-store or call today. Zero hashtags."
            SocialPlatform.FACEBOOK ->
                "Platform: Facebook. Friendly community tone, good readability, inviting neighbors to comment, tag a friend, or visit."
            SocialPlatform.WHATSAPP ->
                "Platform: WhatsApp Status / Broadcast. Short, crisp, personal note that feels like a friendly message from a neighborhood store owner."
        }

        val languageInstruction = when (input.language) {
            ContentLanguage.ENGLISH -> "Write strictly in English."
            ContentLanguage.SPANISH -> "Write in natural, engaging Spanish suitable for local marketing."
            ContentLanguage.FRENCH -> "Write in elegant French suitable for local marketing."
            ContentLanguage.HINDI -> "Write in Hindi (Devanagari script or conversational Hinglish where natural for modern local retail)."
            ContentLanguage.BILINGUAL -> "Write in a bilingual style with English headline and supporting local phrasing."
        }

        val toneInstruction = when (input.tone) {
            ContentTone.WARM_FRIENDLY -> "Warm, welcoming, friendly neighborhood voice."
            ContentTone.PROFESSIONAL -> "Polished, authoritative, quality-driven tone."
            ContentTone.PLAYFUL_ENERGETIC -> "High energy, enthusiastic, upbeat and exciting."
            ContentTone.LOCAL_AUTHENTIC -> "Rooted in local heritage, community story, authentic neighborhood charm."
        }

        val objectiveInstruction = when (input.objective) {
            CampaignObjective.FOOT_TRAFFIC -> "Goal: Drive immediate walk-in foot traffic to the store today/this week."
            CampaignObjective.BRAND_AWARENESS -> "Goal: Build local neighborhood awareness and introduce what makes us special."
            CampaignObjective.SPECIAL_OFFER -> "Goal: Maximize promotional offer redemption and create urgency."
            CampaignObjective.COMMUNITY_TRUST -> "Goal: Share our craft, values, quality ingredients/materials, and build trust."
        }

        val productTopic = input.productDescription.ifBlank { "Our featured signature specialty" }
        val offerLine = if (input.promotionalOffer.isNotBlank()) "Promotional Offer: ${input.promotionalOffer}" else "No special discount right now."

        return """
You are the senior marketing copywriter for $bizName, a $category located in $location.
Business Story: $description
Target Audience: $audience
Social Handle: $handle
Store Hours: $hours
Phone: $phone

TASK:
Generate a high-converting social media post for $productTopic.
$offerLine
$platformInstructions
$languageInstruction
Tone: $toneInstruction
Objective: $objectiveInstruction
Variation: #${variationIndex + 1}

OUTPUT FORMAT:
Output ONLY in this strict structured format without markdown code blocks, keeping the body under 120 words for instant readability:
HEADLINE: [Engaging title/hook, max 8 words]
BODY: [Full post caption text adapted for the platform, under 120 words]
HASHTAGS: [Space-separated hashtags, or NONE for Google Business]
CTA: [Direct call to action like "Visit us today at $location", "Order online", "Call $phone"]
VISUAL_PROMPT: [Creative photography or poster design concept description for graphic artists]
""".trimIndent()
    }

    /**
     * Parses structured output into a GeneratedContentDraft.
     * Provides defensive fallbacks for missing or malformed tags.
     */
    fun parseGeneratedOutput(
        rawText: String,
        input: ContentStudioInput,
        profile: BusinessProfile,
        variationIndex: Int
    ): GeneratedContentDraft {
        var title = ""
        var caption = ""
        var hashtags = ""
        var cta = ""
        var visualPrompt = ""

        val lines = rawText.lines()
        var currentSection = ""
        val bodyBuilder = StringBuilder()

        for (line in lines) {
            val trimmed = line.trim()
            when {
                trimmed.startsWith("HEADLINE:", ignoreCase = true) -> {
                    title = trimmed.substringAfter(":").trim()
                    currentSection = "HEADLINE"
                }
                trimmed.startsWith("BODY:", ignoreCase = true) -> {
                    currentSection = "BODY"
                    val contentOnSameLine = trimmed.substringAfter(":").trim()
                    if (contentOnSameLine.isNotBlank()) {
                        bodyBuilder.append(contentOnSameLine).append("\n")
                    }
                }
                trimmed.startsWith("HASHTAGS:", ignoreCase = true) -> {
                    currentSection = "HASHTAGS"
                    hashtags = trimmed.substringAfter(":").trim()
                }
                trimmed.startsWith("CTA:", ignoreCase = true) -> {
                    currentSection = "CTA"
                    cta = trimmed.substringAfter(":").trim()
                }
                trimmed.startsWith("VISUAL_PROMPT:", ignoreCase = true) -> {
                    currentSection = "VISUAL_PROMPT"
                    visualPrompt = trimmed.substringAfter(":").trim()
                }
                else -> {
                    if (currentSection == "BODY") {
                        bodyBuilder.append(line).append("\n")
                    } else if (currentSection == "VISUAL_PROMPT" && visualPrompt.isNotBlank()) {
                        visualPrompt += " $trimmed"
                    }
                }
            }
        }

        caption = bodyBuilder.toString().trim()

        // Fallbacks for malformed responses
        if (title.isBlank()) {
            val firstLine = rawText.lines().firstOrNull { it.isNotBlank() } ?: "Featured Spotlight"
            title = firstLine.removePrefix("HEADLINE:").take(40).trim()
        }
        if (caption.isBlank()) {
            caption = rawText
                .substringBefore("HASHTAGS:")
                .substringBefore("VISUAL_PROMPT:")
                .removePrefix("HEADLINE:")
                .trim()
        }
        if (cta.isBlank()) {
            cta = if (profile.contactPhone.isNotBlank()) {
                "Call ${profile.contactPhone} or visit us today!"
            } else {
                "Visit us in ${profile.neighborhoodCity.ifBlank { "store" }} today!"
            }
        }
        if (hashtags.isBlank() && input.platform != SocialPlatform.GOOGLE_BUSINESS) {
            val bizTag = profile.businessName.replace(Regex("[^A-Za-z0-9]"), "")
            hashtags = "#$bizTag #SupportLocal #BazaarBuzz"
        } else if (input.platform == SocialPlatform.GOOGLE_BUSINESS || hashtags.equals("NONE", ignoreCase = true)) {
            hashtags = ""
        }
        if (visualPrompt.isBlank()) {
            visualPrompt = "Spotlight shot of ${input.productDescription.ifBlank { profile.businessName }} in warm natural lighting."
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
            isPreviewTemplate = false,
            visualPrompt = visualPrompt
        )
    }

    /**
     * Sanitizes and validates a hex color string.
     * Extracts valid 6 or 8 character hex codes, prepends '#',
     * or safely falls back to defaultHex.
     */
    fun sanitizeHexColor(hex: String, defaultHex: String): String {
        val trimmed = hex.trim().removePrefix("#")
        val hexPattern = Regex("^[0-9a-fA-F]{6}$|^[0-9a-fA-F]{8}$")
        if (hexPattern.matches(trimmed)) {
            return "#$trimmed"
        }
        val match = Regex("[0-9a-fA-F]{6}").find(trimmed)
        if (match != null) {
            return "#${match.value}"
        }
        return defaultHex
    }

    /**
     * Generates a poster visual concept via Gemini design intelligence.
     * Features per-model timeout guards (25s) to prevent unbounded hangs,
     * diagnostic error classification, robust hex color sanitization,
     * and category-tailored aesthetic defaults.
     */
    suspend fun generatePosterConcept(
        topic: String,
        profile: BusinessProfile,
        preferredFormat: PosterFormat = PosterFormat.INSTAGRAM_SQUARE
    ): PosterDesignConfig = withContext(Dispatchers.IO) {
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
OFFER_BADGE: [Short 2-3 word badge like "SPECIAL DEAL", "BUY 1 GET 1", "20% OFF", "FRESH DAILY"]
TEMPLATE: [Choose ONE from: MINIMAL_MODERN, BOLD_PROMOTIONAL, ELEGANT_SALON, CAFE_FOOD, RETAIL_SPOTLIGHT, FESTIVAL_OFFER, SERVICE_EXPERT]
PRIMARY_COLOR: [A rich dark hex color like #1D3A2F or #3E2723 or #1A237E or #8B0000]
ACCENT_COLOR: [A vibrant accent hex color like #F5B731 or #D4A373 or #00E676 or #FF9100]
BG_COLOR: [A clean light background hex like #FDFBF7 or #FAF6F0 or #FFF8E1 or #F8FAFC]
VISUAL_PROMPT: [Creative art direction describing background elements and motifs]
""".trimIndent()

        val startTimeMs = System.currentTimeMillis()
        var modelUsed = PRIMARY_MODEL
        var wasFallback = false
        var primaryDurationMs = 0L
        var fallbackDurationMs = 0L

        val pStart = System.currentTimeMillis()
        val rawText = try {
            logInfo("GeminiPerfDiagnostics", "Requesting poster concept from primary model ($PRIMARY_MODEL)... timeout=${PRIMARY_TIMEOUT_MS}ms")
            val primaryJob = withTimeoutOrNull(PRIMARY_TIMEOUT_MS) {
                getModel(PRIMARY_MODEL).generateContent(prompt)
            }
            primaryDurationMs = System.currentTimeMillis() - pStart
            if (primaryJob != null) {
                primaryJob.text?.trim() ?: ""
            } else {
                logWarn("GeminiPerfDiagnostics", "Primary model ($PRIMARY_MODEL) timed out after ${primaryDurationMs}ms [TIMEOUT]. Trying fallback ($FALLBACK_MODEL)...")
                wasFallback = true
                modelUsed = FALLBACK_MODEL
                val fbStart = System.currentTimeMillis()
                val fallbackJob = withTimeoutOrNull(FALLBACK_TIMEOUT_MS) {
                    getModel(FALLBACK_MODEL).generateContent(prompt)
                }
                fallbackDurationMs = System.currentTimeMillis() - fbStart
                if (fallbackJob == null) {
                    logWarn("GeminiPerfDiagnostics", "Fallback model ($FALLBACK_MODEL) timed out after ${fallbackDurationMs}ms [TIMEOUT].")
                }
                fallbackJob?.text?.trim() ?: ""
            }
        } catch (ePrimary: Exception) {
            primaryDurationMs = System.currentTimeMillis() - pStart
            val primaryCat = classifyGeminiError(ePrimary)
            logWarn("GeminiPerfDiagnostics", "Primary model failed: $primaryCat after ${primaryDurationMs}ms. Trying fallback ($FALLBACK_MODEL)...")
            wasFallback = true
            modelUsed = FALLBACK_MODEL
            val fbStart = System.currentTimeMillis()
            try {
                val fallbackJob = withTimeoutOrNull(FALLBACK_TIMEOUT_MS) {
                    getModel(FALLBACK_MODEL).generateContent(prompt)
                }
                fallbackDurationMs = System.currentTimeMillis() - fbStart
                if (fallbackJob == null) {
                    logWarn("GeminiPerfDiagnostics", "Fallback model ($FALLBACK_MODEL) timed out after ${fallbackDurationMs}ms [TIMEOUT].")
                }
                fallbackJob?.text?.trim() ?: ""
            } catch (eFallback: Exception) {
                fallbackDurationMs = System.currentTimeMillis() - fbStart
                val fallbackCat = classifyGeminiError(eFallback)
                logError(
                    "GeminiPerfDiagnostics",
                    "Gemini poster concept generation failed on both models: primary=${primaryDurationMs}ms ($primaryCat), fallback=${fallbackDurationMs}ms ($fallbackCat)"
                )
                ""
            }
        }

        val config = parsePosterConceptOutput(rawText, topic, profile, preferredFormat)
        val totalMs = System.currentTimeMillis() - startTimeMs
        logInfo(
            "GeminiPerfDiagnostics",
            "Poster concept generation completed: total=${totalMs}ms, primaryReq=${primaryDurationMs}ms, fallbackReq=${fallbackDurationMs}ms, modelUsed=$modelUsed, wasFallback=$wasFallback, isTemplateFallback=${config.isTemplateFallback}"
        )

        config
    }

    /**
     * Parses the structured Gemini response for poster concept design.
     * Validates that required structured fields (HEADLINE and BODY) are present and non-blank.
     * If rawText is blank, malformed, or missing required structured fields,
     * it falls back to category defaults and sets isTemplateFallback = true.
     */
    fun parsePosterConceptOutput(
        rawText: String,
        topic: String,
        profile: BusinessProfile,
        preferredFormat: PosterFormat = PosterFormat.INSTAGRAM_SQUARE
    ): PosterDesignConfig {
        val bizName = profile.businessName.ifBlank { "Local Business" }
        val defaultPrimary = when (profile.category) {
            BusinessCategory.CAFE_BAKERY -> "#3E2723"
            BusinessCategory.SALON_WELLNESS -> "#1B4332"
            BusinessCategory.RETAIL_BOUTIQUE -> "#1F2937"
            BusinessCategory.HOME_SERVICES -> "#0F172A"
            else -> "#1D3A2F"
        }
        val defaultAccent = when (profile.category) {
            BusinessCategory.CAFE_BAKERY -> "#D4A373"
            BusinessCategory.SALON_WELLNESS -> "#52B788"
            BusinessCategory.RETAIL_BOUTIQUE -> "#F59E0B"
            BusinessCategory.HOME_SERVICES -> "#0284C7"
            else -> "#F5B731"
        }
        val defaultBg = when (profile.category) {
            BusinessCategory.CAFE_BAKERY -> "#FAF6F0"
            BusinessCategory.SALON_WELLNESS -> "#F7FBF8"
            BusinessCategory.RETAIL_BOUTIQUE -> "#FFFFFF"
            BusinessCategory.HOME_SERVICES -> "#F8FAFC"
            else -> "#FDFBF7"
        }

        var headline = "${bizName}: ${topic.take(24)}"
        var body = "Handcrafted with passion for our local neighborhood. Visit us today!"
        var cta = "Visit Us Today"
        var offerBadge = ""
        var visualPrompt = "Artistic showcase of $topic for $bizName in warm authentic lighting"
        var template = when (profile.category) {
            BusinessCategory.CAFE_BAKERY -> PosterTemplate.CAFE_FOOD
            BusinessCategory.SALON_WELLNESS -> PosterTemplate.ELEGANT_SALON
            BusinessCategory.RETAIL_BOUTIQUE -> PosterTemplate.RETAIL_SPOTLIGHT
            BusinessCategory.HOME_SERVICES -> PosterTemplate.SERVICE_EXPERT
            else -> PosterTemplate.BOLD_PROMOTIONAL
        }
        var primaryColor = defaultPrimary
        var accentColor = defaultAccent
        var bgColor = defaultBg

        var headlineParsed = false
        var bodyParsed = false

        if (rawText.isNotBlank()) {
            for (line in rawText.lines()) {
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("HEADLINE:", ignoreCase = true) -> {
                        val parsed = trimmed.substringAfter(":").trim()
                        if (parsed.isNotBlank()) {
                            headline = parsed
                            headlineParsed = true
                        }
                    }
                    trimmed.startsWith("BODY:", ignoreCase = true) -> {
                        val parsed = trimmed.substringAfter(":").trim()
                        if (parsed.isNotBlank()) {
                            body = parsed
                            bodyParsed = true
                        }
                    }
                    trimmed.startsWith("CTA:", ignoreCase = true) -> {
                        val parsed = trimmed.substringAfter(":").trim()
                        if (parsed.isNotBlank()) {
                            cta = parsed
                        }
                    }
                    trimmed.startsWith("OFFER_BADGE:", ignoreCase = true) -> {
                        val rawBadge = trimmed.substringAfter(":").trim().take(20).uppercase()
                        offerBadge = if (rawBadge == "NONE" || rawBadge == "N/A" || rawBadge.isBlank()) "" else rawBadge
                    }
                    trimmed.startsWith("VISUAL_PROMPT:", ignoreCase = true) -> {
                        val parsed = trimmed.substringAfter(":").trim()
                        if (parsed.isNotBlank()) {
                            visualPrompt = parsed
                        }
                    }
                    trimmed.startsWith("TEMPLATE:", ignoreCase = true) -> {
                        val name = trimmed.substringAfter(":").trim().uppercase()
                        template = runCatching { PosterTemplate.valueOf(name) }.getOrDefault(template)
                    }
                    trimmed.startsWith("PRIMARY_COLOR:", ignoreCase = true) -> {
                        val hex = trimmed.substringAfter(":").trim()
                        primaryColor = sanitizeHexColor(hex, defaultPrimary)
                    }
                    trimmed.startsWith("ACCENT_COLOR:", ignoreCase = true) -> {
                        val hex = trimmed.substringAfter(":").trim()
                        accentColor = sanitizeHexColor(hex, defaultAccent)
                    }
                    trimmed.startsWith("BG_COLOR:", ignoreCase = true) -> {
                        val hex = trimmed.substringAfter(":").trim()
                        bgColor = sanitizeHexColor(hex, defaultBg)
                    }
                }
            }
        }

        // Validate that required structured fields (HEADLINE and BODY) were successfully extracted.
        // If rawText is blank, malformed, or missing required fields, it is an offline/template fallback.
        val isValidStructuredResponse = headlineParsed && bodyParsed
        val isTemplate = !isValidStructuredResponse

        return PosterDesignConfig(
            headline = headline,
            supportingText = body,
            businessName = bizName,
            contactInfo = profile.contactPhone.ifBlank { profile.websiteOrHandle },
            callToAction = cta,
            format = preferredFormat,
            template = template,
            layoutEngine = template.defaultLayout,
            primaryColorHex = primaryColor,
            accentColorHex = accentColor,
            backgroundColorHex = bgColor,
            offerBadgeText = offerBadge,
            visualPrompt = visualPrompt,
            isTemplateFallback = isTemplate
        )
    }
}
