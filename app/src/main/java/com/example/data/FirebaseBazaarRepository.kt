package com.example.data

import android.util.Log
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
import com.example.domain.PosterRenderer
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Production Firebase repository for BazaarBuzz:
 * - Firebase Authentication session management (real UIDs only; no synthetic fallbacks)
 * - Cloud Firestore persistence for User Account, Business Profile, and Posts
 * - Strict user isolation under users/{uid}
 * - Confirmed Firestore writes before in-memory state updates
 * - Isolated Demo Guest mode (Deccan Chai only when explicitly requested)
 */
class FirebaseBazaarRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : BazaarRepository {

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

    private var isGuestDemoMode = false

    init {
        // Restore session if Firebase user already authenticated
        auth.currentUser?.let { user ->
            _userAccount.value = UserAccount(
                id = user.uid,
                fullName = user.displayName ?: user.email?.substringBefore("@") ?: "Business Owner",
                email = user.email ?: "",
                isSignedIn = true,
                isLocalPreviewMode = false
            )
        }
    }

    private fun currentUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User is not authenticated. Operation requires an active Firebase session.")
    }

    override suspend fun signIn(email: String, password: String): Result<UserAccount> =
        withContext(Dispatchers.IO) {
            val cleanEmail = email.trim()
            if (cleanEmail.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Email address cannot be empty."))
            }
            if (password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Password cannot be empty."))
            }

            try {
                val authResult = Tasks.await(auth.signInWithEmailAndPassword(cleanEmail, password))
                val user = authResult.user
                    ?: return@withContext Result.failure(
                        IllegalStateException("Sign-in succeeded but Firebase user profile is unavailable.")
                    )

                isGuestDemoMode = false
                val account = UserAccount(
                    id = user.uid,
                    fullName = user.displayName
                        ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                    email = user.email ?: cleanEmail,
                    isSignedIn = true,
                    isLocalPreviewMode = false
                )
                _userAccount.value = account

                // Ensure user document exists (handles recovery from any prior partial registration failure)
                ensureUserDocumentExists(user.uid, user.email ?: cleanEmail, account.fullName)

                // Load user data from Firestore
                loadBusinessProfile()
                loadPosts()
                loadMetadata()

                Result.success(account)
            } catch (e: Exception) {
                val message = mapAuthException(e)
                Log.e(TAG, "Sign-in failed for $cleanEmail: $message", e)
                Result.failure(Exception(message, e))
            }
        }

    override suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): Result<UserAccount> = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()

        if (cleanName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your name."))
        }
        if (cleanEmail.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }

        try {
            val authResult = Tasks.await(auth.createUserWithEmailAndPassword(cleanEmail, password))
            val user = authResult.user
                ?: return@withContext Result.failure(
                    IllegalStateException("Registration succeeded but Firebase user profile is unavailable.")
                )

            isGuestDemoMode = false

            // Update Firebase Auth display name
            try {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                Tasks.await(user.updateProfile(profileUpdates))
            } catch (e: Exception) {
                Log.w(TAG, "Non-critical: could not set Auth displayName: ${e.message}")
            }

            val account = UserAccount(
                id = user.uid,
                fullName = cleanName,
                email = user.email ?: cleanEmail,
                isSignedIn = true,
                isLocalPreviewMode = false
            )

            // Write user document to Firestore and CONFIRM before updating local state
            val userData = hashMapOf<String, Any>(
                "uid" to user.uid,
                "fullName" to cleanName,
                "email" to cleanEmail,
                "createdAt" to System.currentTimeMillis(),
                "updatedAt" to System.currentTimeMillis()
            )
            try {
                Tasks.await(
                    firestore.collection("users").document(user.uid).set(userData, SetOptions.merge())
                )
            } catch (firestoreEx: Exception) {
                Log.e(TAG, "Firestore user doc creation failed after Auth creation: ${firestoreEx.message}", firestoreEx)
                // Attempt atomic rollback by deleting the orphaned Auth account
                try {
                    Tasks.await(user.delete())
                    Log.i(TAG, "Successfully rolled back orphaned Auth account after Firestore initialization failure.")
                    val friendly = if (firestoreEx is FirebaseNetworkException) {
                        "Network error during account setup. Please check your internet connection and try registering again."
                    } else {
                        "Could not complete account setup. Please try registering again."
                    }
                    return@withContext Result.failure(Exception(friendly, firestoreEx))
                } catch (delEx: Exception) {
                    Log.w(TAG, "Could not delete orphaned Auth user: ${delEx.message}")
                    // Rollback delete wasn't possible; account exists in Auth. Inform user they can sign in to resume setup.
                    return@withContext Result.failure(
                        Exception(
                            "Account was created, but initial workspace setup encountered a network issue. Please sign in to resume setup.",
                            firestoreEx
                        )
                    )
                }
            }

            // Write confirmed: update local state for clean new account
            _userAccount.value = account
            _businessProfile.value = BusinessProfile(isOnboarded = false)
            _posts.value = emptyList()
            _acknowledgedRecommendations.value = emptySet()

            Result.success(account)
        } catch (e: Exception) {
            val message = mapAuthException(e)
            Log.e(TAG, "Registration failed for $cleanEmail: $message", e)
            Result.failure(Exception(message, e))
        }
    }

    override suspend fun signInLocal(email: String, displayName: String) {
        val user = auth.currentUser
        if (user != null) {
            isGuestDemoMode = false
            _userAccount.value = UserAccount(
                id = user.uid,
                fullName = displayName.ifBlank {
                    user.displayName ?: user.email?.substringBefore("@") ?: "Business Owner"
                },
                email = user.email ?: email,
                isSignedIn = true,
                isLocalPreviewMode = false
            )
            loadBusinessProfile()
            loadPosts()
            loadMetadata()
        } else {
            throw IllegalStateException("Cannot sign in locally without active Firebase credentials. Use signIn(email, password).")
        }
    }

    override suspend fun registerLocal(fullName: String, email: String) {
        val user = auth.currentUser
        if (user != null) {
            isGuestDemoMode = false
            _userAccount.value = UserAccount(
                id = user.uid,
                fullName = fullName,
                email = email,
                isSignedIn = true,
                isLocalPreviewMode = false
            )
            _businessProfile.value = BusinessProfile(isOnboarded = false)
            _posts.value = emptyList()
            _acknowledgedRecommendations.value = emptySet()
        } else {
            throw IllegalStateException("Cannot register locally without active Firebase credentials. Use register(fullName, email, password).")
        }
    }

    override suspend fun syncAuthenticatedSession(): BusinessProfile? = withContext(Dispatchers.IO) {
        val user = auth.currentUser ?: return@withContext null
        isGuestDemoMode = false
        _userAccount.value = UserAccount(
            id = user.uid,
            fullName = user.displayName
                ?: user.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                ?: "Business Owner",
            email = user.email ?: "",
            isSignedIn = true,
            isLocalPreviewMode = false
        )
        try {
            ensureUserDocumentExists(
                user.uid,
                user.email ?: "",
                _userAccount.value.fullName
            )
            val profile = loadBusinessProfile()
            loadPosts()
            loadMetadata()
            profile
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing authenticated session from Firestore: ${e.message}", e)
            _businessProfile.value
        }
    }

    override suspend fun continueAsPreviewGuest() {
        isGuestDemoMode = true
        _userAccount.value = UserAccount(
            id = "demo-owner",
            fullName = "Deccan Chai Owner",
            email = "owner@deccanchai.local",
            isSignedIn = true,
            isLocalPreviewMode = true
        )
        _businessProfile.value = LocalBazaarRepository.defaultSampleBusiness()
        _posts.value = LocalBazaarRepository.seedDemoPosts()
        _acknowledgedRecommendations.value = emptySet()
    }

    override suspend fun signOut() {
        if (!isGuestDemoMode) {
            try {
                auth.signOut()
            } catch (e: Exception) {
                Log.e(TAG, "Sign-out error from FirebaseAuth: ${e.message}", e)
                throw IllegalStateException("Failed to sign out from Firebase: ${e.localizedMessage ?: "Unknown error"}", e)
            }
        }
        // ONLY clear in-memory state after FirebaseAuth sign-out actually succeeded
        isGuestDemoMode = false
        _userAccount.value = UserAccount(isSignedIn = false)
        _businessProfile.value = BusinessProfile(isOnboarded = false)
        _posts.value = emptyList()
        _acknowledgedRecommendations.value = emptySet()
        _preferences.value = AppPreferences()
    }

    private suspend fun ensureUserDocumentExists(uid: String, email: String, name: String) {
        withContext(Dispatchers.IO) {
            try {
                val userRef = firestore.collection("users").document(uid)
                val snapshot = Tasks.await(userRef.get())
                if (!snapshot.exists()) {
                    val initialData = hashMapOf<String, Any>(
                        "uid" to uid,
                        "fullName" to name,
                        "email" to email,
                        "createdAt" to System.currentTimeMillis(),
                        "updatedAt" to System.currentTimeMillis()
                    )
                    Tasks.await(userRef.set(initialData, SetOptions.merge()))
                    Log.i(TAG, "Self-healed missing Firestore user document for uid: $uid")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Non-critical: could not verify/self-heal user document: ${e.message}")
            }
        }
    }

    override suspend fun saveBusinessProfile(profile: BusinessProfile) {
        val savedProfile = profile.copy(isOnboarded = true)

        if (isGuestDemoMode) {
            _businessProfile.value = savedProfile
            return
        }

        val uid = currentUserId()
        val user = auth.currentUser
            ?: throw IllegalStateException("No authenticated user found.")

        val profileData = hashMapOf(
            "businessName" to savedProfile.businessName,
            "category" to savedProfile.category.name,
            "neighborhoodCity" to savedProfile.neighborhoodCity,
            "description" to savedProfile.description,
            "targetAudience" to savedProfile.targetAudience,
            "websiteOrHandle" to savedProfile.websiteOrHandle,
            "operatingHours" to savedProfile.operatingHours,
            "contactPhone" to savedProfile.contactPhone,
            "isOnboarded" to savedProfile.isOnboarded,
            "updatedAt" to System.currentTimeMillis()
        )

        val userData = hashMapOf<String, Any>(
            "uid" to uid,
            "email" to (user.email ?: ""),
            "fullName" to (_userAccount.value.fullName.ifBlank { user.displayName ?: "" }),
            "businessProfile" to profileData,
            "updatedAt" to System.currentTimeMillis()
        )

        withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users")
                    .document(uid)
                    .set(userData, SetOptions.merge())
            )
        }

        // CONFIRMED: Update in-memory state after Firestore write completes
        _businessProfile.value = savedProfile
    }

    override suspend fun loadBusinessProfile(): BusinessProfile {
        if (isGuestDemoMode) {
            return _businessProfile.value
        }

        val uid = currentUserId()
        val document = withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users").document(uid).get()
            )
        }

        val data = document.get("businessProfile") as? Map<*, *>
        if (data == null) {
            val empty = BusinessProfile(isOnboarded = false)
            _businessProfile.value = empty
            return empty
        }

        val profile = BusinessProfile(
            businessName = data["businessName"] as? String ?: "",
            category = runCatching {
                BusinessCategory.valueOf(
                    data["category"] as? String ?: BusinessCategory.CAFE_BAKERY.name
                )
            }.getOrDefault(BusinessCategory.CAFE_BAKERY),
            neighborhoodCity = data["neighborhoodCity"] as? String ?: "",
            description = data["description"] as? String ?: "",
            targetAudience = data["targetAudience"] as? String ?: "",
            websiteOrHandle = data["websiteOrHandle"] as? String ?: "",
            operatingHours = data["operatingHours"] as? String ?: "",
            contactPhone = data["contactPhone"] as? String ?: "",
            isOnboarded = data["isOnboarded"] as? Boolean ?: false
        )

        _businessProfile.value = profile
        return profile
    }

    override suspend fun loadPosts(): List<MarketingPost> {
        if (isGuestDemoMode) {
            return _posts.value
        }

        val uid = currentUserId()
        val snapshot = withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users")
                    .document(uid)
                    .collection("posts")
                    .get()
            )
        }

        val loaded = snapshot.documents.mapNotNull { doc ->
            val title = doc.getString("title") ?: return@mapNotNull null
            val caption = doc.getString("caption") ?: ""
            val hashtags = doc.getString("hashtags") ?: ""
            val platformStr = doc.getString("platform") ?: SocialPlatform.INSTAGRAM.name
            val contentTypeStr = doc.getString("contentType") ?: ContentType.PROMOTIONAL_POST.name
            val statusStr = doc.getString("status") ?: PostStatus.DRAFT.name
            val isSaved = doc.getBoolean("isSaved") ?: true
            // Resolve device-local poster file (checked by postId, with safe legacy fallback if file exists locally)
            val localPosterFile = runCatching {
                val ctx = FirebaseApp.getInstance().applicationContext
                PosterRenderer.getPermanentPosterFile(ctx, doc.id)
            }.getOrNull() ?: doc.getString("posterLocalPath")?.let { File(it) }?.takeIf { it.exists() }
            val posterLocalPath = localPosterFile?.absolutePath
            val scheduledTime = doc.getString("scheduledTime") ?: "Unscheduled"

            val year = doc.getLong("scheduledYear")?.toInt()
            val month = doc.getLong("scheduledMonth")?.toInt()
            val day = doc.getLong("scheduledDay")?.toInt()
            val scheduledDate = if (year != null && month != null && day != null) {
                BazaarDate(year, month, day)
            } else null

            MarketingPost(
                id = doc.id,
                title = title,
                caption = caption,
                hashtags = hashtags,
                platform = runCatching { SocialPlatform.valueOf(platformStr) }
                    .getOrDefault(SocialPlatform.INSTAGRAM),
                contentType = runCatching { ContentType.valueOf(contentTypeStr) }
                    .getOrDefault(ContentType.PROMOTIONAL_POST),
                scheduledDate = scheduledDate,
                scheduledTime = scheduledTime,
                status = runCatching { PostStatus.valueOf(statusStr) }.getOrDefault(PostStatus.DRAFT),
                isSaved = isSaved,
                isDemonstrationItem = false,
                posterLocalPath = posterLocalPath
            )
        }

        _posts.value = loaded
        return loaded
    }

    override suspend fun addOrUpdatePost(post: MarketingPost) {
        if (isGuestDemoMode) {
            _posts.update { current ->
                val index = current.indexOfFirst { it.id == post.id }
                if (index >= 0) {
                    current.toMutableList().apply { set(index, post) }
                } else {
                    listOf(post) + current
                }
            }
            return
        }

        val uid = currentUserId()
        val postMap = hashMapOf<String, Any?>(
            "id" to post.id,
            "title" to post.title,
            "caption" to post.caption,
            "hashtags" to post.hashtags,
            "platform" to post.platform.name,
            "contentType" to post.contentType.name,
            "scheduledYear" to post.scheduledDate?.year,
            "scheduledMonth" to post.scheduledDate?.month,
            "scheduledDay" to post.scheduledDate?.dayOfMonth,
            "scheduledTime" to post.scheduledTime,
            "status" to post.status.name,
            "isSaved" to post.isSaved,
            // Note: posterLocalPath is deliberately excluded from Firestore writes to preserve device-local storage isolation
            "updatedAt" to System.currentTimeMillis()
        )

        withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users")
                    .document(uid)
                    .collection("posts")
                    .document(post.id)
                    .set(postMap, SetOptions.merge())
            )
        }

        // CONFIRMED: Update in-memory state after Firestore write completes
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
        if (isGuestDemoMode) {
            _posts.update { current -> current.filterNot { it.id == postId } }
            return
        }

        val uid = currentUserId()
        withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users")
                    .document(uid)
                    .collection("posts")
                    .document(postId)
                    .delete()
            )
        }

        // CONFIRMED: Update in-memory state after Firestore write completes
        _posts.update { current -> current.filterNot { it.id == postId } }
    }

    override suspend fun toggleRecommendationAcknowledged(recommendationId: String) {
        val nextSet = if (recommendationId in _acknowledgedRecommendations.value) {
            _acknowledgedRecommendations.value - recommendationId
        } else {
            _acknowledgedRecommendations.value + recommendationId
        }

        if (isGuestDemoMode) {
            _acknowledgedRecommendations.value = nextSet
            return
        }

        val uid = currentUserId()
        withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users")
                    .document(uid)
                    .collection("metadata")
                    .document("recommendations")
                    .set(
                        mapOf("acknowledgedIds" to nextSet.toList()),
                        SetOptions.merge()
                    )
            )
        }

        // CONFIRMED: Update in-memory state after Firestore write completes
        _acknowledgedRecommendations.value = nextSet
    }

    override suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_preferences.value)

        if (isGuestDemoMode) {
            _preferences.value = next
            return
        }

        val uid = currentUserId()
        withContext(Dispatchers.IO) {
            Tasks.await(
                firestore.collection("users")
                    .document(uid)
                    .collection("metadata")
                    .document("preferences")
                    .set(
                        mapOf(
                            "weeklyPlannerReminders" to next.weeklyPlannerReminders,
                            "scoreCheckInAlerts" to next.scoreCheckInAlerts,
                            "useDarkTheme" to next.useDarkTheme,
                            "autoHashtagsInStudio" to next.autoHashtagsInStudio
                        ),
                        SetOptions.merge()
                    )
            )
        }

        // CONFIRMED: Update in-memory state after Firestore write completes
        _preferences.value = next
    }

    override suspend fun resetDemoWorkspace() {
        if (isGuestDemoMode) {
            _businessProfile.value = LocalBazaarRepository.defaultSampleBusiness()
            _posts.value = LocalBazaarRepository.seedDemoPosts()
            _acknowledgedRecommendations.value = emptySet()
        }
        // Gated: Authenticated accounts are NEVER reset by demo reset
    }

    private suspend fun loadMetadata() {
        if (isGuestDemoMode) return
        val uid = currentUserId()
        withContext(Dispatchers.IO) {
            try {
                val recDoc = Tasks.await(
                    firestore.collection("users")
                        .document(uid)
                        .collection("metadata")
                        .document("recommendations")
                        .get()
                )
                @Suppress("UNCHECKED_CAST")
                val ids = recDoc.get("acknowledgedIds") as? List<String>
                if (ids != null) {
                    _acknowledgedRecommendations.value = ids.toSet()
                }

                val prefDoc = Tasks.await(
                    firestore.collection("users")
                        .document(uid)
                        .collection("metadata")
                        .document("preferences")
                        .get()
                )
                if (prefDoc.exists()) {
                    _preferences.value = AppPreferences(
                        weeklyPlannerReminders = prefDoc.getBoolean("weeklyPlannerReminders") ?: true,
                        scoreCheckInAlerts = prefDoc.getBoolean("scoreCheckInAlerts") ?: true,
                        useDarkTheme = prefDoc.getBoolean("useDarkTheme") ?: false,
                        autoHashtagsInStudio = prefDoc.getBoolean("autoHashtagsInStudio") ?: true
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Non-critical: could not load user metadata: ${e.message}")
            }
        }
    }

    override fun getPhaseTwoIntegrationChecklist(): List<IntegrationStatusItem> {
        val user = auth.currentUser
        val authStatus = if (user != null) {
            "Connected • ${user.email}"
        } else if (isGuestDemoMode) {
            "Demo Mode • Guest Session"
        } else {
            "Ready • Firebase Auth Active"
        }

        return listOf(
            IntegrationStatusItem(
                serviceName = "Firebase Authentication",
                purpose = "Email/password & session restoration",
                statusLabel = authStatus
            ),
            IntegrationStatusItem(
                serviceName = "Cloud Firestore",
                purpose = "User profiles (users/{uid}) & posts persistence",
                statusLabel = if (user != null) "Connected • Live Sync" else "Ready • Isolated"
            ),
            IntegrationStatusItem(
                serviceName = "Gemini via Firebase AI Logic",
                purpose = "Multilingual post & campaign creation",
                statusLabel = "Connected • Gemini 3.8 / 3.5 Flash"
            ),
            IntegrationStatusItem(
                serviceName = "Poster Studio Engine",
                purpose = "Native Canvas rendering & PNG export",
                statusLabel = "Active • Multi-Format"
            )
        )
    }

    private fun mapAuthException(e: Exception): String {
        return when (e) {
            is FirebaseAuthInvalidUserException ->
                "No account found with this email address. Please register."
            is FirebaseAuthInvalidCredentialsException ->
                "Invalid credentials. Please verify your email and password."
            is FirebaseAuthUserCollisionException ->
                "An account already exists with this email address. Please sign in instead."
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Please use at least 6 characters."
            is FirebaseNetworkException ->
                "Network error. Please check your internet connection."
            else -> e.localizedMessage ?: "Authentication failed. Please try again."
        }
    }

    companion object {
        private const val TAG = "FirebaseBazaarRepo"
    }
}
