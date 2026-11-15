package com.example

import com.example.data.LocalBazaarRepository
import com.example.domain.ContentTemplateComposer
import com.example.domain.PresenceScoringEngine
import com.example.model.BusinessProfile
import com.example.model.ContentStudioInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun presenceScoringEngine_calculatesFourCategoriesOutOf100() {
        val sampleProfile = LocalBazaarRepository.defaultSampleBusiness()
        val samplePosts = LocalBazaarRepository.seedDemoPosts()

        val report = PresenceScoringEngine.evaluate(sampleProfile, samplePosts)
        assertEquals(4, report.categories.size)
        assertTrue(report.overallScore in 1..100)
        assertTrue(report.categories.all { it.maxScore == 25 && it.score in 0..25 })
    }

    @Test
    fun presenceScoringEngine_emptyProfileScoresLowAndGivesRecommendations() {
        val report = PresenceScoringEngine.evaluate(BusinessProfile(), emptyList())
        assertEquals(0, report.overallScore)
        assertTrue(report.recommendations.isNotEmpty())
        assertTrue(report.weaknesses.isNotEmpty())
    }

    @Test
    fun contentTemplateComposer_generatesPreviewDraft() {
        val draft = ContentTemplateComposer.composePreview(
            input = ContentStudioInput(productDescription = "Artisan Honey Croissant"),
            profile = LocalBazaarRepository.defaultSampleBusiness(),
            variationIndex = 0
        )
        assertTrue(draft.isPreviewTemplate)
        assertTrue(draft.caption.contains("Artisan Honey Croissant"))
        assertTrue(draft.hashtags.isNotBlank())
    }
}
