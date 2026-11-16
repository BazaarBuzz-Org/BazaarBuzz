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
 * Local in-memory repository for Guest/Demo mode and UI previews.
 * Deccan Chai sample data is strictly isolated to guest demo mode.
 */
class LocalBazaarRepository : BazaarRepository {

    private val _userAccount = MutableStateFlow(UserAccount())
    override val userAccount: StateFlow<UserAccount> = _userAccount.asStateFlow()

    private val _businessProfile = MutableStateFlow(BusinessProfile(isOnboarded = false))
    override val businessProfile: StateFlow<BusinessProfile> = _businessProfile.asStateFlow()

    private val _posts = MutableStateFlow<List<MarketingPost>>(emptyList())
    override val posts: StateFlow<List<MarketingPost>> = _posts.asStateFlow()

    private val _acknowledgedRecommendations = MutableStateFlow<Set<String>>(emptySet())
    override val acknowledgedRecommendations: StateFlow<Set<String>> =
        _acknowledgedRecommendations.asStateFlow()

    private val _preferences = MutableStateFlow(AppPreferences())
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    override suspend fun signIn(email: String, password: String): Result<UserAccount> {
        val cleanEmail = email.trim()
        val account = UserAccount(
            id = "local-user-${cleanEmail.hashCode()}",
            fullName = cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
            email = cleanEmail,
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        _userAccount.value = account
        return Result.success(account)
    }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<UserAccount> {
        val cleanEmail = email.trim()
        val cleanName = fullName.trim()
        val account = UserAccount(
            id = "local-user-${cleanEmail.hashCode()}",
            fullName = cleanName.ifBlank { "Business Owner" },
            email = cleanEmail,
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        _userAccount.value = account
        _businessProfile.value = BusinessProfile(isOnboarded = false)
        _posts.value = emptyList()
        _acknowledgedRecommendations.value = emptySet()
        return Result.success(account)
    }

    override suspend fun signInLocal(email: String, displayName: String) {
        val cleanEmail = email.trim()
        _userAccount.value = UserAccount(
            id = "local-user-${cleanEmail.hashCode()}",
            fullName = displayName.ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } },
            email = cleanEmail,
            isSignedIn = true,
            isLocalPreviewMode = true
        )
    }

    override suspend fun registerLocal(fullName: String, email: String) {
        val cleanEmail = email.trim()
        _userAccount.value = UserAccount(
            id = "local-user-${cleanEmail.hashCode()}",
            fullName = fullName.trim(),
            email = cleanEmail,
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        _businessProfile.value = BusinessProfile(isOnboarded = false)
        _posts.value = emptyList()
        _acknowledgedRecommendations.value = emptySet()
    }

    override suspend fun continueAsPreviewGuest() {
        _userAccount.value = UserAccount(
            id = "local-demo-owner",
            fullName = "Deccan Chai Owner",
            email = "owner@deccanchai.local",
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        _businessProfile.value = defaultSampleBusiness()
        _posts.value = seedDemoPosts()
        _acknowledgedRecommendations.value = emptySet()
    }

    override suspend fun signOut() {
        _userAccount.value = UserAccount(isSignedIn = false)
        _businessProfile.value = BusinessProfile(isOnboarded = false)
        _posts.value = emptyList()
        _acknowledgedRecommendations.value = emptySet()
    }

    override suspend fun saveBusinessProfile(profile: BusinessProfile) {
        _businessProfile.value = profile.copy(isOnboarded = true)
    }

    override suspend fun loadBusinessProfile(): BusinessProfile {
        return _businessProfile.value
    }

    override suspend fun loadPosts(): List<MarketingPost> {
        return _posts.value
    }

    override suspend fun syncAuthenticatedSession(): BusinessProfile? {
        return if (_userAccount.value.isSignedIn) _businessProfile.value else null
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
            purpose = "Email/password & session management",
            statusLabel = "Local Mode • Guest Session"
        ),
        IntegrationStatusItem(
            serviceName = "Cloud Firestore",
            purpose = "In-memory profile and post storage",
            statusLabel = "Local In-Memory"
        ),
        IntegrationStatusItem(
            serviceName = "Gemini via Firebase AI Logic",
            purpose = "Smart template composer",
            statusLabel = "Template Composer Active"
        ),
        IntegrationStatusItem(
            serviceName = "Poster Studio Engine",
            purpose = "Native Canvas rendering & PNG export",
            statusLabel = "Available"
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
    }
}
