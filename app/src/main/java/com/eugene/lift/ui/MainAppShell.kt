package com.eugene.lift.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.eugene.lift.domain.repository.SettingsRepository
import com.eugene.lift.ui.components.LiftBottomNavigationBar
import com.eugene.lift.ui.components.tour.AppTourOverlay
import com.eugene.lift.ui.components.tour.LocalAppTourState
import com.eugene.lift.ui.components.tour.rememberAppTourState
import com.eugene.lift.ui.navigation.BottomNavConfig
import com.eugene.lift.ui.navigation.LiftNavGraph
import com.eugene.lift.ui.navigation.WorkoutRoute
import com.eugene.lift.ui.widget.WidgetLaunchDestination
import kotlinx.coroutines.launch

/**
 * Main app shell that contains the navigation structure and bottom navigation bar.
 *
 * This composable:
 * - Sets up the navigation controller
 * - Displays bottom navigation bar when on main screens
 * - Contains the navigation graph
 */
@Composable
fun MainAppShell(
    settingsRepository: SettingsRepository,
    pendingWidgetDestination: WidgetLaunchDestination? = null,
    onWidgetDestinationConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val bottomNavItems = BottomNavConfig.getBottomNavItems()
    val tourState = rememberAppTourState()
    val scope = rememberCoroutineScope()
    val onboardingComplete by remember(settingsRepository) { settingsRepository.isOnboardingComplete() }
        .collectAsStateWithLifecycle(initialValue = null)
    val appTourSeen by remember(settingsRepository) { settingsRepository.isAppTourSeen() }
        .collectAsStateWithLifecycle(initialValue = null)
    var hasAutoTriggeredTour by rememberSaveable { mutableStateOf(false) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isOnWorkoutRoute = currentDestination?.hierarchy?.any {
        it.hasRoute(WorkoutRoute::class)
    } == true

    LaunchedEffect(onboardingComplete, appTourSeen, isOnWorkoutRoute) {
        if (!hasAutoTriggeredTour &&
            onboardingComplete == true &&
            appTourSeen == false &&
            isOnWorkoutRoute
        ) {
            hasAutoTriggeredTour = true
            tourState.startTour()
        }
    }

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.hasRoute(item.route::class) } == true
    }

    CompositionLocalProvider(LocalAppTourState provides tourState) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                bottomBar = {
                    if (showBottomBar) {
                        LiftBottomNavigationBar(
                            navController = navController,
                            currentDestination = currentDestination,
                            items = bottomNavItems
                        )
                    }
                }
            ) { innerPadding ->
                LiftNavGraph(
                    navController = navController,
                    settingsRepository = settingsRepository,
                    pendingWidgetDestination = pendingWidgetDestination,
                    onWidgetDestinationConsumed = onWidgetDestinationConsumed,
                    onReplayTour = {
                        navController.navigate(WorkoutRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                        tourState.startTour()
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }

            AppTourOverlay(
                tourState = tourState,
                onFinishOrSkip = {
                    tourState.dismiss()
                    scope.launch { settingsRepository.setAppTourSeen(true) }
                }
            )
        }
    }
}
