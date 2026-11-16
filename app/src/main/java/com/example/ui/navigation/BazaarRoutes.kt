package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector

object BazaarRoutes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val PRESENCE_SCORE = "presence_score"
    const val CONTENT_STUDIO = "content_studio"
    const val POSTER_STUDIO = "poster_studio"
    const val PLANNER = "planner"
    const val SAVED_POSTS = "saved_posts"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"

    val bottomNavRoutes = setOf(DASHBOARD, CONTENT_STUDIO, PLANNER, SETTINGS)
}

enum class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        route = BazaarRoutes.DASHBOARD,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home_tab"
    ),
    CREATE(
        route = BazaarRoutes.CONTENT_STUDIO,
        label = "Create",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_create_tab"
    ),
    PLANNER(
        route = BazaarRoutes.PLANNER,
        label = "Planner",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_planner_tab"
    ),
    PROFILE(
        route = BazaarRoutes.SETTINGS,
        label = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile_tab"
    )
}
