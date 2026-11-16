package com.example.data

import com.example.model.AppPreferences
import com.example.model.BusinessProfile
import com.example.model.IntegrationStatusItem
import com.example.model.MarketingPost
import com.example.model.UserAccount
import kotlinx.coroutines.flow.StateFlow

/**
 * Clean repository abstractions designed for Phase 2 integration with:
 * - Firebase Authentication
 * - Cloud Firestore
 * - Gemini via Firebase AI Logic
 * - Firebase App Check
 */
interface BazaarRepository {
    val userAccount: StateFlow<UserAccount>
    val businessProfile: StateFlow<BusinessProfile>
    val posts: StateFlow<List<MarketingPost>>
    val acknowledgedRecommendations: StateFlow<Set<String>>
    val preferences: StateFlow<AppPreferences>

    suspend fun signIn(email: String, password: String): Result<UserAccount>
    suspend fun register(fullName: String, email: String, password: String): Result<UserAccount>
    suspend fun signInLocal(email: String, displayName: String)
    suspend fun registerLocal(fullName: String, email: String)
    suspend fun continueAsPreviewGuest()
    suspend fun signOut()

    suspend fun saveBusinessProfile(profile: BusinessProfile)
    suspend fun loadBusinessProfile(): BusinessProfile
    suspend fun loadPosts(): List<MarketingPost>
    suspend fun syncAuthenticatedSession(): BusinessProfile?

    suspend fun addOrUpdatePost(post: MarketingPost)
    suspend fun deletePost(postId: String)
    suspend fun toggleRecommendationAcknowledged(recommendationId: String)
    suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences)
    suspend fun resetDemoWorkspace()

    fun getPhaseTwoIntegrationChecklist(): List<IntegrationStatusItem>
}
