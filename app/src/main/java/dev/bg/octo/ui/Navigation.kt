package dev.bg.octo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.bg.octo.LocalNavController
import dev.bg.octo.LocalSnackbar
import dev.bg.octo.R
import dev.bg.octo.Route
import dev.bg.octo.ScaffoldVisibility
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.repository.MMKVState
import dev.bg.octo.ui.screens.calculator.CalculatorScreen
import dev.bg.octo.ui.screens.credits.CreditsScreen
import dev.bg.octo.ui.screens.home.HomeScreen
import dev.bg.octo.ui.screens.notifications.NotificationsScreen
import dev.bg.octo.ui.screens.settings.SettingsScreen
import dev.bg.octo.ui.screens.setup.SetupScreen
import dev.bg.octo.ui.screens.usage.UsageScreen
import dev.bg.octo.util.ktx.navigate
import javax.inject.Inject

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun Navigation(
    viewModel: NavigationViewModel = hiltViewModel(),
    mmkvState: State<MMKVState> = viewModel.mmkvState.collectAsStateWithLifecycle()
) {
    val navController = LocalNavController.current
    val backStack by navController.currentBackStackEntryAsState()
    val snackbarHostState = LocalSnackbar.current

    val scaffoldVisibility = Route.getScaffoldVisibility(backStack?.destination?.route)

    val isSetup by remember {
        derivedStateOf {
            mmkvState.value.tariffCode != null &&
            mmkvState.value.regionCode != null
        }
    }
    val shouldShowNavbar by remember {
        derivedStateOf {
            mmkvState.value.apiKey != null &&
            mmkvState.value.mpan != null &&
            mmkvState.value.serialNumber != null
        }
    }

    Scaffold(
        topBar = {
            AnimatedVisibility(scaffoldVisibility != ScaffoldVisibility.Gone) {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        AnimatedVisibility(scaffoldVisibility == ScaffoldVisibility.Top || scaffoldVisibility == ScaffoldVisibility.NavOnly) {
                            IconButton(onClick = { navController.navigateUp() }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null
                                )
                            }
                        }
                    },
                    actions = {
                        AnimatedVisibility(
                            scaffoldVisibility == ScaffoldVisibility.Top ||
                            scaffoldVisibility == ScaffoldVisibility.ActionsOnly ||
                            scaffoldVisibility == ScaffoldVisibility.BottomActionsOnly
                        ) {
                            Row {
                                IconButton(onClick = { navController.navigate(Route.Calculator) }) {
                                    Icon(
                                        painterResource(R.drawable.baseline_calculate_24),
                                        contentDescription = stringResource(R.string.calculator)
                                    )
                                }
                                IconButton(onClick = { navController.navigate(Route.Notifications) }) {
                                    Icon(
                                        Icons.Filled.Notifications,
                                        contentDescription = stringResource(R.string.notifications)
                                    )
                                }
                                IconButton(onClick = { navController.navigate(Route.Settings) }) {
                                    Icon(
                                        Icons.Filled.Settings,
                                        contentDescription = stringResource(R.string.settings)
                                    )
                                }
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            AnimatedVisibility(
                shouldShowNavbar &&
                scaffoldVisibility == ScaffoldVisibility.BottomActionsOnly
            ) {
                NavigationBar {
                    Route.navbarItems.forEach { (route, icon) ->
                        NavigationBarItem(
                            selected = backStack?.destination?.hierarchy?.any { it.route == route.route } == true,
                            onClick = {
                                navController.navigate(route.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    painterResource(icon),
                                    contentDescription = stringResource(route.resourceId)
                                )
                            },
                            label = { Text(stringResource(route.resourceId)) }
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val startDestination = if (isSetup) Route.Home.route else Route.Setup.route

        NavHost(
            navController,
            startDestination,
            Modifier.padding(padding)
        ) {
            composable(Route.Setup.route) {
                SetupScreen()
            }
            composable(Route.Home.route) {
                HomeScreen()
            }
            composable(Route.Usage.route) {
                UsageScreen()
            }
            composable(Route.Calculator.route) {
                CalculatorScreen()
            }
            composable(Route.Notifications.route) {
                NotificationsScreen()
            }
            composable(Route.Settings.route) {
                SettingsScreen()
            }
            composable(Route.Credits.route) {
                CreditsScreen()
            }
        }
    }
}

@HiltViewModel
class NavigationViewModel @Inject constructor(
    mmkvRepository: MMKVRepository
): ViewModel() {
    val mmkvState = mmkvRepository.mmkvState
}