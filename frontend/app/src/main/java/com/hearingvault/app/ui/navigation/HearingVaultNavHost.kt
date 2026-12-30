package com.hearingvault.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hearingvault.app.di.AppContainer
import com.hearingvault.app.ui.screens.appointments.AppointmentsScreen
import com.hearingvault.app.ui.screens.audiograms.AudiogramDetailScreen
import com.hearingvault.app.ui.screens.audiograms.AudiogramEditorScreen
import com.hearingvault.app.ui.screens.audiograms.AudiogramsScreen
import com.hearingvault.app.ui.screens.auth.ForgotPasswordScreen
import com.hearingvault.app.ui.screens.auth.LoginScreen
import com.hearingvault.app.ui.screens.auth.RegisterScreen
import com.hearingvault.app.ui.screens.auth.VerifyEmailOtpScreen
import com.hearingvault.app.ui.screens.calendar.CalendarScreen
import com.hearingvault.app.ui.screens.care.CareScreen
import com.hearingvault.app.ui.screens.eyecare.EyeCareScreen
import com.hearingvault.app.ui.screens.history.HistoryScreen
import com.hearingvault.app.ui.screens.home.HomeScreen
import com.hearingvault.app.ui.screens.onboarding.OnboardingScreen
import com.hearingvault.app.ui.screens.profile.ProfileScreen
import com.hearingvault.app.ui.screens.splash.SplashScreen
import com.hearingvault.app.ui.viewmodel.AppointmentViewModel
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.ui.viewmodel.AuthViewModel
import com.hearingvault.app.ui.viewmodel.CareViewModel
import com.hearingvault.app.ui.viewmodel.EyeCareViewModel
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import com.hearingvault.app.ui.viewmodel.ProfileViewModel

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Home", Icons.Rounded.Home),
    BottomTab(Routes.EYE_CARE, "Eye Care", Icons.Rounded.Visibility),
    BottomTab(Routes.AUDIOGRAMS, "Hearing", Icons.Rounded.GraphicEq),
    BottomTab(Routes.APPOINTMENTS, "Visits", Icons.Rounded.EventAvailable),
    BottomTab(Routes.PROFILE, "Profile", Icons.Rounded.Person),
)

@Composable
fun HearingVaultNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val isLoggedIn by container.authRepository.isLoggedIn.collectAsState()

    val authVm: AuthViewModel = viewModel(factory = container.viewModelFactory)
    val homeVm: HomeViewModel = viewModel(factory = container.viewModelFactory)
    val audiogramVm: AudiogramViewModel = viewModel(factory = container.viewModelFactory)
    val appointmentVm: AppointmentViewModel = viewModel(factory = container.viewModelFactory)
    val careVm: CareViewModel = viewModel(factory = container.viewModelFactory)
    val eyeCareVm: EyeCareViewModel = viewModel(factory = container.viewModelFactory)
    val profileVm: ProfileViewModel = viewModel(factory = container.viewModelFactory)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun resetAndReloadForCurrentUser() {
        homeVm.resetState()
        audiogramVm.resetState()
        appointmentVm.resetState()
        careVm.resetState()
        eyeCareVm.resetState()
        profileVm.resetState()
        homeVm.refresh()
        audiogramVm.loadList()
        appointmentVm.loadAppointments()
        careVm.refreshAll()
        eyeCareVm.loadRecords()
        profileVm.loadProfile()
    }

    fun clearAllUserMemory() {
        homeVm.resetState()
        audiogramVm.resetState()
        appointmentVm.resetState()
        careVm.resetState()
        eyeCareVm.resetState()
        profileVm.resetState()
    }

    LaunchedEffect(isLoggedIn) {
        val isAuthRoute = currentRoute == Routes.SPLASH ||
            currentRoute == Routes.ONBOARDING ||
            currentRoute == Routes.LOGIN ||
            currentRoute == Routes.REGISTER ||
            currentRoute == Routes.VERIFY_OTP ||
            currentRoute == Routes.FORGOT_PASSWORD
        if (!isLoggedIn && currentRoute != null && !isAuthRoute) {
            clearAllUserMemory()
            navController.navigate(Routes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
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
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                enterTransition = { fadeIn(animationSpec = tween(220)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) },
                popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                popExitTransition = { fadeOut(animationSpec = tween(180)) },
            ) {
                composable(
                    route = Routes.SPLASH,
                    exitTransition = { fadeOut(animationSpec = tween(360)) },
                ) {
                    SplashScreen(
                        onFinished = {
                            val destination = when {
                                !container.sessionStore.hasCompletedOnboarding() -> Routes.ONBOARDING
                                isLoggedIn -> {
                                    resetAndReloadForCurrentUser()
                                    Routes.HOME
                                }
                                else -> Routes.LOGIN
                            }
                            navController.navigate(destination) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = Routes.ONBOARDING,
                    enterTransition = { fadeIn(animationSpec = tween(300)) },
                    exitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(280)) + fadeOut(tween(220))
                    },
                ) {
                    OnboardingScreen(
                        onComplete = {
                            container.sessionStore.markOnboardingCompleted()
                            val destination = if (isLoggedIn) {
                                resetAndReloadForCurrentUser()
                                Routes.HOME
                            } else {
                                Routes.LOGIN
                            }
                            navController.navigate(destination) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.LOGIN) {
                    LoginScreen(
                        viewModel = authVm,
                        onNavigateToRegister = {
                            authVm.clearMessages()
                            navController.navigate(Routes.REGISTER)
                        },
                        onNavigateToForgotPassword = {
                            navController.navigate(Routes.FORGOT_PASSWORD)
                        },
                        onNeedsVerification = { email ->
                            navController.navigate(Routes.verifyOtp(email))
                        },
                        onAuthSuccess = {
                            resetAndReloadForCurrentUser()
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = Routes.REGISTER,
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(280)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(260)) + fadeOut(tween(200))
                    },
                ) {
                    RegisterScreen(
                        viewModel = authVm,
                        onBack = { navController.popBackStack() },
                        onVerificationRequired = { email ->
                            navController.navigate(Routes.verifyOtp(email)) {
                                popUpTo(Routes.REGISTER) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = Routes.VERIFY_OTP,
                    arguments = listOf(navArgument("email") { type = NavType.StringType }),
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(280)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(260)) + fadeOut(tween(200))
                    },
                ) { entry ->
                    val encodedEmail = entry.arguments?.getString("email").orEmpty()
                    val decodedEmail = runCatching {
                        java.net.URLDecoder.decode(encodedEmail, "UTF-8")
                    }.getOrDefault(encodedEmail)
                    VerifyEmailOtpScreen(
                        email = decodedEmail,
                        viewModel = authVm,
                        onBack = { navController.popBackStack() },
                        onVerified = {
                            resetAndReloadForCurrentUser()
                            navController.navigate(Routes.HOME) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }

                composable(
                    route = Routes.FORGOT_PASSWORD,
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(280)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(260)) + fadeOut(tween(200))
                    },
                ) {
                    ForgotPasswordScreen(
                        viewModel = authVm,
                        onBack = { navController.popBackStack() },
                        onResetComplete = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.HOME) {
                    HomeScreen(
                        viewModel = homeVm,
                        onOpenAudiogram = { id -> navController.navigate(Routes.audiogramDetail(id)) },
                        onNewAudiogram = { navController.navigate(Routes.AUDIOGRAM_NEW) },
                        onOpenAudiogramsList = {
                            navController.navigate(Routes.AUDIOGRAMS) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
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
                        onOpenCareDocs = {
                            careVm.selectTab(2)
                            navController.navigate(Routes.CARE) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenProfile = {
                            navController.navigate(Routes.PROFILE) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenCalendar = {
                            navController.navigate(Routes.CALENDAR)
                        },
                        onOpenHistory = {
                            navController.navigate(Routes.HISTORY)
                        },
                    )
                }

                composable(Routes.HISTORY) {
                    HistoryScreen(
                        eyeCareViewModel = eyeCareVm,
                        audiogramViewModel = audiogramVm,
                        appointmentViewModel = appointmentVm,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.CALENDAR) {
                    CalendarScreen(
                        homeViewModel = homeVm,
                        eyeCareViewModel = eyeCareVm,
                        audiogramViewModel = audiogramVm,
                        appointmentViewModel = appointmentVm,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.EYE_CARE) {
                    EyeCareScreen(
                        viewModel = eyeCareVm,
                        onOpenReports = {
                            careVm.selectTab(2)
                            navController.navigate(Routes.CARE) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenAppointments = {
                            careVm.selectTab(0)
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
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(280)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Right, tween(260)) + fadeOut(tween(200))
                    },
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

                composable(
                    route = Routes.AUDIOGRAM_NEW,
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(300)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(260)) + fadeOut(tween(200))
                    },
                ) {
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
                    enterTransition = {
                        slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Up, tween(300)) + fadeIn(tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Down, tween(260)) + fadeOut(tween(200))
                    },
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

                composable(Routes.APPOINTMENTS) {
                    AppointmentsScreen(viewModel = appointmentVm)
                }

                composable(Routes.CARE) {
                    CareScreen(viewModel = careVm)
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        viewModel = profileVm,
                        onLoggedOut = {
                            clearAllUserMemory()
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
