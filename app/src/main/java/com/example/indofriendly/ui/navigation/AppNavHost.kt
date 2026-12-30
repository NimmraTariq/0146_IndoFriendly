package com.example.indofriendly.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.indofriendly.data.AppContainer
import com.example.indofriendly.ui.screens.AssistantScreen
import com.example.indofriendly.ui.screens.ExportedFilesScreen
import com.example.indofriendly.ui.screens.GuideScreen
import com.example.indofriendly.ui.screens.HistoryDetailScreen
import com.example.indofriendly.ui.screens.HistoryScreen
import com.example.indofriendly.ui.screens.LoginScreen
import com.example.indofriendly.ui.screens.PlaceDetailScreen
import com.example.indofriendly.ui.screens.PlaceFormScreen
import com.example.indofriendly.ui.screens.ProfileScreen
import com.example.indofriendly.ui.screens.RegisterScreen
import com.example.indofriendly.viewmodel.AssistantViewModel
import com.example.indofriendly.viewmodel.AuthViewModel
import com.example.indofriendly.viewmodel.ExportedFilesViewModel
import com.example.indofriendly.viewmodel.GuideViewModel
import com.example.indofriendly.viewmodel.HistoryDetailViewModel
import com.example.indofriendly.viewmodel.HistoryViewModel
import com.example.indofriendly.viewmodel.PlaceDetailViewModel
import com.example.indofriendly.viewmodel.PlaceFormViewModel
import com.example.indofriendly.viewmodel.ProfileViewModel
import com.example.indofriendly.viewmodel.SessionState
import com.example.indofriendly.viewmodel.SessionViewModel

private data class BottomNavTab(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

private val STUDENT_TABS = listOf(
    BottomNavTab(Screen.Assistant, "Assistant", Icons.Default.AutoAwesome),
    BottomNavTab(Screen.History, "History", Icons.Default.History),
    BottomNavTab(Screen.Guide, "Guide", Icons.Default.Place),
    BottomNavTab(Screen.StudentProfile, "Profile", Icons.Default.Person)
)

private val ADMIN_TABS = listOf(
    BottomNavTab(Screen.AdminPlaces, "Places", Icons.Default.Place),
    BottomNavTab(Screen.AdminProfile, "Profile", Icons.Default.Person)
)

/**
 * Root Navigation Compose host with separate Auth graph and role-based Main graphs
 * (FR-005, FR-006, FR-011, NFR-013, SRS 4.3 & 6.8).
 */
@Composable
fun AppNavHost(container: AppContainer) {
    val sessionViewModel: SessionViewModel = viewModel(
        factory = SessionViewModel.factory(container.authRepository)
    )
    val sessionState by sessionViewModel.sessionState.collectAsState()
    val sessionMessage by sessionViewModel.sessionMessage.collectAsState()

    // Wait briefly for initial DataStore read so logged-in users skip Login cleanly (FR-005)
    if (sessionState is SessionState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var registerNotice by remember { mutableStateOf<String?>(null) }

    val startGraph = when (val s = sessionState) {
        is SessionState.Authenticated -> if (s.role == "ADMIN") Screen.AdminGraph.route else Screen.StudentGraph.route
        else -> Screen.AuthGraph.route
    }

    // React to login (FR-002), logout (FR-006), or expired refresh (FR-004) by clearing the back stack
    LaunchedEffect(sessionState) {
        val targetGraph = when (val s = sessionState) {
            is SessionState.Authenticated -> if (s.role == "ADMIN") Screen.AdminGraph.route else Screen.StudentGraph.route
            is SessionState.Unauthenticated -> Screen.AuthGraph.route
            is SessionState.Loading -> return@LaunchedEffect
        }
        val currentParent = navController.currentBackStackEntry?.destination?.parent?.route
        if (currentParent != null && currentParent != targetGraph) {
            navController.navigate(targetGraph) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val activeTabs = when (val s = sessionState) {
        is SessionState.Authenticated -> if (s.role == "ADMIN") ADMIN_TABS else STUDENT_TABS
        else -> emptyList()
    }
    val activeStartRoute = when (val s = sessionState) {
        is SessionState.Authenticated -> if (s.role == "ADMIN") Screen.AdminPlaces.route else Screen.Assistant.route
        else -> Screen.Login.route
    }
    val showBottomBar = activeTabs.any { it.screen.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    activeTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.screen.route,
                            onClick = {
                                navController.navigate(tab.screen.route) {
                                    popUpTo(activeStartRoute) {
                                        saveState = true
                                    }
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
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startGraph,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ---------- Authentication Graph (FR-001, FR-002) ----------
            navigation(
                route = Screen.AuthGraph.route,
                startDestination = Screen.Login.route
            ) {
                composable(Screen.Login.route) {
                    val authVm: AuthViewModel = viewModel(
                        factory = AuthViewModel.factory(container.authRepository)
                    )
                    val banner = sessionMessage ?: registerNotice
                    LoginScreen(
                        viewModel = authVm,
                        onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                        bannerMessage = banner,
                        onConsumeBannerMessage = {
                            if (sessionMessage != null) sessionViewModel.consumeSessionMessage()
                            if (registerNotice != null) registerNotice = null
                        }
                    )
                }
                composable(Screen.Register.route) {
                    val authVm: AuthViewModel = viewModel(
                        factory = AuthViewModel.factory(container.authRepository)
                    )
                    RegisterScreen(
                        viewModel = authVm,
                        onNavigateToLogin = { navController.popBackStack() },
                        onRegisterSuccess = {
                            registerNotice = "Registration successful. Please log in."
                            navController.popBackStack()
                        }
                    )
                }
            }

            // ---------- STUDENT Main Graph (FR-011) ----------
            navigation(
                route = Screen.StudentGraph.route,
                startDestination = Screen.Assistant.route
            ) {
                composable(Screen.Assistant.route) {
                    val assistantVm: AssistantViewModel = viewModel(
                        factory = AssistantViewModel.factory(container.aiRepository)
                    )
                    AssistantScreen(viewModel = assistantVm)
                }
                composable(Screen.History.route) {
                    val historyVm: HistoryViewModel = viewModel(
                        factory = HistoryViewModel.factory(
                            container.aiRepository,
                            container.authRepository,
                            container.historyFileStorage
                        )
                    )
                    HistoryScreen(
                        viewModel = historyVm,
                        onEntryClick = { id ->
                            navController.navigate(Screen.HistoryDetail.createRoute(id))
                        },
                        onOpenExportedFiles = {
                            navController.navigate(Screen.ExportedFiles.route)
                        }
                    )
                }
                composable(
                    route = Screen.HistoryDetail.route,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) { entry ->
                    val entryId = entry.arguments?.getInt("id") ?: return@composable
                    val detailVm: HistoryDetailViewModel = viewModel(
                        factory = HistoryDetailViewModel.factory(entryId, container.aiRepository)
                    )
                    HistoryDetailScreen(
                        viewModel = detailVm,
                        onBack = { navController.popBackStack() },
                        onDeleted = { navController.popBackStack() }
                    )
                }
                composable(Screen.ExportedFiles.route) {
                    val filesVm: ExportedFilesViewModel = viewModel(
                        factory = ExportedFilesViewModel.factory(container.historyFileStorage)
                    )
                    ExportedFilesScreen(
                        viewModel = filesVm,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Guide.route) {
                    val guideVm: GuideViewModel = viewModel(
                        factory = GuideViewModel.factory(container.guideRepository)
                    )
                    GuideScreen(
                        viewModel = guideVm,
                        isAdmin = false,
                        onPlaceClick = { id ->
                            navController.navigate(Screen.StudentPlaceDetail.createRoute(id))
                        }
                    )
                }
                composable(
                    route = Screen.StudentPlaceDetail.route,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) { entry ->
                    val placeId = entry.arguments?.getInt("id") ?: return@composable
                    val detailVm: PlaceDetailViewModel = viewModel(
                        factory = PlaceDetailViewModel.factory(placeId, container.guideRepository)
                    )
                    PlaceDetailScreen(
                        viewModel = detailVm,
                        isAdmin = false,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.StudentProfile.route) {
                    val profileVm: ProfileViewModel = viewModel(
                        factory = ProfileViewModel.factory(container.authRepository)
                    )
                    ProfileScreen(viewModel = profileVm)
                }
            }

            // ---------- ADMIN Main Graph (FR-011, UC-06, UC-07) ----------
            navigation(
                route = Screen.AdminGraph.route,
                startDestination = Screen.AdminPlaces.route
            ) {
                composable(Screen.AdminPlaces.route) {
                    val guideVm: GuideViewModel = viewModel(
                        factory = GuideViewModel.factory(container.guideRepository)
                    )
                    GuideScreen(
                        viewModel = guideVm,
                        isAdmin = true,
                        onPlaceClick = { id ->
                            navController.navigate(Screen.AdminPlaceDetail.createRoute(id))
                        },
                        onAddPlace = {
                            navController.navigate(Screen.AdminPlaceAdd.route)
                        },
                        onEditPlace = { id ->
                            navController.navigate(Screen.AdminPlaceEdit.createRoute(id))
                        }
                    )
                }
                composable(
                    route = Screen.AdminPlaceDetail.route,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) { entry ->
                    val placeId = entry.arguments?.getInt("id") ?: return@composable
                    val detailVm: PlaceDetailViewModel = viewModel(
                        factory = PlaceDetailViewModel.factory(placeId, container.guideRepository)
                    )
                    PlaceDetailScreen(
                        viewModel = detailVm,
                        isAdmin = true,
                        onBack = { navController.popBackStack() },
                        onEdit = { id ->
                            navController.navigate(Screen.AdminPlaceEdit.createRoute(id))
                        },
                        onDeleted = { navController.popBackStack() }
                    )
                }
                composable(Screen.AdminPlaceAdd.route) {
                    val formVm: PlaceFormViewModel = viewModel(
                        factory = PlaceFormViewModel.factory(null, container.guideRepository)
                    )
                    PlaceFormScreen(
                        viewModel = formVm,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Screen.AdminPlaceEdit.route,
                    arguments = listOf(navArgument("id") { type = NavType.IntType })
                ) { entry ->
                    val placeId = entry.arguments?.getInt("id") ?: return@composable
                    val formVm: PlaceFormViewModel = viewModel(
                        factory = PlaceFormViewModel.factory(placeId, container.guideRepository)
                    )
                    PlaceFormScreen(
                        viewModel = formVm,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable(Screen.AdminProfile.route) {
                    val profileVm: ProfileViewModel = viewModel(
                        factory = ProfileViewModel.factory(container.authRepository)
                    )
                    ProfileScreen(viewModel = profileVm)
                }
            }
        }
    }
}
