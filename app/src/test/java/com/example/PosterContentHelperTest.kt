package com.example

import com.example.domain.PosterContentHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterContentHelperTest {

    @Test
    fun derivePosterSupportingText_stripsHashtagsAndSocialCalls() {
        val rawSocialCaption = "Beat the afternoon heat with our signature slow-steeped cold brew! " +
                "Steeped for 18 hours with single-origin beans. " +
                "Stop by today for our 2-for-1 special. " +
                "Tap the link in bio for directions. Comment below your favorite roast! " +
                "#ArtisanRoast #ColdBrew #CoffeeLover #Indiranagar"

        val result = PosterContentHelper.derivePosterSupportingText(rawSocialCaption)

        assertFalse("Result must not contain hashtags", result.contains("#"))
        assertFalse("Result must not contain 'link in bio'", result.contains("link in bio", ignoreCase = true))
        assertFalse("Result must not contain 'comment below'", result.contains("comment below", ignoreCase = true))
        assertTrue("Result length must stay <= 140 chars", result.length <= 140)
        assertTrue("Result should retain product or offer hook", result.contains("cold brew", ignoreCase = true))
    }

    @Test
    fun derivePosterSupportingText_handlesBlankCaptionGracefully() {
        val result = PosterContentHelper.derivePosterSupportingText("", offerTopic = "Cold Brew Special")
        assertTrue("Result should mention offer topic", result.contains("Cold Brew Special"))
        assertTrue("Result length must stay <= 140 chars", result.length <= 140)

        val resultEmptyTopic = PosterContentHelper.derivePosterSupportingText("", "")
        assertTrue("Result should have valid default fallback text", resultEmptyTopic.isNotBlank())
        assertTrue("Result length must stay <= 140 chars", resultEmptyTopic.length <= 140)
    }

    @Test
    fun derivePosterSupportingText_handlesCaptionWithOnlyHashtags() {
        val hashtagOnly = "#Sale #Discount #Coffee #Bakery #Bangalore"
        val result = PosterContentHelper.derivePosterSupportingText(hashtagOnly, offerTopic = "Croissant Combo")
        assertTrue("Result should fall back cleanly when only hashtags provided", result.contains("Croissant Combo"))
        assertFalse("Result must not contain any #", result.contains("#"))
    }

    @Test
    fun derivePosterSupportingText_prioritizesExplicitOfferSentence() {
        val captionWithOffer = "Welcome to our sunny neighborhood café. We love serving our community daily. Enjoy our 50% discount on all pastries today only! We also have fresh juice."
        val result = PosterContentHelper.derivePosterSupportingText(captionWithOffer)

        assertTrue("Result should include the offer sentence", result.contains("discount", ignoreCase = true))
        assertTrue("Result length must stay <= 140 chars", result.length <= 140)
    }

    @Test
    fun deriveOfferBadgeText_preservesUserPromotionsAccurately() {
        // Standard promotional formats
        assertEquals("BUY 1 GET 1", PosterContentHelper.deriveOfferBadgeText("Buy 1 Get 1 Free on all lattes"))
        assertEquals("BUY 1 GET 1", PosterContentHelper.deriveOfferBadgeText("BOGO afternoon deal"))
        assertEquals("BUY 2 GET 1", PosterContentHelper.deriveOfferBadgeText("Buy 2 Get 1 Free on drinks"))
        assertEquals("50% OFF", PosterContentHelper.deriveOfferBadgeText("Flat 50% discount on coffee beans"))
        assertEquals("20% OFF", PosterContentHelper.deriveOfferBadgeText("Get 20% off your first order"))
        assertEquals("15% OFF", PosterContentHelper.deriveOfferBadgeText("15% OFF all desserts"))
        assertEquals("FREE DELIVERY", PosterContentHelper.deriveOfferBadgeText("Free Delivery on orders above $25"))

        // Custom packages and short promotional messages preserved faithfully
        assertEquals("WEEKEND COMBO", PosterContentHelper.deriveOfferBadgeText("Weekend Combo"))
        assertEquals("FESTIVE SPECIAL", PosterContentHelper.deriveOfferBadgeText("Festive Special"))
        assertEquals("BREAKFAST DEAL", PosterContentHelper.deriveOfferBadgeText("Breakfast Deal"))

        // When no offer is provided, NEVER invent a fake badge ("SPECIAL DEAL" or "15% OFF")
        assertEquals("", PosterContentHelper.deriveOfferBadgeText("", ""))
        assertEquals("", PosterContentHelper.deriveOfferBadgeText(""))
        assertEquals("", PosterContentHelper.deriveOfferBadgeText("   "))
        assertEquals("", PosterContentHelper.deriveOfferBadgeText(promotionalOffer = "", topic = "Morning Chai Calling You"))
    }

    @Test
    fun derivePosterCallToAction_handlesLongSentenceAndDerivesPunchyAction() {
        val longSentenceCta = "Visit us today at Artisan Roast Coffee, Hyderabad or call 123456789."
        val result = PosterContentHelper.derivePosterCallToAction(longSentenceCta, "Special Cold Brew")

        assertTrue("Poster CTA must be concise (<= 25 chars)", result.length <= 25)
        assertFalse("Poster CTA must not contain phone numbers", result.contains("123456789"))
        assertFalse("Poster CTA must not contain full address", result.contains("Hyderabad"))
        assertEquals("Taste Today", result)

        val offerCta = "Mention this post in-store to claim 20% discount on all retail coffee bags."
        val resultOffer = PosterContentHelper.derivePosterCallToAction(offerCta, "20% Discount")
        assertEquals("Claim Offer", resultOffer)

        val shortCta = "Order Now"
        assertEquals("Order Now", PosterContentHelper.derivePosterCallToAction(shortCta))
    }
}
