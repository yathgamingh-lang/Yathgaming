package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.android.SystemControlManager
import com.example.data.firebase.LocalPreferencesStore
import com.example.data.firebase.NowGlideRepository
import com.example.data.sports.SportsRepository
import com.example.domain.model.MembershipTier
import com.example.domain.model.UiThemeMode
import com.example.domain.model.UserProfile
import com.example.ui.components.FuturisticBackdrop
import com.example.ui.components.GlassPanel
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MembershipSelectionScreen
import com.example.ui.screens.OnboardingAndAuthScreen
import com.example.ui.screens.PremiumActivationScreen
import com.example.ui.screens.QuickPanelScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SportsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.attemptAutoSignIn
import com.example.ui.screens.signOut
import com.example.ui.theme.LocalNowGlidePalette
import com.example.ui.theme.MembershipVisualMode
import com.example.ui.theme.NowGlideTheme
import com.example.ui.viewmodel.MainSessionViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

object NowGlideRoutes {
    const val HOME = "home"
    const val STUDIO = "studio"
    const val SPORTS = "sports"
    const val QUICK_PANEL = "quick_panel"
    const val SETTINGS = "settings"
    const val MEMBERSHIP = "membership"
    const val ACTIVATION = "activation"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NowGlideAppRoot()
        }
    }
}

@Composable
fun NowGlideAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
        delay(1700L)
        showSplash = false
    }

    NowGlideTheme(visualMode = MembershipVisualMode.CORE_FUSION) {
        if (showSplash) {
            SplashScreen()
        } else {
            val user = currentUser
            if (user == null) {
                OnboardingAndAuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                val uid = user.uid
                key(uid) {
                    AuthenticatedNowGlideApp(
                        currentUserId = uid,
                        displayName = user.displayName ?: "NOW GLIDE Pilot",
                        email = user.email ?: "",
                        onSignOut = {
                            signOut(credentialManager, scope) {
                                currentUser = null
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNowGlideApp(
    currentUserId: String,
    displayName: String,
    email: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val systemControlManager = remember(context) { SystemControlManager(context) }
    val sessionViewModel: MainSessionViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainSessionViewModel(
                    repository = NowGlideRepository(db),
                    localStore = LocalPreferencesStore(app),
                    sportsRepository = SportsRepository(),
                    systemControlManager = systemControlManager,
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email
                )
            }
        }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, sessionViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sessionViewModel.refreshPermissionsAndTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val profileState by sessionViewModel.userProfileState.collectAsStateWithLifecycle()
    val draftConfig by sessionViewModel.draftConfig.collectAsStateWithLifecycle()
    val permissions by sessionViewModel.permissions.collectAsStateWithLifecycle()
    val cricketFeed by sessionViewModel.cricketFeed.collectAsStateWithLifecycle()
    val footballFeed by sessionViewModel.footballFeed.collectAsStateWithLifecycle()
    val actionStatus by sessionViewModel.actionStatus.collectAsStateWithLifecycle()
    val activationLoading by sessionViewModel.activationLoading.collectAsStateWithLifecycle()
    val activationError by sessionViewModel.activationError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionStatus) {
        val msg = actionStatus ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        sessionViewModel.clearActionStatus()
    }

    val profile = when (val state = profileState) {
        is UiState.Success -> state.data ?: UserProfile(
            userId = currentUserId,
            displayName = displayName,
            email = email
        )
        else -> UserProfile(userId = currentUserId, displayName = displayName, email = email)
    }

    val visualMode = when (profile.themeMode) {
        UiThemeMode.FREE_RED_GLASS -> MembershipVisualMode.FREE_RED_GLASS
        UiThemeMode.PREMIUM_ROYAL_GOLD -> MembershipVisualMode.PREMIUM_ROYAL_GOLD
        UiThemeMode.CORE_FUSION -> MembershipVisualMode.CORE_FUSION
        UiThemeMode.AUTO_TIER -> if (profile.tier == MembershipTier.PREMIUM) {
            MembershipVisualMode.PREMIUM_ROYAL_GOLD
        } else {
            MembershipVisualMode.FREE_RED_GLASS
        }
    }

    NowGlideTheme(visualMode = visualMode) {
        when (val state = profileState) {
            is UiState.Loading -> {
                FuturisticBackdrop {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                FuturisticBackdrop {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassPanel {
                            Text("Session Error", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = Color.LightGray)
                        }
                    }
                }
            }
            is UiState.Success -> {
                val navController = rememberNavController()
                var sportsInitialTab by remember { mutableIntStateOf(0) }
                var inActivationFlow by remember { mutableStateOf(false) }

                if (!profile.onboardingCompleted) {
                    if (inActivationFlow) {
                        PremiumActivationScreen(
                            isLoading = activationLoading,
                            errorMessage = activationError,
                            onActivate = { code ->
                                sessionViewModel.activatePremium(code) {
                                    inActivationFlow = false
                                }
                            },
                            onClearError = { sessionViewModel.clearActivationError() },
                            onBack = { inActivationFlow = false }
                        )
                    } else {
                        MembershipSelectionScreen(
                            onSelectFree = {
                                sessionViewModel.selectFreePlan {}
                            },
                            onSelectPremium = {
                                sessionViewModel.clearActivationError()
                                inActivationFlow = true
                            }
                        )
                    }
                } else {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = navBackStackEntry?.destination?.route ?: NowGlideRoutes.HOME
                    val showChrome = currentRoute !in setOf(NowGlideRoutes.MEMBERSHIP, NowGlideRoutes.ACTIVATION)
                    val tabs = remember {
                        listOf(
                            NavTab(NowGlideRoutes.HOME, "Home", Icons.Filled.Home),
                            NavTab(NowGlideRoutes.STUDIO, "Studio", Icons.Filled.Tune),
                            NavTab(NowGlideRoutes.SPORTS, "Sports", Icons.Filled.SportsScore),
                            NavTab(NowGlideRoutes.QUICK_PANEL, "Panel", Icons.Filled.Widgets),
                            NavTab(NowGlideRoutes.SETTINGS, "Settings", Icons.Filled.Settings)
                        )
                    }
                    val palette = LocalNowGlidePalette.current

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (showChrome && !useRail) {
                                    NavigationBar(
                                        containerColor = Color(0xE6080A12),
                                        contentColor = Color.White
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    navController.navigate(tab.route) {
                                                        popUpTo(NowGlideRoutes.HOME) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                label = { Text(tab.label, maxLines = 1) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = palette.primaryGlow,
                                                    selectedTextColor = palette.primaryGlow,
                                                    indicatorColor = palette.primaryGlow.copy(alpha = 0.18f),
                                                    unselectedIconColor = Color(0xFF8C96B2),
                                                    unselectedTextColor = Color(0xFF8C96B2)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            FuturisticBackdrop(modifier = Modifier.padding(innerPadding)) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (showChrome && useRail) {
                                        NavigationRail(
                                            containerColor = Color(0xE6080A12),
                                            contentColor = Color.White
                                        ) {
                                            tabs.forEach { tab ->
                                                val selected = currentRoute == tab.route
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = {
                                                        navController.navigate(tab.route) {
                                                            popUpTo(NowGlideRoutes.HOME) { saveState = true }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    },
                                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                    label = { Text(tab.label) },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = palette.primaryGlow,
                                                        selectedTextColor = palette.primaryGlow,
                                                        indicatorColor = palette.primaryGlow.copy(alpha = 0.18f)
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    NavHost(
                                        navController = navController,
                                        startDestination = NowGlideRoutes.HOME,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        composable(NowGlideRoutes.HOME) {
                                            HomeDashboardScreen(
                                                profile = profile,
                                                config = draftConfig,
                                                permissions = permissions,
                                                onToggleOverlay = { sessionViewModel.setOverlayEnabled(it) },
                                                onOpenStudio = { navController.navigate(NowGlideRoutes.STUDIO) },
                                                onOpenQuickPanel = { navController.navigate(NowGlideRoutes.QUICK_PANEL) },
                                                onOpenCricket = {
                                                    sportsInitialTab = 0
                                                    navController.navigate(NowGlideRoutes.SPORTS)
                                                },
                                                onOpenFootball = {
                                                    sportsInitialTab = 1
                                                    navController.navigate(NowGlideRoutes.SPORTS)
                                                },
                                                onOpenSettings = { navController.navigate(NowGlideRoutes.SETTINGS) },
                                                onOpenUpgrade = { navController.navigate(NowGlideRoutes.ACTIVATION) },
                                                onTriggerNotificationPreview = {
                                                    sessionViewModel.triggerSampleNotificationPreview()
                                                }
                                            )
                                        }
                                        composable(NowGlideRoutes.STUDIO) {
                                            BackHandler { navController.popBackStack() }
                                            StudioScreen(
                                                config = draftConfig,
                                                tier = profile.tier,
                                                onUpdateConfig = { sessionViewModel.updateDraftConfig(it) },
                                                onApplyPreset = { sessionViewModel.applyPresetTheme(it, profile.tier) },
                                                onApplyAnimationStyle = { sessionViewModel.applyAnimationStyle(it, profile.tier) },
                                                onSaveConfig = { sessionViewModel.saveStudioConfig() },
                                                onResetConfig = { sessionViewModel.resetStudioConfig() },
                                                onRequestUpgrade = { navController.navigate(NowGlideRoutes.ACTIVATION) }
                                            )
                                        }
                                        composable(NowGlideRoutes.SPORTS) {
                                            BackHandler { navController.popBackStack() }
                                            SportsScreen(
                                                initialTab = sportsInitialTab,
                                                cricketFeed = cricketFeed,
                                                footballFeed = footballFeed,
                                                onRefresh = { sessionViewModel.refreshSportsFeeds() },
                                                onPinCricket = { sessionViewModel.pinCricket(it) },
                                                onPinFootball = { sessionViewModel.pinFootball(it) }
                                            )
                                        }
                                        composable(NowGlideRoutes.QUICK_PANEL) {
                                            BackHandler { navController.popBackStack() }
                                            QuickPanelScreen(
                                                permissions = permissions,
                                                systemControlManager = systemControlManager,
                                                onRefreshPermissions = { sessionViewModel.refreshPermissionsAndTelemetry() },
                                                onStartTimer = { sessionViewModel.startTimer(it) },
                                                onStopTimer = { sessionViewModel.stopTimer() },
                                                onToggleStopwatch = { sessionViewModel.toggleStopwatch() },
                                                onResetStopwatch = { sessionViewModel.resetStopwatch() },
                                                onStartMicVisualizer = { sessionViewModel.startMicVisualizer() },
                                                onStopMicVisualizer = { sessionViewModel.stopMicVisualizer() },
                                                onPreviewClipboard = { sessionViewModel.previewClipboardInIsland() },
                                                onTriggerNotificationPreview = {
                                                    sessionViewModel.triggerSampleNotificationPreview()
                                                }
                                            )
                                        }
                                        composable(NowGlideRoutes.SETTINGS) {
                                            BackHandler { navController.popBackStack() }
                                            SettingsScreen(
                                                profile = profile,
                                                config = draftConfig,
                                                permissions = permissions,
                                                systemControlManager = systemControlManager,
                                                onRefreshPermissions = { sessionViewModel.refreshPermissionsAndTelemetry() },
                                                onOpenUpgrade = { navController.navigate(NowGlideRoutes.ACTIVATION) },
                                                onUpdateThemeMode = { sessionViewModel.updateThemeMode(it) },
                                                onUpdateLanguage = { sessionViewModel.updateLanguage(it) },
                                                onUpdateConfig = { sessionViewModel.updateDraftConfig(it) },
                                                onSaveConfig = { sessionViewModel.saveStudioConfig() },
                                                onResetSettings = { sessionViewModel.resetStudioConfig() },
                                                onLogout = onSignOut
                                            )
                                        }
                                        composable(NowGlideRoutes.MEMBERSHIP) {
                                            MembershipSelectionScreen(
                                                onSelectFree = {
                                                    sessionViewModel.selectFreePlan {
                                                        navController.popBackStack()
                                                    }
                                                },
                                                onSelectPremium = {
                                                    sessionViewModel.clearActivationError()
                                                    navController.navigate(NowGlideRoutes.ACTIVATION)
                                                },
                                                canNavigateBack = true,
                                                onBack = { navController.popBackStack() }
                                            )
                                        }
                                        composable(NowGlideRoutes.ACTIVATION) {
                                            PremiumActivationScreen(
                                                isLoading = activationLoading,
                                                errorMessage = activationError,
                                                onActivate = { code ->
                                                    sessionViewModel.activatePremium(code) {
                                                        navController.popBackStack(
                                                            NowGlideRoutes.HOME,
                                                            inclusive = false
                                                        )
                                                    }
                                                },
                                                onClearError = { sessionViewModel.clearActivationError() },
                                                onBack = { navController.popBackStack() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
