package com.example.domain

/**
 * Utility helper for tailoring social media content into concise, poster-friendly text.
 * Ensures social media artifacts (hashtags, link-in-bio, comment-below) are stripped
 * while preserving the promotional offer, product essence, and call to action.
 */
object PosterContentHelper {

    /**
     * Derives a concise, readable supporting message (max ~130-140 chars, 1-2 punchy sentences)
     * suitable for promotional poster typography without overflowing fixed canvas bounds.
     */
    fun derivePosterSupportingText(caption: String, offerTopic: String = ""): String {
        if (caption.isBlank()) {
            return if (offerTopic.isNotBlank()) {
                "Enjoy our $offerTopic. Handcrafted with passion for our local community."
            } else {
                "Experience our handcrafted quality and authentic neighborhood service."
            }
        }

        // 1. Remove inline and trailing hashtags
        val textWithoutHashtags = caption.replace(Regex("#\\S+"), " ").trim()

        if (textWithoutHashtags.isBlank()) {
            return if (offerTopic.isNotBlank()) {
                "Exclusive special: $offerTopic. Visit us today!"
            } else {
                "Handcrafted quality and warm service for our local neighborhood."
            }
        }

        // 2. Break into sentences by sentence terminators or line breaks
        val rawSentences = textWithoutHashtags.split(Regex("(?<=[.!?])\\s+|\\r?\\n+"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotBlank() }

        // 3. Filter out sentences containing social media call-to-actions
        val socialPatterns = listOf(
            "link in bio",
            "link in our bio",
            "tap the link",
            "comment below",
            "tag a friend",
            "dm us",
            "follow us",
            "swipe up"
        )
        val validSentences = rawSentences.filter { sentence ->
            socialPatterns.none { pattern -> sentence.contains(pattern, ignoreCase = true) }
        }

        if (validSentences.isEmpty()) {
            return if (offerTopic.isNotBlank()) {
                "Exclusive special: $offerTopic. Visit us today!"
            } else {
                "Handcrafted quality and warm service for our local neighborhood."
            }
        }

        // 4. Find if there is an explicit sentence mentioning the offer or discount
        val offerKeywords = listOf("offer", "special", "deal", "discount", "free", "off", "save", "bogo")
        val offerSentence = validSentences.firstOrNull { s ->
            offerKeywords.any { kw -> s.contains(kw, ignoreCase = true) }
        }

        val firstSentence = validSentences.first()

        val builder = StringBuilder()
        if (offerSentence != null && offerSentence != firstSentence) {
            // Prioritize first sentence (hook) + offer sentence if both fit
            builder.append(firstSentence)
            if (builder.length + offerSentence.length + 1 <= 140) {
                builder.append(" ").append(offerSentence)
            }
        } else {
            // Take first 1 or 2 sentences within ~140 chars
            for (sentence in validSentences) {
                if (builder.isEmpty()) {
                    builder.append(sentence)
                } else if (builder.length + sentence.length + 1 <= 140) {
                    builder.append(" ").append(sentence)
                } else {
                    break
                }
            }
        }

        val result = builder.toString().trim()
        return if (result.length > 140) {
            result.take(137).trimEnd() + "..."
        } else {
            result
        }
    }

    /**
     * Derives a faithful, punchy badge from the user's actual promotional offer.
     * Preserves percentage discounts, Buy 1 Get 1, free delivery, special packages, and custom messages.
     * Never replaces a specific offer with a generic one.
     * If no promotional offer was entered, returns an empty string (never invents a fake badge).
     */
    fun deriveOfferBadgeText(promotionalOffer: String = "", topic: String = ""): String {
        val trimmed = promotionalOffer.trim()
        if (trimmed.isBlank()) {
            return "" // If no offer was provided, do not invent one or show a misleading badge
        }

        val upper = trimmed.uppercase()
        return when {
            upper.contains("BUY 1 GET 1") || upper.contains("BOGO") || upper.contains("2 FOR 1") -> "BUY 1 GET 1"
            upper.contains("BUY 2 GET 1") -> "BUY 2 GET 1"
            upper.contains("FREE DELIVERY") -> "FREE DELIVERY"
            Regex("\\d+\\s*%\\s*OFF").containsMatchIn(upper) -> {
                Regex("\\d+\\s*%\\s*OFF").find(upper)!!.value.replace(Regex("\\s+"), " ")
            }
            Regex("\\d+\\s*%").containsMatchIn(upper) -> {
                val match = Regex("\\d+\\s*%").find(upper)!!.value.replace(Regex("\\s+"), "")
                "$match OFF"
            }
            Regex("\\bFLAT\\s*\\d+\\b").containsMatchIn(upper) -> {
                Regex("\\bFLAT\\s*\\d+\\b").find(upper)!!.value
            }
            trimmed.length <= 18 -> trimmed.uppercase()
            else -> trimmed.take(16).trimEnd().uppercase() + "..."
        }
    }

    /**
     * Derives a concise, punchy button CTA label (max ~25 chars) suitable for a poster action button.
     * Replaces long sentence-style CTAs with crisp marketing action triggers while preserving
     * short, pre-formulated button labels.
     */
    fun derivePosterCallToAction(draftCta: String, offerTopic: String = ""): String {
        val trimmed = draftCta.trim()
        // If it's already a short punchy button label (<= 25 chars) and not a sentence with contact info, keep it
        if (trimmed.isNotBlank() && trimmed.length <= 25 &&
            !trimmed.contains("http", ignoreCase = true) &&
            !trimmed.contains("@") &&
            !trimmed.contains("call ", ignoreCase = true) &&
            !trimmed.contains("visit us today at", ignoreCase = true) &&
            !trimmed.contains("drop by", ignoreCase = true) &&
            !trimmed.contains("mention this post", ignoreCase = true)
        ) {
            return trimmed
        }

        val combined = "$trimmed $offerTopic".uppercase()
        return when {
            combined.contains("ORDER") -> "Order Now"
            combined.contains("BOOK") -> "Book Appointment"
            combined.contains("CLAIM") || combined.contains("OFFER") || combined.contains("DISCOUNT") || combined.contains("DEAL") -> "Claim Offer"
            combined.contains("TASTE") || combined.contains("BREW") || combined.contains("COFFEE") || combined.contains("MENU") -> "Taste Today"
            combined.contains("SHOP") || combined.contains("BUY") -> "Shop Now"
            combined.contains("VISIT") -> "Visit Us Today"
            else -> "Visit Us Today"
        }
    }
}
