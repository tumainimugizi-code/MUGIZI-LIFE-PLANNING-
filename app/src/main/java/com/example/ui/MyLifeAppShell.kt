package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.preferences.ThemeMode
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.*

private enum class MainDest(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    PLAN(Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_plan"),
    FINANCE(Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_finance"),
    LIFE(Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_life"),
    AI(Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyLifeAppShell(
    viewModel: LifeViewModel,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val families by viewModel.families.collectAsStateWithLifecycle()
    val familyMembers by viewModel.familyMembers.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val healthLogs by viewModel.healthLogs.collectAsStateWithLifecycle()
    val businessEntries by viewModel.businessEntries.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val cloudStatus by viewModel.cloudStatus.collectAsStateWithLifecycle()
    val isInitialLoading by viewModel.isInitialLoading.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val effectiveName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: userDisplayName
    val effectiveEmail = userProfile?.email?.takeIf { it.isNotBlank() } ?: userEmail
    val strings = remember(prefs.languageCode) { AppStrings(isSwahili = prefs.languageCode == "sw") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        viewModel.clearStatusMessage()
    }

    var currentDest by remember { mutableStateOf(MainDest.HOME) }
    var planSubTab by remember { mutableIntStateOf(0) }
    var lifeSubTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    if (currentDest != MainDest.HOME) {
        BackHandler { currentDest = MainDest.HOME }
    }

    val navLabels = mapOf(
        MainDest.HOME to strings.navHome,
        MainDest.PLAN to strings.navPlan,
        MainDest.FINANCE to strings.navFinance,
        MainDest.LIFE to strings.navLife,
        MainDest.AI to strings.navAi
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        actions = {
                            TextButton(
                                onClick = { viewModel.toggleLanguage() },
                                modifier = Modifier.testTag("top_lang_toggle")
                            ) {
                                Text(
                                    text = if (prefs.languageCode == "sw") "SW / EN" else "EN / SW",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    val nextTheme = when (prefs.themeMode) {
                                        ThemeMode.DARK -> ThemeMode.LIGHT
                                        ThemeMode.LIGHT -> ThemeMode.DARK
                                        ThemeMode.SYSTEM -> ThemeMode.DARK
                                    }
                                    viewModel.setThemeMode(nextTheme)
                                },
                                modifier = Modifier.testTag("top_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (prefs.themeMode == ThemeMode.DARK) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = strings.themeMode
                                )
                            }
                            IconButton(
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("top_settings_btn")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                    if (isSaving) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .testTag("sync_saving_indicator")
                        )
                    }
                    syncError?.let { errorMsg ->
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("sync_error_banner"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = strings.syncErrorTitle,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = errorMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearSyncError() },
                                    modifier = Modifier.testTag("dismiss_sync_error_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.dismiss,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MainDest.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = navLabels[dest]
                                    )
                                },
                                label = {
                                    Text(
                                        text = navLabels[dest].orEmpty(),
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(Modifier.height(12.dp))
                        MainDest.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDest = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = navLabels[dest]
                                    )
                                },
                                label = { Text(navLabels[dest].orEmpty(), maxLines = 1) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (currentDest) {
                        MainDest.HOME -> DashboardScreen(
                            strings = strings,
                            memberName = effectiveName,
                            isLoading = isInitialLoading,
                            goals = goals,
                            tasks = tasks,
                            reminders = reminders,
                            transactions = transactions,
                            healthLogs = healthLogs,
                            onToggleTask = { viewModel.toggleTask(it) },
                            onNavigatePlanTab = { tab ->
                                planSubTab = tab
                                currentDest = MainDest.PLAN
                            },
                            onNavigateFinance = { currentDest = MainDest.FINANCE },
                            onNavigateLifeTab = { tab ->
                                lifeSubTab = tab
                                currentDest = MainDest.LIFE
                            },
                            onNavigateAi = { currentDest = MainDest.AI }
                        )
                        MainDest.PLAN -> PlannerHubScreen(
                            strings = strings,
                            selectedTab = planSubTab,
                            onSelectTab = { planSubTab = it },
                            tasks = tasks,
                            goals = goals,
                            reminders = reminders,
                            soundEnabled = prefs.soundEnabled,
                            onAddTask = { t, p, d, date, time, rec, cat -> viewModel.addTask(t, p, d, date, time, rec, cat) },
                            onToggleTask = { viewModel.toggleTask(it) },
                            onDeleteTask = { viewModel.deleteTask(it) },
                            onSaveGoal = { ex, t, c, d, pr, n -> viewModel.saveGoal(ex, t, c, d, pr, n) },
                            onToggleGoal = { viewModel.toggleGoalComplete(it) },
                            onDeleteGoal = { viewModel.deleteGoal(it) },
                            onAddReminder = { t, m, date, h, min, rep, s -> viewModel.addReminder(t, m, date, h, min, rep, s) },
                            onToggleReminder = { viewModel.toggleReminder(it) },
                            onDeleteReminder = { viewModel.deleteReminder(it) },
                            onToggleSoundPref = { viewModel.setSoundEnabled(it) },
                            onTestReminder = { viewModel.triggerTestReminder(strings.isSwahili) }
                        )
                        MainDest.FINANCE -> FinanceScreen(
                            strings = strings,
                            transactions = transactions,
                            budgets = budgets,
                            onAddTransaction = { type, cat, title, amt, notes -> viewModel.addTransaction(type, cat, title, amt, notes) },
                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                            onAddBudget = { cat, lim -> viewModel.addBudget(cat, lim) },
                            onDeleteBudget = { viewModel.deleteBudget(it) }
                        )
                        MainDest.LIFE -> LifeHubScreen(
                            strings = strings,
                            selectedTab = lifeSubTab,
                            onSelectTab = { lifeSubTab = it },
                            userDisplayName = effectiveName,
                            userEmail = effectiveEmail,
                            goals = goals,
                            tasks = tasks,
                            transactions = transactions,
                            healthLogs = healthLogs,
                            businessEntries = businessEntries,
                            projects = projects,
                            families = families,
                            familyMembers = familyMembers,
                            onUpdateTodayHealth = { w, m, e, s, mo -> viewModel.updateTodayHealth(w, m, e, s, mo) },
                            onAddBusinessEntry = { i, t, q, a, n -> viewModel.addBusinessEntry(i, t, q, a, n) },
                            onDeleteBusinessEntry = { viewModel.deleteBusinessEntry(it) },
                            onSaveProject = { ex, n, t, loc, b, s, p, ms -> viewModel.saveProject(ex, n, t, loc, b, s, p, ms) },
                            onDeleteProject = { viewModel.deleteProject(it) },
                            onCreateFamilyGroup = { name -> viewModel.createFamilyGroup(name) }
                        )
                        MainDest.AI -> AiAssistantScreen(
                            strings = strings,
                            messages = aiMessages,
                            aiState = aiState,
                            onSendPrompt = { viewModel.sendAiPrompt(it) },
                            onClearChat = { viewModel.clearAiChat() },
                            onDismissError = { viewModel.dismissAiError() }
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            strings = strings,
            userDisplayName = effectiveName,
            userEmail = effectiveEmail,
            userUid = viewModel.userUid,
            databaseId = viewModel.firestoreDatabaseId,
            cloudStatus = cloudStatus,
            currentLang = prefs.languageCode,
            currentTheme = prefs.themeMode,
            soundEnabled = prefs.soundEnabled,
            onSetLang = { viewModel.setLanguage(it) },
            onSetTheme = { viewModel.setThemeMode(it) },
            onSetSound = { viewModel.setSoundEnabled(it) },
            onVerifyCloudSync = { viewModel.verifyCloudSync() },
            onSignOut = onSignOut,
            onDismiss = { showSettings = false }
        )
    }
}
