package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BazaarRepository
import com.example.data.FirebaseBazaarRepository
import com.example.data.LocalBazaarRepository
import com.example.domain.ContentTemplateComposer
import com.example.domain.PresenceScoringEngine
import com.example.model.AnalyticsSnapshot
import com.example.model.AppPreferences
import com.example.model.BazaarDate
import com.example.model.BusinessProfile
import com.example.model.CampaignObjective
import com.example.model.ContentLanguage
import com.example.model.ContentStudioInput
import com.example.model.ContentTone
import com.example.model.ContentType
import com.example.model.DemoChannelBreakdown
import com.example.model.DemoWeeklyReachPoint
import com.example.model.GeneratedContentDraft
import com.example.model.IntegrationStatusItem
import com.example.model.MarketingPost
import com.example.model.PostStatus
import com.example.model.PresenceScoreReport
import com.example.model.SocialPlatform
import com.example.model.UserAccount
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import com.example.domain.GeminiContentService
import com.example.domain.GeminiHealthStatus

sealed interface StudioGenerationStatus {
    data object Idle : StudioGenerationStatus
    data object Generating : StudioGenerationStatus
    data class Ready(val draft: GeneratedContentDraft) : StudioGenerationStatus
    data class Error(val message: String) : StudioGenerationStatus
}

data class BazaarUiState(
    val userAccount: UserAccount = UserAccount(),
    val businessProfile: BusinessProfile = BusinessProfile(),
    val posts: List<MarketingPost> = emptyList(),
    val presenceScore: PresenceScoreReport = PresenceScoringEngine.evaluate(BusinessProfile(), emptyList()),
    val studioInput: ContentStudioInput = ContentStudioInput(),
    val studioStatus: StudioGenerationStatus = StudioGenerationStatus.Idle,
    val selectedPlannerDate: BazaarDate = BazaarDate.today(),
    val createScheduleDate: BazaarDate = BazaarDate.today(),
    val createScheduleTime: String = "10:00 AM",
    val plannerMonthYear: Pair<Int, Int> = BazaarDate.today().month to BazaarDate.today().year,
    val analytics: AnalyticsSnapshot = AnalyticsSnapshot(
        liveSavedPostsCount = 0,
        liveScheduledPostsCount = 0,
        liveProfileCompletion = 0,
        livePresenceScore = 0,
        demoEstimatedWeeklyReach = "1.4K – 2.1K",
        demoEngagementRate = "4.8%",
        demoLocalSearchViews = "620",
        demoWeeklyTrend = emptyList(),
        demoChannelMix = emptyList()
    ),
    val preferences: AppPreferences = AppPreferences(),
    val integrationChecklist: List<IntegrationStatusItem> = emptyList(),
    val snackbarMessage: String? = null
) {
    val savedPosts: List<MarketingPost> get() = posts.filter { it.isSaved }
    val upcomingPlannedPosts: List<MarketingPost>
        get() = posts.filter { it.scheduledDate != null }
            .sortedWith(compareBy<MarketingPost> { it.scheduledDate }.thenBy { it.scheduledTime })
}

class BazaarBuzzViewModel(
    private val repository: BazaarRepository = FirebaseBazaarRepository(),
    private val geminiService: GeminiContentService = GeminiContentService()
) : ViewModel() {

    private val studioInputFlow = MutableStateFlow(ContentStudioInput())
    private val studioStatusFlow = MutableStateFlow<StudioGenerationStatus>(StudioGenerationStatus.Idle)
    private val selectedPlannerDateFlow = MutableStateFlow(BazaarDate.today())
    private val createScheduleDateFlow = MutableStateFlow(BazaarDate.today())
    private val createScheduleTimeFlow = MutableStateFlow("10:00 AM")
    private val plannerMonthYearFlow = MutableStateFlow(
        BazaarDate.today().month to BazaarDate.today().year
    )
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private var variationCounter = 0

    private data class CoreRepoState(
        val account: UserAccount,
        val profile: BusinessProfile,
        val posts: List<MarketingPost>,
        val acknowledgedIds: Set<String>,
        val preferences: AppPreferences
    )

    private val coreRepoFlow = combine(
        repository.userAccount,
        repository.businessProfile,
        repository.posts,
        repository.acknowledgedRecommendations,
        repository.preferences
    ) { account, profile, posts, ackIds, prefs ->
        CoreRepoState(account, profile, posts, ackIds, prefs)
    }

    val uiState: StateFlow<BazaarUiState> = combine(
        coreRepoFlow,
        studioInputFlow,
        studioStatusFlow,
        selectedPlannerDateFlow,
        createScheduleDateFlow,
        createScheduleTimeFlow,
        plannerMonthYearFlow,
        snackbarFlow
    ) { values ->
        val core = values[0] as CoreRepoState
        val studioInput = values[1] as ContentStudioInput
        val studioStatus = values[2] as StudioGenerationStatus
        val selectedDate = values[3] as BazaarDate
        val createDate = values[4] as BazaarDate
        val createTime = values[5] as String
        val monthYear = values[6] as Pair<Int, Int>
        val snackbar = values[7] as String?

        val scoreReport = PresenceScoringEngine.evaluate(
            profile = core.profile,
            posts = core.posts,
            acknowledgedRecommendationIds = core.acknowledgedIds
        )

        val savedCount = core.posts.count { it.isSaved }
        val scheduledCount = core.posts.count { it.scheduledDate != null }
        val posterCount = core.posts.count { it.posterLocalPath != null }
        val platformCounts = core.posts.groupBy { it.platform }.mapValues { it.value.size }
        val contentTypeCounts = core.posts.groupBy { it.contentType }.mapValues { it.value.size }
        val readyCount = core.posts.count { it.status == PostStatus.READY }
        val publishedCount = core.posts.count { it.status == PostStatus.PUBLISHED_LOCAL }

        val analytics = AnalyticsSnapshot(
            liveSavedPostsCount = savedCount,
            liveScheduledPostsCount = scheduledCount,
            liveProfileCompletion = core.profile.completionPercentage,
            livePresenceScore = scoreReport.overallScore,
            livePosterCount = posterCount,
            livePlatformCounts = platformCounts,
            liveContentTypeCounts = contentTypeCounts,
            liveReadyToPostCount = readyCount,
            livePublishedCount = publishedCount,
            demoEstimatedWeeklyReach = "1,840",
            demoEngagementRate = "4.8%",
            demoLocalSearchViews = "620",
            demoWeeklyTrend = listOf(
                DemoWeeklyReachPoint("Mon", 0.42f),
                DemoWeeklyReachPoint("Tue", 0.58f),
                DemoWeeklyReachPoint("Wed", 0.51f),
                DemoWeeklyReachPoint("Thu", 0.76f),
                DemoWeeklyReachPoint("Fri", 0.88f),
                DemoWeeklyReachPoint("Sat", 0.96f),
                DemoWeeklyReachPoint("Sun", 0.71f)
            ),
            demoChannelMix = listOf(
                DemoChannelBreakdown(SocialPlatform.INSTAGRAM, 44, "5.2%"),
                DemoChannelBreakdown(SocialPlatform.GOOGLE_BUSINESS, 28, "6.1%"),
                DemoChannelBreakdown(SocialPlatform.FACEBOOK, 18, "3.4%"),
                DemoChannelBreakdown(SocialPlatform.WHATSAPP, 10, "7.0%")
            )
        )

        BazaarUiState(
            userAccount = core.account,
            businessProfile = core.profile,
            posts = core.posts,
            presenceScore = scoreReport,
            studioInput = studioInput,
            studioStatus = studioStatus,
            selectedPlannerDate = selectedDate,
            createScheduleDate = createDate,
            createScheduleTime = createTime,
            plannerMonthYear = monthYear,
            analytics = analytics,
            preferences = core.preferences,
            integrationChecklist = repository.getPhaseTwoIntegrationChecklist(),
            snackbarMessage = snackbar
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BazaarUiState(
            integrationChecklist = repository.getPhaseTwoIntegrationChecklist()
        )
    )

    // --- Authentication (Repository-owned Firebase Auth) ---
    fun signInLocal(email: String, password: String, onSuccess: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.signIn(email, password)
            result.fold(
                onSuccess = { user ->
                    showMessage("Welcome back, ${user.fullName}!")
                    val isOnboarded = uiState.value.businessProfile.isOnboarded
                    onSuccess(isOnboarded)
                },
                onFailure = { error ->
                    showMessage(error.message ?: "Sign-in failed. Please check your credentials.")
                }
            )
        }
    }

    fun registerLocal(
        fullName: String,
        email: String,
        password: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.register(fullName, email, password)
            result.fold(
                onSuccess = {
                    showMessage("Account created successfully!")
                    onSuccess()
                },
                onFailure = { error ->
                    showMessage(error.message ?: "Registration failed. Please try again.")
                }
            )
        }
    }

    fun restoreSession(onResult: (isLoggedIn: Boolean, isOnboarded: Boolean) -> Unit) {
        viewModelScope.launch {
            val profile = repository.syncAuthenticatedSession()
            if (profile != null) {
                onResult(true, profile.isOnboarded)
            } else {
                onResult(false, false)
            }
        }
    }

    fun continueDemoSession(onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.continueAsPreviewGuest()
            onSuccess()
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.signOut()
                studioStatusFlow.value = StudioGenerationStatus.Idle
                onSignedOut()
            } catch (e: Exception) {
                showMessage("Sign-out failed: ${e.localizedMessage ?: "Please try again."}")
            }
        }
    }

    // --- Business Onboarding ---
    fun saveBusinessProfile(profile: BusinessProfile, onSaved: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.saveBusinessProfile(profile)
                showMessage("Business profile saved successfully!")
                onSaved()
            } catch (e: Exception) {
                showMessage("Could not save profile: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    // --- AI Content Studio ---
    fun updateStudioPlatform(platform: SocialPlatform) {
        studioInputFlow.update { it.copy(platform = platform) }
    }

    fun updateStudioContentType(type: ContentType) {
        studioInputFlow.update { it.copy(contentType = type) }
    }

    fun updateStudioProductDescription(text: String) {
        studioInputFlow.update { it.copy(productDescription = text) }
    }

    fun updateStudioPromoOffer(text: String) {
        studioInputFlow.update { it.copy(promotionalOffer = text) }
    }

    fun updateStudioObjective(objective: CampaignObjective) {
        studioInputFlow.update { it.copy(objective = objective) }
    }

    fun updateStudioTone(tone: ContentTone) {
        studioInputFlow.update { it.copy(tone = tone) }
    }

    fun updateStudioLanguage(language: ContentLanguage) {
        studioInputFlow.update { it.copy(language = language) }
    }

    fun generateContent(isRegenerate: Boolean = false) {
        val currentInput = studioInputFlow.value
        if (currentInput.productDescription.trim().length < 4) {
            studioStatusFlow.value = StudioGenerationStatus.Error(
                "Describe your product, service, or announcement (at least 4 characters) to compose a draft."
            )
            return
        }

        viewModelScope.launch {
            studioStatusFlow.value = StudioGenerationStatus.Generating
            if (isRegenerate) variationCounter++ else variationCounter = 0

            try {
                val profile = uiState.value.businessProfile
                val draft = geminiService.generateContent(
                    input = currentInput,
                    profile = profile,
                    variationIndex = variationCounter
                )
                val finalDraft = if (uiState.value.preferences.autoHashtagsInStudio) {
                    draft
                } else {
                    draft.copy(hashtags = "")
                }
                if (finalDraft.isPreviewTemplate) {
                    showMessage("Gemini unavailable — template draft shown.")
                }
                studioStatusFlow.value = StudioGenerationStatus.Ready(finalDraft)
            } catch (_: Exception) {
                val fallbackDraft = ContentTemplateComposer.composePreview(
                    input = currentInput,
                    profile = uiState.value.businessProfile,
                    variationIndex = variationCounter
                )
                val finalDraft = if (uiState.value.preferences.autoHashtagsInStudio) {
                    fallbackDraft
                } else {
                    fallbackDraft.copy(hashtags = "")
                }
                showMessage("Gemini unavailable — template draft shown.")
                studioStatusFlow.value = StudioGenerationStatus.Ready(finalDraft)
            }
        }
    }

    fun generatePreviewContent(isRegenerate: Boolean = false) = generateContent(isRegenerate)

    fun updateGeneratedDraftContent(
        title: String? = null,
        caption: String? = null,
        hashtags: String? = null,
        visualPrompt: String? = null
    ) {
        val current = studioStatusFlow.value
        if (current is StudioGenerationStatus.Ready) {
            studioStatusFlow.value = StudioGenerationStatus.Ready(
                current.draft.copy(
                    title = title ?: current.draft.title,
                    caption = caption ?: current.draft.caption,
                    hashtags = hashtags ?: current.draft.hashtags,
                    visualPrompt = visualPrompt ?: current.draft.visualPrompt
                )
            )
        }
    }

    fun savePosterPost(
        postId: String = UUID.randomUUID().toString(),
        posterPath: String,
        title: String,
        caption: String
    ) {
        val bizName = uiState.value.businessProfile.businessName.ifBlank { "Local Business" }
        val post = MarketingPost(
            id = postId,
            title = title.ifBlank { "Promotional Poster" },
            caption = caption,
            hashtags = "#${bizName.replace(" ", "")} #Promotion #BazaarBuzz",
            platform = SocialPlatform.INSTAGRAM,
            contentType = ContentType.PROMOTIONAL_POST,
            scheduledDate = null,
            scheduledTime = "Unscheduled",
            status = PostStatus.READY,
            isSaved = true,
            isDemonstrationItem = false,
            posterLocalPath = posterPath
        )
        viewModelScope.launch {
            repository.addOrUpdatePost(post)
            showMessage("Poster saved to your Saved Posts library!")
        }
    }

    suspend fun checkGeminiHealth(forceRefresh: Boolean = false): GeminiHealthStatus {
        return geminiService.checkGeminiHealth(forceRefresh)
    }

    fun saveGeneratedDraft(scheduleImmediately: Boolean = false) {
        val current = studioStatusFlow.value as? StudioGenerationStatus.Ready ?: return
        val draft = current.draft

        if (scheduleImmediately) {
            val parsedTime = runCatching {
                SimpleDateFormat("h:mm a", Locale.US)
                    .parse(createScheduleTimeFlow.value)
            }.getOrNull()

            if (parsedTime == null) {
                showMessage("Please choose a valid publication time")
                return
            }

            val timeCalendar = Calendar.getInstance().apply {
                time = parsedTime
            }

            val scheduledCalendar = Calendar.getInstance().apply {
                set(
                    createScheduleDateFlow.value.year,
                    createScheduleDateFlow.value.month - 1,
                    createScheduleDateFlow.value.dayOfMonth,
                    timeCalendar.get(Calendar.HOUR_OF_DAY),
                    timeCalendar.get(Calendar.MINUTE),
                    0
                )
                set(Calendar.MILLISECOND, 0)
            }

            if (scheduledCalendar.timeInMillis <= System.currentTimeMillis()) {
                showMessage("Please choose a future publication date and time")
                return
            }
        }

        val targetDate = if (scheduleImmediately) createScheduleDateFlow.value else null
        val post = MarketingPost(
            //id = UUID.randomUUID().toString(),
            id = draft.id,
            title = draft.title.ifBlank { "Untitled ${draft.platform.displayName} Post" },
            caption = draft.caption,
            hashtags = draft.hashtags,
            platform = draft.platform,
            contentType = draft.contentType,
            scheduledDate = targetDate,
            //scheduledTime = if (scheduleImmediately) "10:00 AM" else "Unscheduled",
            scheduledTime = if (scheduleImmediately) createScheduleTimeFlow.value else "Unscheduled",
            status = if (scheduleImmediately) PostStatus.SCHEDULED else PostStatus.DRAFT,
            isSaved = true,
            isDemonstrationItem = false
        )
        viewModelScope.launch {
            repository.addOrUpdatePost(post)
            showMessage(
                if (scheduleImmediately) {
                    "Saved & scheduled for ${targetDate?.shortLabel()}"
                } else {
                    "Saved to your Saved Posts library"
                }
            )
        }
    }

    // --- Planner & Saved Posts ---
    fun selectPlannerDate(date: BazaarDate) {
        selectedPlannerDateFlow.value = date
        plannerMonthYearFlow.value = date.month to date.year
    }
    fun updateCreateScheduleDate(date: BazaarDate) {
        createScheduleDateFlow.value = date
    }

    fun updateCreateScheduleTime(time: String) {
        createScheduleTimeFlow.value = time
    }

    fun shiftPlannerMonth(deltaMonths: Int) {
        val (curMonth, curYear) = plannerMonthYearFlow.value
        val zeroBased = (curYear * 12 + (curMonth - 1)) + deltaMonths
        val newYear = zeroBased / 12
        val newMonth = (zeroBased % 12) + 1
        plannerMonthYearFlow.value = newMonth to newYear
    }

    fun saveOrUpdatePost(post: MarketingPost) {
        viewModelScope.launch {
            repository.addOrUpdatePost(post)
            showMessage("Post updated")
        }
    }

    fun scheduleSavedPostToSelectedDate(post: MarketingPost, timeLabel: String = "11:00 AM") {
        val targetDate = selectedPlannerDateFlow.value
        viewModelScope.launch {
            repository.addOrUpdatePost(
                post.copy(
                    scheduledDate = targetDate,
                    scheduledTime = timeLabel,
                    status = PostStatus.SCHEDULED
                )
            )
            showMessage("Scheduled \"${post.title}\" for ${targetDate.shortLabel()}")
        }
    }

    fun cyclePostStatus(post: MarketingPost) {
        val nextStatus = when (post.status) {
            PostStatus.DRAFT -> PostStatus.SCHEDULED
            PostStatus.SCHEDULED -> PostStatus.READY
            PostStatus.READY -> PostStatus.PUBLISHED_LOCAL
            PostStatus.PUBLISHED_LOCAL -> PostStatus.DRAFT
        }
        viewModelScope.launch {
            repository.addOrUpdatePost(post.copy(status = nextStatus))
            showMessage("Status updated to ${nextStatus.displayName}")
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
            showMessage("Post removed")
        }
    }

    // --- Presence Score & Settings ---
    fun toggleRecommendationAck(recommendationId: String) {
        viewModelScope.launch {
            repository.toggleRecommendationAcknowledged(recommendationId)
        }
    }

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        viewModelScope.launch {
            repository.updatePreferences(transform)
        }
    }

    fun resetDemoWorkspace() {
        viewModelScope.launch {
            repository.resetDemoWorkspace()
            studioStatusFlow.value = StudioGenerationStatus.Idle
            showMessage("Sample workspace restored")
        }
    }

    fun showMessage(message: String) {
        snackbarFlow.value = message
    }

    fun clearMessage() {
        snackbarFlow.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BazaarBuzzViewModel(FirebaseBazaarRepository(), GeminiContentService()) as T
            }
        }
    }
}
