package com.cutofflock.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.Dialog
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cutofflock.app.data.CutoffRepository
import com.cutofflock.app.data.CutoffUserState
import com.cutofflock.app.service.FocusTimerService
import com.cutofflock.app.ui.screens.BlockScreen
import com.cutofflock.app.ui.screens.FocusScreen
import com.cutofflock.app.ui.screens.MocksScreen
import com.cutofflock.app.ui.screens.PaywallDialogContent
import com.cutofflock.app.ui.screens.StatsScreen
import kotlinx.coroutines.launch

private enum class CutoffTab(val route: String, val label: String, val icon: ImageVector) {
    FOCUS("focus", "Focus", Icons.Rounded.Timer),
    BLOCK("block", "Block", Icons.Rounded.Shield),
    MOCKS("mocks", "Mocks", Icons.Rounded.Assignment),
    STATS("stats", "Stats", Icons.Rounded.BarChart)
}

@Composable
fun CutoffLockRoot(
    repository: CutoffRepository,
    userState: CutoffUserState
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: CutoffTab.FOCUS.route
    val liveTimer by FocusTimerService.timerState.collectAsState()
    val scope = rememberCoroutineScope()
    var showPaywall by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                CutoffTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(CutoffTab.FOCUS.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = CutoffTab.FOCUS.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(CutoffTab.FOCUS.route) {
                FocusScreen(
                    state = userState,
                    timer = liveTimer,
                    onSelectSubject = { sub -> scope.launch { repository.setSubject(sub) } },
                    onToggleStrictMode = { on -> scope.launch { repository.setStrictMode(on) } },
                    onOpenPassSheet = { showPaywall = true }
                )
            }
            composable(CutoffTab.BLOCK.route) {
                BlockScreen(
                    state = userState,
                    onAcceptDisclosure = { scope.launch { repository.setAccessibilityDisclosureAccepted(true) } },
                    onToggleShortFeed = { key, on -> scope.launch { repository.setShortFeedToggle(key, on) } },
                    onToggleFullApp = { pkg, on -> scope.launch { repository.toggleFullAppBlock(pkg, on) } }
                )
            }
            composable(CutoffTab.MOCKS.route) {
                MocksScreen(
                    state = userState,
                    onLaunchedToFocus = {
                        navController.navigate(CutoffTab.FOCUS.route) {
                            popUpTo(CutoffTab.FOCUS.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(CutoffTab.STATS.route) {
                StatsScreen(
                    state = userState,
                    onToggleAmoled = { on -> scope.launch { repository.setAmoledDarkMode(on) } },
                    onUpdateExam = { exam, dateIso, target ->
                        scope.launch { repository.updateExam(exam, dateIso, target) }
                    },
                    onOpenPassSheet = { showPaywall = true }
                )
            }
        }
    }

    if (showPaywall) {
        Dialog(onDismissRequest = { showPaywall = false }) {
            PaywallDialogContent(onDismiss = { showPaywall = false })
        }
    }
}
