package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.GeneratedContentDraft
import com.example.model.RecommendationTarget
import com.example.ui.components.BazaarBottomNavBar
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BusinessOnboardingScreen
import com.example.ui.screens.ContentPlannerScreen
import com.example.ui.screens.ContentStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PresenceScoreScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SavedPostsScreen
import com.example.ui.screens.PosterStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BazaarBuzzTheme
import com.example.ui.theme.BazaarCreamSurface
import com.example.ui.theme.BazaarOlive
import com.example.ui.theme.BazaarOliveMuted
import com.example.ui.theme.BazaarYellow
import com.example.ui.viewmodel.BazaarBuzzViewModel

@Composable
fun BazaarBuzzApp(
    viewModel: BazaarBuzzViewModel = viewModel(factory = BazaarBuzzViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    BazaarBuzzTheme(darkTheme = uiState.preferences.useDarkTheme) {
        val isBottomTabRoute = currentRoute in BazaarRoutes.bottomNavRoutes

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 720.dp && isBottomTabRoute

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        BottomNavTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToBottomTab(navController, tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    contentWindowInsets = if (isBottomTabRoute) {
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Top
                        )
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    bottomBar = {
                        if (isBottomTabRoute && !useNavigationRail) {
                            BazaarBottomNavBar(
                                currentRoute = currentRoute,
                                onNavigateTab = { tab ->
                                    navigateToBottomTab(navController, tab.route)
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = BazaarRoutes.SPLASH,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // 1. Splash
                        composable(BazaarRoutes.SPLASH) {
                            SplashScreen(
                                onFinished = {
                                    viewModel.restoreSession { isLoggedIn, isOnboarded ->
                                        val nextRoute = when {
                                            !isLoggedIn -> BazaarRoutes.LOGIN
                                            isOnboarded -> BazaarRoutes.DASHBOARD
                                            else -> BazaarRoutes.ONBOARDING
                                        }
                                        navController.navigate(nextRoute) {
                                            popUpTo(BazaarRoutes.SPLASH) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }

                        // 2. Login
                        composable(BazaarRoutes.LOGIN) {
                            LoginScreen(
                                onSignIn = { email, password ->
                                    viewModel.signInLocal(email, password) { isOnboarded ->
                                        val nextRoute = if (isOnboarded) {
                                            BazaarRoutes.DASHBOARD
                                        } else {
                                            BazaarRoutes.ONBOARDING
                                        }
                                        navController.navigate(nextRoute) {
                                            popUpTo(BazaarRoutes.LOGIN) { inclusive = true }
                                        }
                                    }
                                },
                                onContinuePreviewDemo = {
                                    viewModel.continueDemoSession {
                                        navController.navigate(BazaarRoutes.DASHBOARD) {
                                            popUpTo(BazaarRoutes.LOGIN) { inclusive = true }
                                        }
                                    }
                                },
                                onNavigateToRegister = {
                                    navController.navigate(BazaarRoutes.REGISTER)
                                }
                            )
                        }

                        // 3. Registration
                        composable(BazaarRoutes.REGISTER) {
                            RegisterScreen(
                                onRegister = { fullName, email, password ->
                                    viewModel.registerLocal(fullName, email, password) {
                                        navController.navigate(BazaarRoutes.ONBOARDING) {
                                            popUpTo(BazaarRoutes.LOGIN) { inclusive = true }
                                        }
                                    }
                                },
                                onNavigateToLogin = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        // 4. Business Onboarding
                        composable(BazaarRoutes.ONBOARDING) {
                            val canPopBack = navController.previousBackStackEntry != null
                            BusinessOnboardingScreen(
                                currentProfile = uiState.businessProfile,
                                isEditingExisting = uiState.businessProfile.isOnboarded && canPopBack,
                                onSaveProfile = { updatedProfile ->
                                    viewModel.saveBusinessProfile(updatedProfile) {
                                        if (canPopBack) {
                                            navController.popBackStack()
                                        } else {
                                            navController.navigate(BazaarRoutes.DASHBOARD) {
                                                popUpTo(BazaarRoutes.ONBOARDING) { inclusive = true }
                                            }
                                        }
                                    }
                                },
                                onNavigateBack = if (canPopBack) {
                                    { navController.popBackStack() }
                                } else null
                            )
                        }

                        // 5. Dashboard (Home Tab)
                        composable(BazaarRoutes.DASHBOARD) {
                            DashboardScreen(
                                state = uiState,
                                onOpenPresenceScore = {
                                    navController.navigate(BazaarRoutes.PRESENCE_SCORE)
                                },
                                onOpenContentStudio = {
                                    navigateToBottomTab(navController, BazaarRoutes.CONTENT_STUDIO)
                                },
                                onOpenPosterStudio = {
                                    navController.navigate(BazaarRoutes.POSTER_STUDIO)
                                },
                                onOpenPlanner = {
                                    navigateToBottomTab(navController, BazaarRoutes.PLANNER)
                                },
                                onOpenSavedPosts = {
                                    navController.navigate(BazaarRoutes.SAVED_POSTS)
                                },
                                onOpenAnalytics = {
                                    navController.navigate(BazaarRoutes.ANALYTICS)
                                },
                                onOpenBusinessProfile = {
                                    navController.navigate(BazaarRoutes.ONBOARDING)
                                }
                            )
                        }

                        // 6. Online Presence Score
                        composable(BazaarRoutes.PRESENCE_SCORE) {
                            PresenceScoreScreen(
                                businessName = uiState.businessProfile.businessName,
                                report = uiState.presenceScore,
                                onNavigateBack = { navController.popBackStack() },
                                onNavigateTarget = { target ->
                                    when (target) {
                                        RecommendationTarget.ONBOARDING ->
                                            navController.navigate(BazaarRoutes.ONBOARDING)
                                        RecommendationTarget.CONTENT_STUDIO ->
                                            navigateToBottomTab(navController, BazaarRoutes.CONTENT_STUDIO)
                                        RecommendationTarget.PLANNER ->
                                            navigateToBottomTab(navController, BazaarRoutes.PLANNER)
                                        RecommendationTarget.SAVED_POSTS ->
                                            navController.navigate(BazaarRoutes.SAVED_POSTS)
                                    }
                                },
                                onToggleRecommendationAck = { recId ->
                                    viewModel.toggleRecommendationAck(recId)
                                }
                            )
                        }

                        // 7. AI Content Studio (Create Tab)
                        composable(BazaarRoutes.CONTENT_STUDIO) {
                            ContentStudioScreen(
                                state = uiState,
                                onSelectPlatform = viewModel::updateStudioPlatform,
                                onSelectContentType = viewModel::updateStudioContentType,
                                onUpdateDescription = viewModel::updateStudioProductDescription,
                                onUpdatePromoOffer = viewModel::updateStudioPromoOffer,
                                onSelectObjective = viewModel::updateStudioObjective,
                                onSelectTone = viewModel::updateStudioTone,
                                onSelectLanguage = viewModel::updateStudioLanguage,
                                onSelectScheduleDate = viewModel::updateCreateScheduleDate,
                                onSelectScheduleTime = viewModel::updateCreateScheduleTime,
                                onGenerate = viewModel::generateContent,
                                onOpenPosterStudio = { draft ->
                                    viewModel.preparePosterFromDraft(draft)
                                    navController.navigate(BazaarRoutes.POSTER_STUDIO)
                                },
                                onUpdateGeneratedDraft = viewModel::updateGeneratedDraftContent,
                                onSaveDraft = viewModel::saveGeneratedDraft,
                                onCopiedMessage = viewModel::showMessage
                            )
                        }

                        // Poster Studio (Dedicated Mandatory Screen)
                        composable(BazaarRoutes.POSTER_STUDIO) {
                            PosterStudioScreen(
                                profile = uiState.businessProfile,
                                state = uiState.posterStudioState,
                                initialTopic = uiState.studioInput.productDescription,
                                onTopicChange = viewModel::updatePosterTopic,
                                onHeadlineChange = viewModel::updatePosterHeadline,
                                onSupportingTextChange = viewModel::updatePosterSupportingText,
                                onCallToActionChange = viewModel::updatePosterCallToAction,
                                onOfferBadgeChange = viewModel::updatePosterOfferBadge,
                                onFormatSelect = viewModel::updatePosterFormat,
                                onTemplateSelect = viewModel::updatePosterTemplate,
                                onLayoutEngineSelect = viewModel::updatePosterLayoutEngine,
                                onPaletteSelect = viewModel::updatePosterPalette,
                                onGenerateConcept = viewModel::generatePosterConcept,
                                onApplySuggestedConcept = viewModel::applySuggestedPosterConcept,
                                onDismissSuggestedConcept = viewModel::dismissSuggestedPosterConcept,
                                onRerender = viewModel::renderPoster,
                                onInitDefaults = { context ->
                                    viewModel.initPosterStudioDefaults(
                                        profile = uiState.businessProfile,
                                        initialTopic = uiState.studioInput.productDescription,
                                        context = context
                                    )
                                },
                                onNavigateBack = { navController.popBackStack() },
                                onSavePosterToLibrary = { postId, posterPath, title, caption ->
                                    viewModel.savePosterPost(postId, posterPath, title, caption)
                                    navController.navigate(BazaarRoutes.SAVED_POSTS) {
                                        popUpTo(BazaarRoutes.POSTER_STUDIO) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 8. Content Planner (Planner Tab)
                        composable(BazaarRoutes.PLANNER) {
                            ContentPlannerScreen(
                                state = uiState,
                                onSelectDate = viewModel::selectPlannerDate,
                                onShiftMonth = viewModel::shiftPlannerMonth,
                                onSavePost = viewModel::saveOrUpdatePost,
                                onCyclePostStatus = viewModel::cyclePostStatus,
                                onDeletePost = viewModel::deletePost,
                                onScheduleSavedPost = { post ->
                                    viewModel.scheduleSavedPostToSelectedDate(post)
                                },
                                onOpenSavedPosts = {
                                    navController.navigate(BazaarRoutes.SAVED_POSTS)
                                }
                            )
                        }

                        // 9. Saved Posts
                        composable(BazaarRoutes.SAVED_POSTS) {
                            SavedPostsScreen(
                                savedPosts = uiState.savedPosts,
                                selectedPlannerDate = uiState.selectedPlannerDate,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenStudio = {
                                    navigateToBottomTab(navController, BazaarRoutes.CONTENT_STUDIO)
                                },
                                onUpdatePost = viewModel::saveOrUpdatePost,
                                onScheduleToPlanner = { post ->
                                    viewModel.scheduleSavedPostToSelectedDate(post)
                                    navigateToBottomTab(navController, BazaarRoutes.PLANNER)
                                },
                                onDeletePost = viewModel::deletePost,
                                onCopiedMessage = viewModel::showMessage
                            )
                        }

                        // 10. Analytics
                        composable(BazaarRoutes.ANALYTICS) {
                            AnalyticsScreen(
                                businessName = uiState.businessProfile.businessName,
                                analytics = uiState.analytics,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        // 11. Settings (Profile Tab)
                        composable(BazaarRoutes.SETTINGS) {
                            SettingsScreen(
                                state = uiState,
                                onEditBusinessProfile = {
                                    navController.navigate(BazaarRoutes.ONBOARDING)
                                },
                                onOpenPresenceScore = {
                                    navController.navigate(BazaarRoutes.PRESENCE_SCORE)
                                },
                                onOpenSavedPosts = {
                                    navController.navigate(BazaarRoutes.SAVED_POSTS)
                                },
                                onOpenAnalytics = {
                                    navController.navigate(BazaarRoutes.ANALYTICS)
                                },
                                onOpenPosterStudio = {
                                    navController.navigate(BazaarRoutes.POSTER_STUDIO)
                                },
                                onUpdatePreferences = viewModel::updatePreferences,
                                onResetDemoWorkspace = viewModel::resetDemoWorkspace,
                                onSignOut = {
                                    viewModel.signOut {
                                        navController.navigate(BazaarRoutes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun navigateToBottomTab(
    navController: NavHostController,
    route: String
) {
    navController.navigate(route) {
        popUpTo(BazaarRoutes.DASHBOARD) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
