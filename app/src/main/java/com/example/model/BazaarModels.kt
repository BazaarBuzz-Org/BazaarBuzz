package com.example.model

import java.util.Calendar

data class BazaarDate(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int
) : Comparable<BazaarDate> {
    override fun compareTo(other: BazaarDate): Int {
        return compareValuesBy(this, other, { it.year }, { it.month }, { it.dayOfMonth })
    }

    fun shortLabel(): String {
        val monthNames = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val m = monthNames.getOrElse(month - 1) { "Jan" }
        return "$m $dayOfMonth"
    }

    fun fullLabel(): String = "${shortLabel()}, $year"

    companion object {
        fun today(): BazaarDate {
            val cal = Calendar.getInstance()
            return BazaarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun plusDays(days: Int): BazaarDate {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, days)
            return BazaarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun daysInMonth(year: Int, month: Int): Int {
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month - 1)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        // Returns 0 for Sun, 1 for Mon ... 6 for Sat
        fun firstDayOfWeekOffset(year: Int, month: Int): Int {
            val cal = Calendar.getInstance()
            cal.set(Calendar.YEAR, year)
            cal.set(Calendar.MONTH, month - 1)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        }
    }
}

data class UserAccount(
    val id: String = "local-preview-user",
    val fullName: String = "",
    val email: String = "",
    val isSignedIn: Boolean = false,
    val isLocalPreviewMode: Boolean = true
)

data class BusinessProfile(
    val businessName: String = "",
    val category: BusinessCategory = BusinessCategory.CAFE_BAKERY,
    val neighborhoodCity: String = "",
    val description: String = "",
    val targetAudience: String = "",
    val websiteOrHandle: String = "",
    val operatingHours: String = "",
    val contactPhone: String = "",
    val isOnboarded: Boolean = false
) {
    val completionPercentage: Int
        get() {
            val checks = listOf(
                businessName.isNotBlank(),
                neighborhoodCity.isNotBlank(),
                description.trim().length >= 15,
                targetAudience.isNotBlank(),
                websiteOrHandle.isNotBlank(),
                operatingHours.isNotBlank(),
                contactPhone.isNotBlank()
            )
            val completed = checks.count { it }
            return ((completed.toFloat() / checks.size) * 100).toInt()
        }
}

enum class BusinessCategory(val displayName: String) {
    CAFE_BAKERY("Cafe & Bakery"),
    RETAIL_BOUTIQUE("Retail Boutique"),
    SALON_WELLNESS("Salon & Wellness"),
    HOME_SERVICES("Home Services"),
    FITNESS_STUDIO("Fitness Studio"),
    FOOD_MARKET("Local Food Market")
}

data class PresenceCategoryScore(
    val id: String,
    val title: String,
    val subtitle: String,
    val score: Int,
    val maxScore: Int,
    val statusNote: String
) {
    val progress: Float get() = if (maxScore == 0) 0f else (score.toFloat() / maxScore).coerceIn(0f, 1f)
}

data class ScoreRecommendation(
    val id: String,
    val title: String,
    val impactLabel: String,
    val description: String,
    val targetDestination: RecommendationTarget,
    val isAcknowledged: Boolean = false
)

enum class RecommendationTarget {
    ONBOARDING,
    CONTENT_STUDIO,
    PLANNER,
    SAVED_POSTS
}

data class PresenceScoreReport(
    val overallScore: Int,
    val ratingLabel: String,
    val categories: List<PresenceCategoryScore>,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val recommendations: List<ScoreRecommendation>
)

enum class SocialPlatform(val displayName: String, val shortTag: String) {
    INSTAGRAM("Instagram", "IG"),
    THREADS("Threads", "TH"),
    LINKEDIN("LinkedIn", "IN"),
    GOOGLE_BUSINESS("Google Business", "GBP"),
    FACEBOOK("Facebook", "FB"),
    WHATSAPP("WhatsApp Status", "WA")
}

enum class ContentType(val displayName: String) {
    PROMOTIONAL_POST("Promotional Post"),
    PRODUCT_ANNOUNCEMENT("Product Announcement"),
    SERVICE_ADVERTISEMENT("Service Advertisement"),
    FESTIVAL_CAMPAIGN("Festival Campaign"),
    SPECIAL_OFFER("Special Offer"),
    BUSINESS_ANNOUNCEMENT("Business Announcement"),
    ENGAGEMENT_POST("Engagement Post"),
    EDUCATIONAL_POST("Educational Post"),
    STORY_UPDATE("Story Update"),
    PRODUCT_SPOTLIGHT("Product Spotlight"),
    SEASONAL_OFFER("Seasonal Offer"),
    EVENT_INVITE("Event Invite")
}

enum class PosterFormat(
    val displayName: String,
    val widthPx: Int,
    val heightPx: Int,
    val aspectRatio: Float
) {
    INSTAGRAM_SQUARE("Instagram Square (1:1)", 1080, 1080, 1.0f),
    INSTAGRAM_PORTRAIT("Instagram Portrait (4:5)", 1080, 1350, 0.8f),
    INSTAGRAM_STORY("Instagram Story (9:16)", 1080, 1920, 0.5625f),
    PROMO_BANNER("Promotional Poster (3:4)", 1080, 1440, 0.75f)
}

enum class PosterLayoutEngine(val displayName: String) {
    HERO_OFFER("Hero Offer & Big Typography"),
    EDITORIAL_MINIMALIST("Editorial Minimalist"),
    BADGE_SHOWCASE("Badge & Showcase")
}

enum class PosterTemplate(
    val displayName: String,
    val defaultLayout: PosterLayoutEngine = PosterLayoutEngine.HERO_OFFER
) {
    MINIMAL_MODERN("Minimal Modern", PosterLayoutEngine.EDITORIAL_MINIMALIST),
    BOLD_PROMOTIONAL("Bold Promotional", PosterLayoutEngine.HERO_OFFER),
    ELEGANT_SALON("Elegant & Wellness", PosterLayoutEngine.EDITORIAL_MINIMALIST),
    CAFE_FOOD("Café & Food Special", PosterLayoutEngine.BADGE_SHOWCASE),
    RETAIL_SPOTLIGHT("Retail Product", PosterLayoutEngine.HERO_OFFER),
    FESTIVAL_OFFER("Festival Celebration", PosterLayoutEngine.BADGE_SHOWCASE),
    SERVICE_EXPERT("Local Services", PosterLayoutEngine.EDITORIAL_MINIMALIST)
}

data class PosterDesignConfig(
    val headline: String = "",
    val supportingText: String = "",
    val businessName: String = "",
    val contactInfo: String = "",
    val callToAction: String = "",
    val format: PosterFormat = PosterFormat.INSTAGRAM_SQUARE,
    val template: PosterTemplate = PosterTemplate.MINIMAL_MODERN,
    val layoutEngine: PosterLayoutEngine = template.defaultLayout,
    val primaryColorHex: String = "#1D3A2F",
    val accentColorHex: String = "#F5B731",
    val backgroundColorHex: String = "#F9F6F0",
    val visualPrompt: String = "",
    val offerBadgeText: String = "",
    val localImagePath: String? = null,
    val isTemplateFallback: Boolean = false
)

data class PosterStudioUiState(
    val topic: String = "",
    val headline: String = "",
    val supportingText: String = "",
    val callToAction: String = "Visit Us Today",
    val format: PosterFormat = PosterFormat.INSTAGRAM_SQUARE,
    val template: PosterTemplate = PosterTemplate.BOLD_PROMOTIONAL,
    val layoutEngine: PosterLayoutEngine = PosterLayoutEngine.HERO_OFFER,
    val primaryColorHex: String = "#1D3A2F",
    val accentColorHex: String = "#F5B731",
    val backgroundColorHex: String = "#FDFBF7",
    val visualPrompt: String = "",
    val offerBadgeText: String = "",
    val isAiCustomTheme: Boolean = false,
    val aiThemeName: String = "AI Suggested Theme",
    val isGeneratingConcept: Boolean = false,
    val isRenderingPoster: Boolean = false,
    val renderedPosterFile: java.io.File? = null,
    val suggestedConcept: PosterDesignConfig? = null,
    val statusMessage: String? = null
)

enum class CampaignObjective(val displayName: String) {
    FOOT_TRAFFIC("Walk-In Foot Traffic"),
    BRAND_AWARENESS("Local Awareness"),
    SPECIAL_OFFER("Promo Redemption"),
    COMMUNITY_TRUST("Community Trust")
}

enum class ContentTone(val displayName: String) {
    WARM_FRIENDLY("Warm & Friendly"),
    PROFESSIONAL("Polished & Pro"),
    PLAYFUL_ENERGETIC("Playful & Upbeat"),
    LOCAL_AUTHENTIC("Neighborhood Story")
}

enum class ContentLanguage(val displayName: String) {
    ENGLISH("English"),
    SPANISH("Spanish"),
    FRENCH("French"),
    HINDI("Hindi"),
    BILINGUAL("English + Local")
}

data class ContentStudioInput(
    val platform: SocialPlatform = SocialPlatform.INSTAGRAM,
    val contentType: ContentType = ContentType.PROMOTIONAL_POST,
    val productDescription: String = "",
    val promotionalOffer: String = "",
    val objective: CampaignObjective = CampaignObjective.FOOT_TRAFFIC,
    val tone: ContentTone = ContentTone.WARM_FRIENDLY,
    val language: ContentLanguage = ContentLanguage.ENGLISH
)

data class GeneratedContentDraft(
    val id: String,
    val title: String,
    val caption: String,
    val hashtags: String,
    val callToAction: String,
    val platform: SocialPlatform,
    val contentType: ContentType,
    val variationIndex: Int,
    val isPreviewTemplate: Boolean = true,
    val visualPrompt: String = ""
)

enum class PostStatus(val displayName: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    READY("Ready to Post"),
    PUBLISHED_LOCAL("Marked Posted")
}

data class MarketingPost(
    val id: String,
    val title: String,
    val caption: String,
    val hashtags: String,
    val platform: SocialPlatform,
    val contentType: ContentType,
    val scheduledDate: BazaarDate?,
    val scheduledTime: String,
    val status: PostStatus,
    val isSaved: Boolean = true,
    val isDemonstrationItem: Boolean = false,
    val posterLocalPath: String? = null
)

data class DemoChannelBreakdown(
    val platform: SocialPlatform,
    val sharePercent: Int,
    val sampleEngagementRate: String
)

data class DemoWeeklyReachPoint(
    val dayLabel: String,
    val relativeValue: Float
)

data class AnalyticsSnapshot(
    val liveSavedPostsCount: Int,
    val liveScheduledPostsCount: Int,
    val liveProfileCompletion: Int,
    val livePresenceScore: Int,
    val livePosterCount: Int = 0,
    val livePlatformCounts: Map<SocialPlatform, Int> = emptyMap(),
    val liveContentTypeCounts: Map<ContentType, Int> = emptyMap(),
    val liveReadyToPostCount: Int = 0,
    val livePublishedCount: Int = 0,
    val demoEstimatedWeeklyReach: String,
    val demoEngagementRate: String,
    val demoLocalSearchViews: String,
    val demoWeeklyTrend: List<DemoWeeklyReachPoint>,
    val demoChannelMix: List<DemoChannelBreakdown>
)

data class AppPreferences(
    val weeklyPlannerReminders: Boolean = true,
    val scoreCheckInAlerts: Boolean = true,
    val useDarkTheme: Boolean = false,
    val autoHashtagsInStudio: Boolean = true
)

data class IntegrationStatusItem(
    val serviceName: String,
    val purpose: String,
    val statusLabel: String
)
