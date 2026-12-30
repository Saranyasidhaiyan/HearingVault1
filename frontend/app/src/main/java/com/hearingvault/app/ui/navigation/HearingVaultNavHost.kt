package com.hearingvault.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hearingvault.app.di.AppContainer
import com.hearingvault.app.ui.screens.audiograms.AudiogramDetailScreen
import com.hearingvault.app.ui.screens.audiograms.AudiogramEditorScreen
import com.hearingvault.app.ui.screens.audiograms.AudiogramsScreen
import com.hearingvault.app.ui.screens.auth.LoginScreen
import com.hearingvault.app.ui.screens.auth.RegisterScreen
import com.hearingvault.app.ui.screens.care.CareScreen
import com.hearingvault.app.ui.screens.home.HomeScreen
import com.hearingvault.app.ui.screens.profile.ProfileScreen
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.ui.viewmodel.AuthViewModel
import com.hearingvault.app.ui.viewmodel.CareViewModel
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import com.hearingvault.app.ui.viewmodel.ProfileViewModel

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Default.Home),
    BottomTab(Routes.AUDIOGRAMS, "Audiograms", Icons.Default.GraphicEq),
    BottomTab(Routes.CARE, "Care", Icons.Default.Headphones),
    BottomTab(Routes.PROFILE, "Profile", Icons.Default.Person),
)

@Composable
fun HearingVaultNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val isLoggedIn by container.authRepository.isLoggedIn.collectAsState()

    val authVm: AuthViewModel = viewModel(factory = container.viewModelFactory)
    val homeVm: HomeViewModel = viewModel(factory = container.viewModelFactory)
    val audiogramVm: AudiogramViewModel = viewModel(factory = container.viewModelFactory)
    val careVm: CareViewModel = viewModel(factory = container.viewModelFactory)
    val profileVm: ProfileViewModel = viewModel(factory = container.viewModelFactory)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    // Redirect to login if session expires/clears
    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn && currentRoute != null && currentRoute != Routes.LOGIN && currentRoute != Routes.REGISTER) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = if (isLoggedIn) Routes.HOME else Routes.LOGIN,
            ) {
                composable(Routes.LOGIN) {
                    LoginScreen(
                        viewModel = authVm,
                        onNavigateToRegister = { navController.navigate(Routes.REGISTER) },
                        onAuthSuccess = {
                            homeVm.refresh()
                            audiogramVm.loadList()
                            careVm.refreshAll()
                            profileVm.loadProfile()
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.REGISTER) {
                    RegisterScreen(
                        viewModel = authVm,
                        onBack = { navController.popBackStack() },
                        onAuthSuccess = {
                            homeVm.refresh()
                            audiogramVm.loadList()
                            careVm.refreshAll()
                            profileVm.loadProfile()
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        viewModel = homeVm,
                        onOpenAudiogram = { id -> navController.navigate(Routes.audiogramDetail(id)) },
                        onNewAudiogram = { navController.navigate(Routes.AUDIOGRAM_NEW) },
                        onOpenCareDevices = {
                            careVm.selectTab(0)
                            navController.navigate(Routes.CARE) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenCareLogs = {
                            careVm.selectTab(1)
                            navController.navigate(Routes.CARE) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable(Routes.AUDIOGRAMS) {
                    AudiogramsScreen(
                        viewModel = audiogramVm,
                        onOpenDetail = { id -> navController.navigate(Routes.audiogramDetail(id)) },
                        onCreateNew = { navController.navigate(Routes.AUDIOGRAM_NEW) },
                    )
                }

                composable(
                    route = Routes.AUDIOGRAM_DETAIL,
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry ->
                    val id = entry.arguments?.getInt("id") ?: return@composable
                    AudiogramDetailScreen(
                        audiogramId = id,
                        viewModel = audiogramVm,
                        onBack = {
                            homeVm.refresh()
                            navController.popBackStack()
                        },
                        onEdit = { editId -> navController.navigate(Routes.audiogramEdit(editId)) },
                    )
                }

                composable(Routes.AUDIOGRAM_NEW) {
                    AudiogramEditorScreen(
                        editingId = null,
                        viewModel = audiogramVm,
                        onBack = { navController.popBackStack() },
                        onSaved = { savedId ->
                            homeVm.refresh()
                            navController.navigate(Routes.audiogramDetail(savedId)) {
                                popUpTo(Routes.AUDIOGRAM_NEW) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = Routes.AUDIOGRAM_EDIT,
                    arguments = listOf(navArgument("id") { type = NavType.IntType }),
                ) { entry ->
                    val id = entry.arguments?.getInt("id") ?: return@composable
                    AudiogramEditorScreen(
                        editingId = id,
                        viewModel = audiogramVm,
                        onBack = { navController.popBackStack() },
                        onSaved = { _ ->
                            homeVm.refresh()
                            navController.popBackStack()
                        },
                    )
                }

                composable(Routes.CARE) {
                    CareScreen(viewModel = careVm)
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        viewModel = profileVm,
                        onLoggedOut = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }
            }
        }
    }
}
