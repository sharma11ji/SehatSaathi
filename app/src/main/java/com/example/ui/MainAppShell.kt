package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.stringsFor
import com.example.data.SehatRepository
import com.example.data.UiState
import com.example.features.challenges.ChallengesScreen
import com.example.features.onboarding.OnboardingScreen
import com.example.features.profile.ProfileScreen
import com.example.features.reports.ReportsScreen
import com.example.features.rewards.RewardsScreen
import com.example.features.today.TodayScreen
import com.example.services.PreferencesStore
import com.example.services.reauthenticateWithGoogle
import com.example.services.signOutUser
import com.example.ui.theme.AppTheme
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class NavTab(
    val route: String,
    val label: String,
    val iconSelected: ImageVector,
    val iconUnselected: ImageVector,
)

private const val ROUTE_TODAY = "today"
private const val ROUTE_CHALLENGES = "challenges"
private const val ROUTE_REWARDS = "rewards"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_REPORTS = "reports"

@Composable
fun MainAppShell(
    currentUserId: String,
    displayName: String?,
    fallbackLanguage: AppLanguage,
    darkMode: Boolean,
    prefs: PreferencesStore,
    onLanguageFallbackChanged: (AppLanguage) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SehatViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing from CreationExtras" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SehatViewModel(SehatRepository(db), currentUserId, displayName, prefs, app)
            }
        },
    )

    // Auto-refresh active day on resume AND every minute while open past midnight
    LifecycleResumeEffect(Unit) {
        viewModel.refreshCurrentDay()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            viewModel.refreshCurrentDay()
        }
    }

    val activeDayKey by viewModel.activeDayKey.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val coinPopEvent by viewModel.coinPopEvent.collectAsStateWithLifecycle()
    val lastCoinDelta by viewModel.lastCoinDelta.collectAsStateWithLifecycle()
    val confettiTrigger by viewModel.confettiTrigger.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val activeLanguage = profile?.language?.let { AppLanguage.fromCode(it) } ?: fallbackLanguage
    val strings = stringsFor(activeLanguage)

    if (profile != null && !profile.onboardingDone) {
        OnboardingScreen(
            initialName = profile.name,
            initialLanguage = activeLanguage,
            isBusy = busyAction,
            onLanguagePreview = { onLanguageFallbackChanged(it) },
            onComplete = { name, age, goal, langCode, skipped ->
                viewModel.completeOnboarding(name, age, goal, langCode, skipped)
            },
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TODAY
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val tabs = remember(strings) {
        listOf(
            NavTab(ROUTE_TODAY, strings.navToday, Icons.Rounded.Home, Icons.Outlined.Home),
            NavTab(ROUTE_CHALLENGES, strings.navChallenges, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
            NavTab(ROUTE_REWARDS, strings.navRewards, Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard),
            NavTab(ROUTE_PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person),
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && currentRoute != ROUTE_REPORTS) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(if (selected) tab.iconSelected else tab.iconUnselected, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AppTheme.colors.tealText,
                                    selectedTextColor = AppTheme.colors.tealText,
                                    indicatorColor = AppTheme.colors.tealTint,
                                    unselectedIconColor = AppTheme.colors.textSecondary,
                                    unselectedTextColor = AppTheme.colors.textSecondary,
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail && currentRoute != ROUTE_REPORTS) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = { Icon(if (selected) tab.iconSelected else tab.iconUnselected, contentDescription = tab.label) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AppTheme.colors.tealText,
                                    selectedTextColor = AppTheme.colors.tealText,
                                    indicatorColor = AppTheme.colors.tealTint,
                                    unselectedIconColor = AppTheme.colors.textSecondary,
                                    unselectedTextColor = AppTheme.colors.textSecondary,
                                ),
                            )
                        }
                    }
                }

                NavHost(navController = navController, startDestination = ROUTE_TODAY, modifier = Modifier.weight(1f)) {
                    composable(ROUTE_TODAY) {
                        TodayScreen(
                            activeDayKey = activeDayKey,
                            profileState = profileState,
                            logsState = logsState,
                            strings = strings,
                            isRefreshing = isRefreshing,
                            confettiTrigger = confettiTrigger,
                            coinPopEvent = coinPopEvent,
                            lastCoinDelta = lastCoinDelta,
                            onRefresh = { viewModel.triggerRefresh() },
                            onAddWater = { viewModel.addWaterGlass() },
                            onUndoWater = { viewModel.undoWaterGlass() },
                            onUpdateSteps = { viewModel.updateSteps(it) },
                            onUpdateSleep = { viewModel.updateSleep(it) },
                            onToggleMedicine = { viewModel.toggleMedicine() },
                            onAddStretch = { viewModel.addStretchMinutes(it) },
                            onRetry = { viewModel.triggerRefresh() },
                        )
                    }
                    composable(ROUTE_CHALLENGES) {
                        ChallengesScreen(
                            activeDayKey = activeDayKey,
                            currentUserId = currentUserId,
                            familyState = familyState,
                            leaderboardState = leaderboardState,
                            strings = strings,
                            isBusy = busyAction,
                            onCreateFamily = { viewModel.createFamilyGroup(it) },
                            onJoinFamily = { viewModel.joinFamilyGroup(it) },
                            onLeaveFamily = { viewModel.leaveFamilyGroup() },
                            onRetry = { viewModel.triggerRefresh() },
                        )
                    }
                    composable(ROUTE_REWARDS) {
                        RewardsScreen(
                            profileState = profileState,
                            strings = strings,
                            language = activeLanguage,
                            confettiTrigger = confettiTrigger,
                            onSelectPreset = { viewModel.selectAvatarPreset(it) },
                            onPurchaseOrEquip = { item -> viewModel.purchaseOrEquipItem(item, strings.notEnoughCoins) },
                        )
                    }
                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            profileState = profileState,
                            strings = strings,
                            language = activeLanguage,
                            darkMode = darkMode,
                            isBusy = busyAction,
                            onOpenReports = { navController.navigate(ROUTE_REPORTS) },
                            onEditProfile = { name, phone, avatarId -> viewModel.updateProfileDetails(name, phone, avatarId) },
                            onMedicineToggle = { viewModel.setMedicineEnabled(it) },
                            onLanguageChanged = { lang ->
                                onLanguageFallbackChanged(lang)
                                viewModel.updateLanguage(lang.code)
                            },
                            onDarkModeChanged = { viewModel.setDarkMode(it) },
                            onUpdateReminders = { enabled, waterHrs, medTimes, sleep ->
                                viewModel.updateReminders(enabled, waterHrs, medTimes, sleep)
                            },
                            onLogout = { signOutUser(credentialManager, scope) },
                            onDeleteAccount = {
                                reauthenticateWithGoogle(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSuccess = {
                                        viewModel.deleteAccountAfterReauth {
                                            signOutUser(credentialManager, scope)
                                        }
                                    },
                                    onFailure = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            },
                        )
                    }
                    composable(ROUTE_REPORTS) {
                        ReportsScreen(
                            activeDayKey = activeDayKey,
                            medicineOn = profile?.medicineOn ?: true,
                            logsState = logsState,
                            strings = strings,
                            onBack = { navController.popBackStack() },
                            onRetry = { viewModel.triggerRefresh() },
                        )
                    }
                }
            }
        }
    }
}
