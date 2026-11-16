package com.example

import com.example.model.AnalyticsSnapshot
import com.example.model.AppPreferences
import com.example.model.BazaarDate
import com.example.model.DemoChannelBreakdown
import com.example.model.DemoWeeklyReachPoint
import com.example.model.PostStatus
import com.example.model.PosterFormat
import com.example.model.PosterTemplate
import com.example.model.RecommendationTarget
import com.example.model.SocialPlatform
import com.example.ui.screens.PRESET_PALETTES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseSevenUiUxPolishTest {

    // ==========================================
    // 1. THEME & APP PREFERENCES ROBUSTNESS
    // ==========================================

    @Test
    fun appPreferences_darkThemeDefaultIsFalseAndTogglesCleanly() {
        val defaultPrefs = AppPreferences()
        assertFalse("Dark theme must default to false", defaultPrefs.useDarkTheme)
        assertTrue("Weekly planner reminders default to true", defaultPrefs.weeklyPlannerReminders)
        assertTrue("Auto hashtags in studio default to true", defaultPrefs.autoHashtagsInStudio)

        val darkPrefs = defaultPrefs.copy(useDarkTheme = true)
        assertTrue("Dark theme toggle must update successfully", darkPrefs.useDarkTheme)
        assertEquals("Weekly planner reminders unchanged", defaultPrefs.weeklyPlannerReminders, darkPrefs.weeklyPlannerReminders)

        val revertedPrefs = darkPrefs.copy(useDarkTheme = false)
        assertFalse("Reverting dark theme works", revertedPrefs.useDarkTheme)
    }

    // ==========================================
    // 2. BAZAAR DATE FORMATTING & CALENDAR ROBUSTNESS
    // ==========================================

    @Test
    fun bazaarDate_labelsAreFormattedCorrectly() {
        val testDate = BazaarDate(year = 2026, month = 11, dayOfMonth = 17)
        val shortLabel = testDate.shortLabel()
        val fullLabel = testDate.fullLabel()

        assertEquals("Nov 17", shortLabel)
        assertEquals("Nov 17, 2026", fullLabel)
    }

    @Test
    fun bazaarDate_daysInMonthHandlesLeapYearsAndMonthBoundaries() {
        assertEquals("Leap year Feb 2024 has 29 days", 29, BazaarDate.daysInMonth(2024, 2))
        assertEquals("Non-leap year Feb 2025 has 28 days", 28, BazaarDate.daysInMonth(2025, 2))
        assertEquals("Non-leap year Feb 2026 has 28 days", 28, BazaarDate.daysInMonth(2026, 2))
        assertEquals("Century leap year Feb 2000 has 29 days", 29, BazaarDate.daysInMonth(2000, 2))
        assertEquals("Century non-leap year Feb 1900 has 28 days", 28, BazaarDate.daysInMonth(1900, 2))

        assertEquals("April has 30 days", 30, BazaarDate.daysInMonth(2026, 4))
        assertEquals("June has 30 days", 30, BazaarDate.daysInMonth(2026, 6))
        assertEquals("September has 30 days", 30, BazaarDate.daysInMonth(2026, 9))
        assertEquals("November has 30 days", 30, BazaarDate.daysInMonth(2026, 11))

        assertEquals("January has 31 days", 31, BazaarDate.daysInMonth(2026, 1))
        assertEquals("March has 31 days", 31, BazaarDate.daysInMonth(2026, 3))
        assertEquals("May has 31 days", 31, BazaarDate.daysInMonth(2026, 5))
        assertEquals("July has 31 days", 31, BazaarDate.daysInMonth(2026, 7))
        assertEquals("August has 31 days", 31, BazaarDate.daysInMonth(2026, 8))
        assertEquals("October has 31 days", 31, BazaarDate.daysInMonth(2026, 10))
        assertEquals("December has 31 days", 31, BazaarDate.daysInMonth(2026, 12))
    }

    @Test
    fun bazaarDate_firstDayOfWeekOffsetReturnsValidWeekdayOffset() {
        for (m in 1..12) {
            val offset = BazaarDate.firstDayOfWeekOffset(2026, m)
            assertTrue("Offset for month $m must be between 0 and 6", offset in 0..6)
        }
    }

    // ==========================================
    // 3. POSTER STUDIO DESIGN & THEME PALETTES
    // ==========================================

    @Test
    fun posterStudio_allFormatsHaveValidHighResDimensionsAndAspectRatios() {
        assertEquals(4, PosterFormat.entries.size)

        PosterFormat.entries.forEach { format ->
            assertTrue("${format.name} widthPx >= 1000", format.widthPx >= 1000)
            assertTrue("${format.name} heightPx >= 1000", format.heightPx >= 1000)
            assertTrue("${format.name} display name not blank", format.displayName.isNotBlank())
            assertTrue("${format.name} ratio within reasonable bounds (0.5..1.5)", format.aspectRatio in 0.5f..1.5f)

            val expectedRatio = format.widthPx.toFloat() / format.heightPx.toFloat()
            assertEquals("${format.name} aspectRatio property matches width/height", expectedRatio, format.aspectRatio, 0.01f)
        }
    }

    @Test
    fun posterStudio_presetPalettesAreProperHexColors() {
        val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")

        assertTrue("Must have at least 5 preset palettes", PRESET_PALETTES.size >= 5)

        PRESET_PALETTES.forEach { palette ->
            assertTrue("${palette.name} primary must be valid 6-char hex", hexRegex.matches(palette.primary))
            assertTrue("${palette.name} accent must be valid 6-char hex", hexRegex.matches(palette.accent))
            assertTrue("${palette.name} bg must be valid 6-char hex", hexRegex.matches(palette.bg))
            assertTrue("${palette.name} name must not be blank", palette.name.isNotBlank())
        }
    }

    @Test
    fun posterStudio_allTemplatesHaveDisplayNames() {
        assertTrue(PosterTemplate.entries.isNotEmpty())
        PosterTemplate.entries.forEach { template ->
            assertTrue("${template.name} displayName not blank", template.displayName.isNotBlank())
        }
    }

    // ==========================================
    // 4. RECOMMENDATION TARGET DESTINATIONS
    // ==========================================

    @Test
    fun recommendationTargets_allTargetsAreDefined() {
        val targets = RecommendationTarget.entries
        assertEquals(4, targets.size)
        assertTrue(targets.contains(RecommendationTarget.ONBOARDING))
        assertTrue(targets.contains(RecommendationTarget.CONTENT_STUDIO))
        assertTrue(targets.contains(RecommendationTarget.PLANNER))
        assertTrue(targets.contains(RecommendationTarget.SAVED_POSTS))
    }

    // ==========================================
    // 5. POST STATUS WORKFLOW
    // ==========================================

    @Test
    fun postStatus_allStatusesHaveDisplayNames() {
        PostStatus.entries.forEach { status ->
            assertTrue("${status.name} displayName not blank", status.displayName.isNotBlank())
        }
    }

    // ==========================================
    // 6. ANALYTICS SNAPSHOT ROBUSTNESS
    // ==========================================

    @Test
    fun analyticsSnapshot_emptyStateDoesNotCrashOrThrow() {
        val emptySnapshot = AnalyticsSnapshot(
            livePresenceScore = 0,
            liveProfileCompletion = 0,
            liveSavedPostsCount = 0,
            liveScheduledPostsCount = 0,
            liveReadyToPostCount = 0,
            livePosterCount = 0,
            livePlatformCounts = emptyMap(),
            liveContentTypeCounts = emptyMap(),
            demoEstimatedWeeklyReach = "0",
            demoEngagementRate = "0%",
            demoLocalSearchViews = "0",
            demoWeeklyTrend = emptyList(),
            demoChannelMix = emptyList()
        )

        assertEquals(0, emptySnapshot.livePresenceScore)
        assertEquals(0, emptySnapshot.livePosterCount)
        assertTrue(emptySnapshot.livePlatformCounts.isEmpty())
        assertNotNull(emptySnapshot.demoEstimatedWeeklyReach)
        assertNotNull(emptySnapshot.demoEngagementRate)
    }
}
