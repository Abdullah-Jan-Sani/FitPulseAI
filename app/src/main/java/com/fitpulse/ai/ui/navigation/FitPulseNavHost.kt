package com.fitpulse.ai.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fitpulse.ai.ui.components.AnimatedSplashScreen
import com.fitpulse.ai.ui.components.FitPulseCard
import com.fitpulse.ai.ui.components.FitPulseLogo
import com.fitpulse.ai.ui.screens.achievements.AchievementsScreen
import com.fitpulse.ai.ui.screens.ai.AiFormCheckerScreen
import com.fitpulse.ai.ui.screens.ai.AiWorkoutGeneratorScreen
import com.fitpulse.ai.ui.screens.ai.GymGptScreen
import com.fitpulse.ai.ui.screens.auth.*
import com.fitpulse.ai.ui.screens.calendar.CalendarScreen
import com.fitpulse.ai.ui.screens.dashboard.DashboardScreen
import com.fitpulse.ai.ui.screens.library.ExerciseLibraryScreen
import com.fitpulse.ai.ui.screens.nutrition.NutritionScreen
import com.fitpulse.ai.ui.screens.profile.ProfileScreen
import com.fitpulse.ai.ui.screens.profile.SettingsScreen
import com.fitpulse.ai.ui.screens.progress.ProgressAnalyticsScreen
import com.fitpulse.ai.ui.screens.recovery.RecoveryScreen
import com.fitpulse.ai.ui.screens.workouts.ActiveWorkoutScreen
import com.fitpulse.ai.ui.screens.workouts.WorkoutsScreen
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel
import kotlinx.coroutines.launch

object AppRoute {
    // Auth & Startup
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val FORGOT_PASSWORD = "forgot_password"
    const val EMAIL_VERIFY = "email_verify"
    const val ONBOARDING = "onboarding"

    // 11 Main Navigation Modules
    const val DASHBOARD = "dashboard"
    const val WORKOUTS = "workouts"
    const val AI_COACH = "ai_coach"
    const val NUTRITION = "nutrition"
    const val PROGRESS = "progress"
    const val RECOVERY = "recovery"
    const val CALENDAR = "calendar"
    const val EXERCISE_LIBRARY = "exercise_library"
    const val ACHIEVEMENTS = "achievements"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    // Secondary Full Workflows
    const val ACTIVE_WORKOUT = "active_workout"
    const val AI_WORKOUT_GEN = "ai_workout_gen"
    const val FORM_CHECKER = "form_checker"
    const val FOOD_CAPTURE = "food_capture"
}

data class NavMenuItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val MainNavItems = listOf(
    NavMenuItem(AppRoute.DASHBOARD, "Dashboard", Icons.Rounded.Dashboard),
    NavMenuItem(AppRoute.WORKOUTS, "Workouts", Icons.Rounded.FitnessCenter),
    NavMenuItem(AppRoute.AI_COACH, "Pulse AI", Icons.Rounded.AutoAwesome),
    NavMenuItem(AppRoute.NUTRITION, "Nutrition", Icons.Rounded.Restaurant),
    NavMenuItem(AppRoute.PROGRESS, "Progress", Icons.Rounded.BarChart),
    NavMenuItem(AppRoute.RECOVERY, "Recovery", Icons.Rounded.Favorite),
    NavMenuItem(AppRoute.CALENDAR, "Calendar", Icons.Rounded.CalendarMonth),
    NavMenuItem(AppRoute.EXERCISE_LIBRARY, "Exercise Library", Icons.Rounded.MenuBook),
    NavMenuItem(AppRoute.ACHIEVEMENTS, "Achievements", Icons.Rounded.EmojiEvents),
    NavMenuItem(AppRoute.PROFILE, "Profile", Icons.Rounded.Person),
    NavMenuItem(AppRoute.SETTINGS, "Settings", Icons.Rounded.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitPulseAppRoot(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentUser by viewModel.currentUser.collectAsState()
    val authLoading by viewModel.authLoading.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val statusMsg by viewModel.statusMessage.collectAsState()
    val notifications by viewModel.notifications.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMsg) {
        statusMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearStatusMessage()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.SPLASH

    val authRoutes = setOf(
        AppRoute.SPLASH,
        AppRoute.WELCOME,
        AppRoute.LOGIN,
        AppRoute.SIGNUP,
        AppRoute.FORGOT_PASSWORD,
        AppRoute.EMAIL_VERIFY,
        AppRoute.ONBOARDING
    )
    val isInMainShell = currentRoute !in authRoutes

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isTabletOrDesktop = screenWidthDp >= 720
    var sidebarCollapsed by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showQuickActionsSheet by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }

    fun navigateToMain(route: String) {
        navController.navigate(route) {
            popUpTo(AppRoute.DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateResetTo(route: String) {
        navController.navigate(route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    val appContent: @Composable (Modifier) -> Unit = { modifier ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.SPLASH,
            modifier = modifier,
            enterTransition = {
                fadeIn(tween(240)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(260)) { it / 10 }
            },
            exitTransition = {
                fadeOut(tween(180))
            },
            popEnterTransition = {
                fadeIn(tween(220))
            },
            popExitTransition = {
                fadeOut(tween(180))
            }
        ) {
            composable(AppRoute.SPLASH) {
                AnimatedSplashScreen(
                    onSplashFinished = {
                        val user = currentUser
                        when {
                            user == null -> navigateResetTo(AppRoute.WELCOME)
                            !user.onboardingCompleted -> navigateResetTo(AppRoute.ONBOARDING)
                            else -> navigateResetTo(AppRoute.DASHBOARD)
                        }
                    }
                )
            }

            composable(AppRoute.WELCOME) {
                WelcomeAuthScreen(
                    onNavigateLogin = { navController.navigate(AppRoute.LOGIN) },
                    onNavigateSignUp = { navController.navigate(AppRoute.SIGNUP) },
                    onGoogleSignIn = {
                        viewModel.signInWithGoogle(context) { onboarded ->
                            navigateResetTo(if (onboarded) AppRoute.DASHBOARD else AppRoute.ONBOARDING)
                        }
                    },
                    onGuestDemo = {
                        viewModel.continueAsDemoGuest { onboarded ->
                            navigateResetTo(if (onboarded) AppRoute.DASHBOARD else AppRoute.ONBOARDING)
                        }
                    },
                    isLoading = authLoading,
                    errorText = authError
                )
            }

            composable(AppRoute.LOGIN) {
                LoginScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onForgotPassword = { navController.navigate(AppRoute.FORGOT_PASSWORD) },
                    onSignUpInstead = { navController.navigate(AppRoute.SIGNUP) },
                    onAuthenticated = { onboarded ->
                        navigateResetTo(if (onboarded) AppRoute.DASHBOARD else AppRoute.ONBOARDING)
                    }
                )
            }

            composable(AppRoute.SIGNUP) {
                SignUpScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onLoginInstead = { navController.navigate(AppRoute.LOGIN) },
                    onSignedUp = { navigateResetTo(AppRoute.EMAIL_VERIFY) },
                    onGoogleDone = { onboarded ->
                        navigateResetTo(if (onboarded) AppRoute.DASHBOARD else AppRoute.ONBOARDING)
                    }
                )
            }

            composable(AppRoute.FORGOT_PASSWORD) {
                ForgotAndResetPasswordScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(AppRoute.EMAIL_VERIFY) {
                EmailVerificationScreen(
                    viewModel = viewModel,
                    onContinueToOnboarding = { navigateResetTo(AppRoute.ONBOARDING) }
                )
            }

            composable(AppRoute.ONBOARDING) {
                OnboardingWizardScreen(
                    viewModel = viewModel,
                    onCompleted = { navigateResetTo(AppRoute.DASHBOARD) }
                )
            }

            // 11 Main Modules + Core Workflows
            composable(AppRoute.DASHBOARD) {
                DashboardScreen(viewModel = viewModel, onNavigate = { navigateToMain(it) })
            }
            composable(AppRoute.WORKOUTS) {
                WorkoutsScreen(viewModel = viewModel, onNavigate = { navigateToMain(it) })
            }
            composable(AppRoute.AI_COACH) {
                GymGptScreen(viewModel = viewModel)
            }
            composable(AppRoute.NUTRITION) {
                NutritionScreen(viewModel = viewModel, initialTab = 0)
            }
            composable(AppRoute.FOOD_CAPTURE) {
                NutritionScreen(viewModel = viewModel, initialTab = 1)
            }
            composable(AppRoute.PROGRESS) {
                ProgressAnalyticsScreen(viewModel = viewModel)
            }
            composable(AppRoute.RECOVERY) {
                RecoveryScreen(viewModel = viewModel)
            }
            composable(AppRoute.CALENDAR) {
                CalendarScreen(viewModel = viewModel)
            }
            composable(AppRoute.EXERCISE_LIBRARY) {
                ExerciseLibraryScreen(viewModel = viewModel)
            }
            composable(AppRoute.ACHIEVEMENTS) {
                AchievementsScreen(viewModel = viewModel)
            }
            composable(AppRoute.PROFILE) {
                ProfileScreen(viewModel = viewModel, onNavigate = { navigateToMain(it) })
            }
            composable(AppRoute.SETTINGS) {
                SettingsScreen(viewModel = viewModel, onSignedOut = { navigateResetTo(AppRoute.WELCOME) })
            }
            composable(AppRoute.ACTIVE_WORKOUT) {
                ActiveWorkoutScreen(viewModel = viewModel, onExitToDashboard = { navigateToMain(AppRoute.DASHBOARD) })
            }
            composable(AppRoute.AI_WORKOUT_GEN) {
                AiWorkoutGeneratorScreen(viewModel = viewModel, onNavigate = { navigateToMain(it) })
            }
            composable(AppRoute.FORM_CHECKER) {
                AiFormCheckerScreen(viewModel = viewModel)
            }
        }
    }

    if (!isInMainShell) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = colors.bgMain
        ) { inner ->
            appContent(Modifier.fillMaxSize().padding(inner))
        }
        return
    }

    val unreadCount = notifications.count { !it.isRead }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isTabletOrDesktop,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.bgSecondary,
                drawerContentColor = colors.textPrimary,
                modifier = Modifier.width(280.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FitPulseLogo(size = 42.dp, animateGlow = false)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("FITPULSE AI", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = colors.textPrimary)
                            Text("All 11 Modules", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = colors.border)
                    Spacer(modifier = Modifier.height(10.dp))

                    MainNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateToMain(item.route)
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = colors.accent.copy(alpha = 0.16f),
                                selectedIconColor = colors.accent,
                                selectedTextColor = colors.accent,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    ) {
        Row(modifier = Modifier.fillMaxSize().background(colors.bgMain)) {
            // Desktop / Tablet Collapsible Left Sidebar
            if (isTabletOrDesktop) {
                Column(
                    modifier = Modifier
                        .width(if (sidebarCollapsed) 76.dp else 232.dp)
                        .fillMaxHeight()
                        .background(colors.bgSecondary)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 14.dp, horizontal = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (sidebarCollapsed) Arrangement.Center else Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!sidebarCollapsed) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FitPulseLogo(size = 34.dp, animateGlow = false)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("FITPULSE AI", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = colors.textPrimary)
                            }
                        }
                        IconButton(onClick = { sidebarCollapsed = !sidebarCollapsed }) {
                            Icon(
                                if (sidebarCollapsed) Icons.Rounded.ChevronRight else Icons.Rounded.MenuOpen,
                                contentDescription = "Toggle Sidebar",
                                tint = colors.accent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MainNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { navigateToMain(item.route) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (sidebarCollapsed) Arrangement.Center else Arrangement.Start
                        ) {
                            Icon(item.icon, contentDescription = item.label, tint = if (selected) colors.accent else colors.textSecondary)
                            if (!sidebarCollapsed) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = colors.bgMain,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = colors.bgSecondary,
                            titleContentColor = colors.textPrimary
                        ),
                        navigationIcon = {
                            if (!isTabletOrDesktop) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Open All Navigation", tint = colors.textPrimary)
                                }
                            }
                        },
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FitPulseLogo(size = 28.dp, animateGlow = false)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = MainNavItems.firstOrNull { it.route == currentRoute }?.label ?: "FITPULSE AI",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            // Global Quick-Action Menu Button
                            IconButton(onClick = { showQuickActionsSheet = true }) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Quick Actions", tint = colors.accent)
                            }
                            // Notification Bell
                            IconButton(onClick = {
                                viewModel.markNotificationsRead()
                                showNotificationsSheet = true
                            }) {
                                BadgedBox(badge = {
                                    if (unreadCount > 0) Badge(containerColor = colors.accent, contentColor = colors.onAccent) { Text("$unreadCount") }
                                }) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = colors.textPrimary)
                                }
                            }
                            // Profile Menu
                            Box {
                                IconButton(onClick = { showProfileMenu = true }) {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = "Profile Menu", tint = colors.textPrimary)
                                }
                                DropdownMenu(expanded = showProfileMenu, onDismissRequest = { showProfileMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Profile") },
                                        leadingIcon = { Icon(Icons.Rounded.Person, null) },
                                        onClick = { showProfileMenu = false; navigateToMain(AppRoute.PROFILE) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Settings") },
                                        leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                        onClick = { showProfileMenu = false; navigateToMain(AppRoute.SETTINGS) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Log Out") },
                                        leadingIcon = { Icon(Icons.Rounded.Logout, null) },
                                        onClick = {
                                            showProfileMenu = false
                                            viewModel.logout { navigateResetTo(AppRoute.WELCOME) }
                                        }
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isTabletOrDesktop) {
                        NavigationBar(containerColor = colors.bgSecondary) {
                            val bottomItems = listOf(
                                NavMenuItem(AppRoute.DASHBOARD, "Home", Icons.Rounded.Dashboard),
                                NavMenuItem(AppRoute.WORKOUTS, "Workouts", Icons.Rounded.FitnessCenter),
                                NavMenuItem(AppRoute.AI_COACH, "Pulse AI", Icons.Rounded.AutoAwesome),
                                NavMenuItem(AppRoute.NUTRITION, "Nutrition", Icons.Rounded.Restaurant),
                                NavMenuItem(AppRoute.PROGRESS, "Progress", Icons.Rounded.BarChart)
                            )
                            bottomItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToMain(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.onAccent,
                                        selectedTextColor = colors.accent,
                                        indicatorColor = colors.accent,
                                        unselectedIconColor = colors.textSecondary,
                                        unselectedTextColor = colors.textSecondary
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                appContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }
    }

    // Global Quick-Action Modal Sheet
    if (showQuickActionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQuickActionsSheet = false },
            containerColor = colors.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Quick Actions", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                val quickList = listOf(
                    Triple("Generate AI Workout", Icons.Rounded.AutoAwesome, AppRoute.AI_WORKOUT_GEN),
                    Triple("Check Exercise Form (Camera)", Icons.Rounded.AccessibilityNew, AppRoute.FORM_CHECKER),
                    Triple("Capture Food Photo", Icons.Rounded.CameraAlt, AppRoute.FOOD_CAPTURE),
                    Triple("Ask Pulse AI", Icons.Rounded.AutoAwesome, AppRoute.AI_COACH),
                    Triple("Log Daily Recovery Check-In", Icons.Rounded.Favorite, AppRoute.RECOVERY),
                    Triple("Open Workout Calendar", Icons.Rounded.CalendarMonth, AppRoute.CALENDAR),
                    Triple("View Fitness Analytics", Icons.Rounded.BarChart, AppRoute.PROGRESS)
                )
                quickList.forEach { (label, icon, route) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bgSecondary)
                            .clickable {
                                showQuickActionsSheet = false
                                navigateToMain(route)
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = colors.accent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accent.copy(alpha = 0.16f))
                        .clickable {
                            showQuickActionsSheet = false
                            viewModel.logWater(250)
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = colors.accent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Quick Log +250 ml Water", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    // Notifications Modal Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = colors.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                notifications.forEach { n ->
                    FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(n.timestampLabel, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(n.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}