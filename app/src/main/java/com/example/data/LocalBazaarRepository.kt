package com.example.data

import com.example.model.AppPreferences
import com.example.model.BazaarDate
import com.example.model.BusinessCategory
import com.example.model.BusinessProfile
import com.example.model.ContentType
import com.example.model.IntegrationStatusItem
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.SocialPlatform
import com.example.model.UserAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Local in-memory repository for Phase 1 foundation & UI demonstrations.
 * No live Firebase/Firestore/Gemini network calls are made in this phase.
 */
class LocalBazaarRepository : BazaarRepository {

    private val _userAccount = MutableStateFlow(UserAccount())
    override val userAccount: StateFlow<UserAccount> = _userAccount.asStateFlow()

    private val _businessProfile = MutableStateFlow(defaultSampleBusiness())
    override val businessProfile: StateFlow<BusinessProfile> = _businessProfile.asStateFlow()

    private val _posts = MutableStateFlow(seedDemoPosts())
    override val posts: StateFlow<List<MarketingPost>> = _posts.asStateFlow()

    private val _acknowledgedRecommendations = MutableStateFlow<Set<String>>(emptySet())
    override val acknowledgedRecommendations: StateFlow<Set<String>> =
        _acknowledgedRecommendations.asStateFlow()

    private val _preferences = MutableStateFlow(AppPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    override suspend fun signInLocal(email: String, displayName: String) {
        _userAccount.value = UserAccount(
            id = "local-user-${email.hashCode()}",
            fullName = displayName.ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } },
            email = email,
            isSignedIn = true,
            isLocalPreviewMode = true
        )
    }

    override suspend fun registerLocal(fullName: String, email: String) {
        _userAccount.value = UserAccount(
            id = "local-user-${email.hashCode()}",
            fullName = fullName,
            email = email,
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        // Reset onboarding flag for newly registered business owner
        _businessProfile.value = BusinessProfile(isOnboarded = false)
    }

    override suspend fun continueAsPreviewGuest() {
        _userAccount.value = UserAccount(
            id = "local-demo-owner",
            fullName = "Deccan Chai Owner",
            email = "owner@deccanchai.local",
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        if (!_businessProfile.value.isOnboarded) {
            _businessProfile.value = defaultSampleBusiness()
        }
    }

    override suspend fun signOut() {
        _userAccount.value = UserAccount(isSignedIn = false)
    }

    override suspend fun saveBusinessProfile(profile: BusinessProfile) {
        _businessProfile.value = profile.copy(isOnboarded = true)
    }

    override suspend fun addOrUpdatePost(post: MarketingPost) {
        _posts.update { current ->
            val index = current.indexOfFirst { it.id == post.id }
            if (index >= 0) {
                current.toMutableList().apply { set(index, post) }
            } else {
                listOf(post) + current
            }
        }
    }

    override suspend fun deletePost(postId: String) {
        _posts.update { current -> current.filterNot { it.id == postId } }
    }

    override suspend fun toggleRecommendationAcknowledged(recommendationId: String) {
        _acknowledgedRecommendations.update { current ->
            if (recommendationId in current) current - recommendationId else current + recommendationId
        }
    }

    override suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        _preferences.update(transform)
    }

    override suspend fun resetDemoWorkspace() {
        _businessProfile.value = defaultSampleBusiness()
        _posts.value = seedDemoPosts()
        _acknowledgedRecommendations.value = emptySet()
    }

    override fun getPhaseTwoIntegrationChecklist(): List<IntegrationStatusItem> = listOf(
        IntegrationStatusItem(
            serviceName = "Firebase Authentication",
            purpose = "Email/password & Google Sign-In session management",
            statusLabel = "Prepared • Not Connected"
        ),
        IntegrationStatusItem(
            serviceName = "Cloud Firestore",
            purpose = "Real-time sync for Business Profile, Saved Posts & Planner",
            statusLabel = "Prepared • Not Connected"
        ),
        IntegrationStatusItem(
            serviceName = "Gemini via Firebase AI Logic",
            purpose = "Live multilingual caption & campaign generation in Studio",
            statusLabel = "Prepared • Not Connected"
        ),
        IntegrationStatusItem(
            serviceName = "Firebase App Check",
            purpose = "Play Integrity protection for AI & database requests",
            statusLabel = "Prepared • Not Connected"
        )
    )

    companion object {
        fun defaultSampleBusiness(): BusinessProfile = BusinessProfile(
            businessName = "Deccan Chai",
            category = BusinessCategory.CAFE_BAKERY,
            neighborhoodCity = "Hyderabad, Telangana",
            description = "A neighbourhood chai café serving freshly brewed Irani Chai, Masala Chai, Ginger Chai and traditional snacks.",
            targetAudience = "Students, office workers and chai lovers",
            websiteOrHandle = "@deccanchai",
            operatingHours = "Monday–Sunday, 7:00 AM – 9:00 PM",
            contactPhone = "9000000000",
            isOnboarded = true
        )

        fun seedDemoPosts(): List<MarketingPost> = emptyList()
        //fun seedDemoPosts(): List<MarketingPost> = listOf(
            //MarketingPost(
                //id = "demo-post-1",
                //title = "Cardamom Knot Morning Batch",
                //caption = "Warm out of the deck oven at 7:30 AM! Pair our cardamom morning knot with a honey oat cortado before noon.",
                //hashtags = "#SunnysideRoastery #MapleDistrictLocal #FreshBake #SupportLocal",
                //platform = SocialPlatform.INSTAGRAM,
                //contentType = ContentType.PRODUCT_SPOTLIGHT,
                //scheduledDate = BazaarDate.today(),
                //scheduledTime = "08:30 AM",
                //status = PostStatus.READY,
                //isSaved = true,
                //isDemonstrationItem = true
            //)
        //)
    }
}
