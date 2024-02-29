package dev.bg.octo

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

enum class ScaffoldVisibility {
    Gone,
    Top,
    NavOnly,
    ActionsOnly,
    BottomActionsOnly
}

@Immutable
sealed class Route(
    val route: String,
    @StringRes val resourceId: Int
) {
    data object Setup: Route("setup", R.string.setup)
    data object Home: Route("home", R.string.home)
    data object Usage: Route("usage", R.string.usage)
    data object Calculator: Route("calculator", R.string.calculator)
    data object Notifications: Route("notifications", R.string.notifications)
    data object Settings: Route("settings", R.string.settings)
    data object Credits: Route("credits", R.string.credits)

    companion object {
        val navbarItems = mapOf(
            Home to R.drawable.baseline_home_24,
            Usage to R.drawable.baseline_calculate_24
        )

        fun getScaffoldVisibility(route: String?): ScaffoldVisibility = when (route) {
            Setup.route -> ScaffoldVisibility.Gone
            Home.route -> ScaffoldVisibility.BottomActionsOnly
            Usage.route -> ScaffoldVisibility.BottomActionsOnly
            Calculator.route -> ScaffoldVisibility.NavOnly
            Notifications.route -> ScaffoldVisibility.NavOnly
            Settings.route -> ScaffoldVisibility.NavOnly
            Credits.route -> ScaffoldVisibility.NavOnly
            else -> ScaffoldVisibility.ActionsOnly
        }
    }
}