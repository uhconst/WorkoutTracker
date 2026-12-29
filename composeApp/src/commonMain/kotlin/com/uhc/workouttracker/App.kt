package com.uhc.workouttracker

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import com.uhc.workouttracker.core.sync.SyncEvents
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uhc.workouttracker.core.theme.Theme
import com.uhc.workouttracker.core.theme.WorkoutTrackerTheme
import com.uhc.workouttracker.core.theme.dimensions
import com.uhc.workouttracker.core.haptic.LocalHapticFeedback
import com.uhc.workouttracker.core.haptic.rememberHapticFeedback
import com.uhc.workouttracker.authentication.domain.repository.AuthRepository
import com.uhc.workouttracker.navigation.LocalNavController
import com.uhc.workouttracker.navigation.NavRoute
import com.uhc.workouttracker.navigation.TicketMasterNavHost
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

data class NavigationItem(
    val title: String,
    val icon: @Composable () -> Unit,
    val route: String? = null,
    val onClick: () -> Unit = {}
)

@Composable
fun App() {
    val navController: NavHostController = rememberNavController()
    val hapticFeedback = rememberHapticFeedback()
    val authRepository: AuthRepository = koinInject()
    val syncEvents: SyncEvents = koinInject()
    val syncSnackbarHostState = remember { SnackbarHostState() }

    // Background uploads outlive the screen that started them, so their failures surface app-wide.
    LaunchedEffect(syncEvents) {
        syncEvents.messages.collect { syncSnackbarHostState.showSnackbar(it) }
    }

    CompositionLocalProvider(
        LocalNavController provides navController,
        LocalHapticFeedback provides hapticFeedback
    ) {
        WorkoutTrackerTheme {
            Surface {
                val drawerState = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val currentBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = currentBackStackEntry?.destination?.route ?: ""
                val selectedItemIndex = when {
                    currentRoute.contains("WorkoutListDestination") -> 0
                    currentRoute.contains("MuscleGroupsDestination") -> 1
                    currentRoute.contains("AddExerciseDestination") -> 2
                    currentRoute.contains("GymsDestination") -> 3
                    else -> 0
                }

                val navigationItems = listOf(
                    NavigationItem(
                        title = "View Workouts",
                        icon = {
                            Icon(
                                Icons.Default.FitnessCenter,
                                contentDescription = "View Workouts"
                            )
                        },
                        onClick = {
                            navController.navigate(NavRoute.WorkoutListDestination) {
                                popUpTo(NavRoute.WorkoutListDestination) { inclusive = true }
                            }
                        }
                    ),
                    NavigationItem(
                        title = "Muscle Groups",
                        icon = {
                            Icon(
                                Icons.Default.Category,
                                contentDescription = "Muscle Groups"
                            )
                        },
                        onClick = {
                            navController.navigate(NavRoute.MuscleGroupsDestination) {
                                popUpTo(NavRoute.MuscleGroupsDestination) { inclusive = true }
                            }
                        }
                    ),
                    NavigationItem(
                        title = "Add Exercise",
                        icon = { Icon(Icons.Default.Add, contentDescription = "Add Exercise") },
                        onClick = {
                            navController.navigate(NavRoute.AddExerciseDestination()) {
                                popUpTo(NavRoute.WorkoutListDestination) { inclusive = true }
                            }
                        }
                    ),
                    NavigationItem(
                        title = "Gyms",
                        icon = { Icon(Icons.Default.Place, contentDescription = "Gyms") },
                        onClick = {
                            navController.navigate(NavRoute.GymsDestination) {
                                popUpTo(NavRoute.GymsDestination) { inclusive = true }
                            }
                        }
                    ),
                    NavigationItem(
                        title = "Logout",
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Logout"
                            )
                        },
                        onClick = {
                            scope.launch {
                                // Navigate regardless of sign-out result so the user is
                                // never stuck on a screen with a broken session.
                                runCatching { authRepository.signOut() }
                                navController.navigate(NavRoute.AuthenticationDestination) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            }
                        }
                    )
                )

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet {
                            Text(
                                "Workout Tracker",
                                modifier = Modifier.padding(Theme.dimensions.spacing.medium),
                                style = MaterialTheme.typography.titleLarge
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                            navigationItems.forEachIndexed { index, item ->
                                NavigationDrawerItem(
                                    label = { Text(item.title) },
                                    selected = index == selectedItemIndex,
                                    onClick = {
                                        scope.launch {
                                            drawerState.close()
                                        }
                                        item.onClick()
                                    },
                                    icon = item.icon,
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                            }
                        }
                    }
                ) {
                    Box {
                        TicketMasterNavHost(
                            navController = navController,
                            drawerState = drawerState
                        )
                        SnackbarHost(
                            hostState = syncSnackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                }
            }
        }
    }
}