package com.example.domain

import com.example.model.BusinessProfile
import com.example.model.CampaignObjective
import com.example.model.ContentLanguage
import com.example.model.ContentStudioInput
import com.example.model.ContentTone
import com.example.model.ContentType
import com.example.model.GeneratedContentDraft
import com.example.model.SocialPlatform
import java.util.UUID

/**
 * Local structured preview composer for Phase 1.
 * Will be replaced by Gemini through Firebase AI Logic in Phase 2.
 */
object ContentTemplateComposer {

    fun composePreview(
        input: ContentStudioInput,
        profile: BusinessProfile,
        variationIndex: Int
    ): GeneratedContentDraft {
        val bizName = profile.businessName.ifBlank { "Your Local Shop" }
        val neighborhood = profile.neighborhoodCity.ifBlank { "the neighborhood" }
        val subject = input.productDescription.trim().ifBlank { "our latest handpicked favorites" }
        val offer = input.promotionalOffer.trim()
        val handle = profile.websiteOrHandle.ifBlank { "@${bizName.lowercase().replace(" ", "")}" }

        val opening = when (input.tone) {
            ContentTone.WARM_FRIENDLY -> listOf(
                "Hello $neighborhood neighbors!",
                "Fresh from $bizName today:",
                "Nothing brightens the day like"
            )[variationIndex % 3]
            ContentTone.PROFESSIONAL -> listOf(
                "Introducing a curated highlight from $bizName.",
                "Crafted with care for our $neighborhood community.",
                "Elevate your week with $bizName."
            )[variationIndex % 3]
            ContentTone.PLAYFUL_ENERGETIC -> listOf(
                "Buzzing with excitement at $bizName!",
                "Stop scrolling, $neighborhood — look what just landed!",
                "Big local energy all week long!"
            )[variationIndex % 3]
            ContentTone.LOCAL_AUTHENTIC -> listOf(
                "Behind the counter at $bizName in $neighborhood:",
                "Small-batch, neighborhood-loved, and made for you.",
                "Local roots, thoughtful craft at $bizName."
            )[variationIndex % 3]
        }

        val cta = when (input.objective) {
            CampaignObjective.FOOT_TRAFFIC -> "Drop by $bizName in $neighborhood today${if (profile.operatingHours.isNotBlank()) " (${profile.operatingHours})" else ""}!"
            CampaignObjective.BRAND_AWARENESS -> "Follow $handle and share this with a neighbor who'd love it."
            CampaignObjective.SPECIAL_OFFER -> if (offer.isNotBlank()) "Mention this post to claim: $offer." else "Ask our team in-store about today's special bundle."
            CampaignObjective.COMMUNITY_TRUST -> "Tell us your favorite pick in the comments — we love hearing from $neighborhood!"
        }

        val offerLine = if (offer.isNotBlank()) "\n\nSpecial perk: $offer" else ""
        val languageNote = when (input.language) {
            ContentLanguage.ENGLISH -> ""
            ContentLanguage.SPANISH -> "\n\n[Bilingual/Spanish preview note: ¡Visítanos hoy en $neighborhood!]"
            ContentLanguage.FRENCH -> "\n\n[French preview note: Passez nous voir à $neighborhood !]"
            ContentLanguage.HINDI -> "\n\n[Hindi preview note: आज ही हमारे स्थानीय स्टोर पर पधारें!]"
            ContentLanguage.BILINGUAL -> "\n\n[Bilingual tag: Welcome neighbors • ¡Bienvenidos!]"
        }

        val caption = when (input.platform) {
            SocialPlatform.INSTAGRAM -> "$opening\n\nWe're spotlighting $subject.$offerLine\n\n$cta$languageNote"
            SocialPlatform.THREADS -> "Quick update from $bizName ($neighborhood): $subject.$offerLine\n\n$cta"
            SocialPlatform.FACEBOOK -> "$opening\n\nAt $bizName, we are proud to bring $subject to $neighborhood.$offerLine\n\n$cta$languageNote"
            SocialPlatform.GOOGLE_BUSINESS -> "Update from $bizName ($neighborhood): Featured ${input.contentType.displayName.lowercase()} — $subject.$offerLine\n\n$cta"
            SocialPlatform.WHATSAPP -> "Hey neighbors! $opening Spotlighting $subject at $bizName.$offerLine $cta"
            SocialPlatform.LINKEDIN -> "$bizName Community Update: How we're serving $neighborhood with $subject.$offerLine\n\n$cta"
        }

        val title = "${input.contentType.displayName}: ${subject.take(36)}${if (subject.length > 36) "…" else ""}"

        val cityTag = neighborhood.replace(Regex("[^A-Za-z0-9]"), "")
        val bizTag = bizName.replace(Regex("[^A-Za-z0-9]"), "")
        val hashtags = buildList {
            add("#$bizTag")
            if (cityTag.isNotBlank()) add("#${cityTag}Local")
            add("#SupportLocal")
            add("#SmallBusinessBuzz")
            if (input.contentType == ContentType.SEASONAL_OFFER) add("#WeekendSpecial")
        }.joinToString(" ")

        val visualPrompt = "Visual Concept: High-quality product spotlight of $subject for $bizName, warm natural lighting and clean styling."

        return GeneratedContentDraft(
            id = UUID.randomUUID().toString(),
            title = title,
            caption = caption,
            hashtags = hashtags,
            callToAction = cta,
            platform = input.platform,
            contentType = input.contentType,
            variationIndex = variationIndex,
            isPreviewTemplate = true,
            visualPrompt = visualPrompt
        )
    }
}
