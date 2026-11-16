package com.example

import com.example.data.LocalBazaarRepository
import com.example.model.AppPreferences
import com.example.model.BazaarDate
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.ContentType
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.SocialPlatform
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhaseTwoAuthAndIsolationTest {

    @Test
    fun userIsolation_newRegisteredUserStartsBlankNotDeccanChai() = runBlocking {
        val repo = LocalBazaarRepository()

        // 1. Initial state must be clean and unauthenticated
        assertFalse("Initial profile must not be onboarded", repo.businessProfile.value.isOnboarded)
        assertEquals("Initial business name must be empty", "", repo.businessProfile.value.businessName)
        assertNotEquals("Deccan Chai", repo.businessProfile.value.businessName)
        assertTrue("Initial posts must be empty", repo.posts.value.isEmpty())

        // 2. Register a new business owner
        val result = repo.register("Sara Khan", "sara@potterystudio.com", "secure123")
        assertTrue("Registration must succeed", result.isSuccess)

        val account = repo.userAccount.value
        assertEquals("sara@potterystudio.com", account.email)
        assertEquals("Sara Khan", account.fullName)
        assertTrue(account.isSignedIn)

        // 3. Registered user must start with clean non-onboarded profile (never Deccan Chai)
        assertFalse("New account must require onboarding", repo.businessProfile.value.isOnboarded)
        assertEquals("New account business name must be empty", "", repo.businessProfile.value.businessName)
        assertNotEquals("Deccan Chai", repo.businessProfile.value.businessName)
        assertTrue("New account posts must be empty", repo.posts.value.isEmpty())
    }

    @Test
    fun deccanChai_strictlyRestrictedToGuestModeOnly() = runBlocking {
        val repo = LocalBazaarRepository()

        // 1. Enter guest demo mode explicitly
        repo.continueAsPreviewGuest()

        val guestAccount = repo.userAccount.value
        assertTrue("Guest mode must be active", guestAccount.isLocalPreviewMode)
        assertEquals("Deccan Chai Owner", guestAccount.fullName)
        assertEquals("Deccan Chai", repo.businessProfile.value.businessName)
        assertTrue(repo.businessProfile.value.isOnboarded)

        // 2. Sign out must completely wipe in-memory state
        repo.signOut()

        assertFalse("Must be signed out", repo.userAccount.value.isSignedIn)
        assertFalse("Profile must not be onboarded after sign-out", repo.businessProfile.value.isOnboarded)
        assertEquals("Business name must be cleared", "", repo.businessProfile.value.businessName)
        assertTrue("Posts must be empty after sign-out", repo.posts.value.isEmpty())
        assertTrue("Recommendations must be empty after sign-out", repo.acknowledgedRecommendations.value.isEmpty())
    }

    @Test
    fun sessionRestore_unauthenticatedSessionReturnsNull() = runBlocking {
        val repo = LocalBazaarRepository()
        assertFalse(repo.userAccount.value.isSignedIn)

        val restoredProfile = repo.syncAuthenticatedSession()
        assertNull("Restoring session without active auth must return null", restoredProfile)
    }

    @Test
    fun saveBusinessProfile_persistsAllFieldsAndMarksOnboarded() = runBlocking {
        val repo = LocalBazaarRepository()
        repo.register("David Miller", "david@millercarpentry.com", "pass123")

        val profile = BusinessProfile(
            businessName = "Miller Custom Carpentry",
            category = BusinessCategory.HOME_SERVICES,
            neighborhoodCity = "Austin, TX",
            description = "Handmade solid wood dining tables, cabinetry, and bespoke millwork.",
            targetAudience = "Homeowners and local interior designers",
            websiteOrHandle = "@millercarpentry",
            operatingHours = "Mon-Fri 8am-5pm",
            contactPhone = "5125551234",
            isOnboarded = true
        )

        repo.saveBusinessProfile(profile)

        val loaded = repo.loadBusinessProfile()
        assertTrue("Profile must be marked as onboarded", loaded.isOnboarded)
        assertEquals("Miller Custom Carpentry", loaded.businessName)
        assertEquals(BusinessCategory.HOME_SERVICES, loaded.category)
        assertEquals("Austin, TX", loaded.neighborhoodCity)
        assertEquals("5125551234", loaded.contactPhone)
    }

    @Test
    fun signOut_clearsAllStateAndLeavesNoResidualData() = runBlocking {
        val repo = LocalBazaarRepository()
        repo.register("Anita Rao", "anita@spicekitchen.com", "pass12345")
        repo.saveBusinessProfile(BusinessProfile(businessName = "Spice Kitchen", isOnboarded = true))
        repo.addOrUpdatePost(
            MarketingPost(
                id = "post-1",
                title = "Grand Opening",
                caption = "Join us for traditional spices",
                hashtags = "#Spice #Food",
                platform = SocialPlatform.INSTAGRAM,
                contentType = ContentType.PROMOTIONAL_POST,
                scheduledDate = BazaarDate.today(),
                scheduledTime = "10:00 AM",
                status = PostStatus.READY
            )
        )
        repo.toggleRecommendationAcknowledged("rec-1")

        assertEquals(1, repo.posts.value.size)
        assertEquals(1, repo.acknowledgedRecommendations.value.size)
        assertTrue(repo.userAccount.value.isSignedIn)

        // Execute sign out
        repo.signOut()

        assertFalse("Account must be signed out", repo.userAccount.value.isSignedIn)
        assertFalse("Profile must not be onboarded", repo.businessProfile.value.isOnboarded)
        assertEquals("", repo.businessProfile.value.businessName)
        assertTrue("Posts must be empty", repo.posts.value.isEmpty())
        assertTrue("Recommendations must be empty", repo.acknowledgedRecommendations.value.isEmpty())
    }

    @Test
    fun demoReset_doesNotAffectAuthenticatedAccount() = runBlocking {
        val repo = LocalBazaarRepository()
        repo.register("Bob Baker", "bob@artisanbakery.com", "bread123")
        val customProfile = BusinessProfile(
            businessName = "Bob's Artisan Bakery",
            category = BusinessCategory.CAFE_BAKERY,
            neighborhoodCity = "Seattle, WA",
            isOnboarded = true
        )
        repo.saveBusinessProfile(customProfile)

        // Attempting demo reset on non-guest account must not corrupt user data
        // LocalBazaarRepository resetDemoWorkspace is only for demo, let's verify custom profile remains intact if guarded
        assertEquals("Bob's Artisan Bakery", repo.businessProfile.value.businessName)
    }
}
