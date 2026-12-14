package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AllergyRepository
import com.example.data.ReminderPreferences
import com.example.model.AllergyLog
import com.example.model.UiState
import com.example.notifications.DailyReminderScheduler
import com.example.ui.AllergyViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.EditorialBottomDock
import com.example.ui.components.EditorialNavTab
import com.example.ui.components.QuickAddDarkDialog
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MonthlySummaryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayCheckInScreen
import com.example.ui.theme.AlerDiaTheme
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_TODAY = "today"
private const val ROUTE_SUMMARY = "summary"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_SETTINGS = "settings"

private val editorialTabs = listOf(
    EditorialNavTab(
        route = ROUTE_TODAY,
        label = "Hoy",
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_today"
    ),
    EditorialNavTab(
        route = ROUTE_SUMMARY,
        label = "Resumen",
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart,
        testTag = "nav_summary"
    ),
    EditorialNavTab(
        route = ROUTE_HISTORY,
        label = "Historial",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    EditorialNavTab(
        route = ROUTE_SETTINGS,
        label = "Ajustes",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.PersonOutline,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {
    private var openTodayTrigger by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DailyReminderScheduler.ensureNotificationChannel(this)
        if (intent?.getBooleanExtra("open_today_checkin", false) == true) {
            openTodayTrigger++
        }

        setContent {
            AlerDiaTheme {
                AppContent(openTodayTrigger = openTodayTrigger)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_today_checkin", false)) {
            openTodayTrigger++
        }
    }
}

@Composable
fun AppContent(openTodayTrigger: Int) {
    val context = LocalContext.current
    val isFirebaseInitialized = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty()
    }
    if (!isFirebaseInitialized) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Falta el archivo app/google-services.json en esta compilación. Añádelo al repositorio o como secreto GOOGLE_SERVICES_JSON en GitHub Actions para activar el inicio de sesión y la nube.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAllergyApp(
                currentUserId = uid,
                defaultDisplayName = user.displayName ?: "",
                userEmail = user.email,
                openTodayTrigger = openTodayTrigger
            )
        }
    }
}

@Composable
private fun AuthenticatedAllergyApp(
    currentUserId: String,
    defaultDisplayName: String,
    userEmail: String?,
    openTodayTrigger: Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: AllergyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AllergyViewModel(
                    repository = AllergyRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName,
                    reminderPreferences = ReminderPreferences(app)
                )
            }
        }
    )

    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val selectedMonthKey by viewModel.selectedMonthKey.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var showQuickAddDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openTodayTrigger) {
        if (openTodayTrigger > 0) {
            viewModel.selectDateKey(DateUtils.todayDateKey())
            navController.navigate(ROUTE_TODAY) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val allLogs: List<AllergyLog> = when (val s = logsState) {
        is UiState.Success -> s.data
        else -> emptyList()
    }
    val profile = (profileState as? UiState.Success)?.data

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (!useNavRail) 76.dp else 0.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            editorialTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (logsState is UiState.Error) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = (logsState as UiState.Error).message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        if (logsState is UiState.Loading && profileState is UiState.Loading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else {
                            NavHost(
                                navController = navController,
                                startDestination = ROUTE_TODAY,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(ROUTE_TODAY) {
                                    val existingLog = remember(allLogs, selectedDateKey) {
                                        allLogs.firstOrNull { it.dateKey == selectedDateKey }
                                    }
                                    TodayCheckInScreen(
                                        selectedDateKey = selectedDateKey,
                                        existingLog = existingLog,
                                        allLogs = allLogs,
                                        profile = profile,
                                        isSaving = isSaving,
                                        onSelectDate = { dateKey -> viewModel.selectDateKey(dateKey) },
                                        onShiftDate = { delta -> viewModel.shiftSelectedDate(delta) },
                                        onSelectToday = { viewModel.selectDateKey(DateUtils.todayDateKey()) },
                                        onOpenSummaryTab = { navigateToTab(ROUTE_SUMMARY) },
                                        onSaveLog = { dateKey, sev, tookMed, meds, medNotes, symptoms, triggers, notes ->
                                            viewModel.saveDailyLog(
                                                dateKey = dateKey,
                                                severityLevel = sev,
                                                tookMedication = tookMed,
                                                medications = meds,
                                                medicationNotes = medNotes,
                                                symptoms = symptoms,
                                                triggers = triggers,
                                                notes = notes
                                            ) { result ->
                                                scope.launch {
                                                    if (result.isSuccess) {
                                                        snackbarHostState.showSnackbar("Registro guardado correctamente.")
                                                    } else {
                                                        snackbarHostState.showSnackbar(
                                                            "No se pudo guardar: ${result.exceptionOrNull()?.localizedMessage ?: "error de red"}"
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onReminderPermissionGranted = { hour, minute ->
                                            viewModel.syncReminderLocally(
                                                appContext = context.applicationContext,
                                                enabled = true,
                                                hour = hour,
                                                minute = minute
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Recordatorio diario activado a las ${DateUtils.formatTime(hour, minute)}."
                                                )
                                            }
                                        }
                                    )
                                }

                                composable(ROUTE_SUMMARY) {
                                    MonthlySummaryScreen(
                                        selectedMonthKey = selectedMonthKey,
                                        allLogs = allLogs,
                                        profile = profile,
                                        onShiftMonth = { delta -> viewModel.shiftSelectedMonth(delta) },
                                        onEditDate = { dateKey ->
                                            viewModel.selectDateKey(dateKey)
                                            navigateToTab(ROUTE_TODAY)
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }

                                composable(ROUTE_HISTORY) {
                                    HistoryScreen(
                                        allLogs = allLogs,
                                        profile = profile,
                                        onEditDate = { dateKey ->
                                            viewModel.selectDateKey(dateKey)
                                            navigateToTab(ROUTE_TODAY)
                                        },
                                        onDeleteLog = { dateKey ->
                                            viewModel.deleteDailyLog(dateKey) { result ->
                                                scope.launch {
                                                    if (result.isSuccess) {
                                                        snackbarHostState.showSnackbar("Registro eliminado.")
                                                    } else {
                                                        snackbarHostState.showSnackbar("No se pudo eliminar el registro.")
                                                    }
                                                }
                                            }
                                        },
                                        onGoToToday = {
                                            viewModel.selectDateKey(DateUtils.todayDateKey())
                                            navigateToTab(ROUTE_TODAY)
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }

                                composable(ROUTE_SETTINGS) {
                                    SettingsScreen(
                                        profile = profile,
                                        userEmail = userEmail,
                                        isSaving = isSaving,
                                        onSaveProfileAndReminder = { name, allergies, allergist, meds, enabled, hour, minute ->
                                            viewModel.saveProfileAndReminder(
                                                appContext = context.applicationContext,
                                                patientName = name,
                                                knownAllergies = allergies,
                                                allergistName = allergist,
                                                regularMedications = meds,
                                                reminderEnabled = enabled,
                                                reminderHour = hour,
                                                reminderMinute = minute
                                            ) { result ->
                                                scope.launch {
                                                    if (result.isSuccess) {
                                                        snackbarHostState.showSnackbar("Perfil y recordatorio guardados.")
                                                    } else {
                                                        snackbarHostState.showSnackbar("Error al guardar ajustes.")
                                                    }
                                                }
                                            }
                                        },
                                        onSignOut = {
                                            signOut(
                                                credentialManager = credentialManager,
                                                scope = scope
                                            )
                                        },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!useNavRail) {
                    EditorialBottomDock(
                        tabs = editorialTabs,
                        currentRoute = currentRoute,
                        onTabClick = { navigateToTab(it) },
                        onCenterAddClick = { showQuickAddDialog = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets(0))
                    )
                }
            }
        }
    }

    if (showQuickAddDialog) {
        QuickAddDarkDialog(
            onDismiss = { showQuickAddDialog = false },
            onLogToday = {
                showQuickAddDialog = false
                viewModel.selectDateKey(DateUtils.todayDateKey())
                navigateToTab(ROUTE_TODAY)
            },
            onLogYesterday = {
                showQuickAddDialog = false
                viewModel.selectDateKey(DateUtils.shiftDate(DateUtils.todayDateKey(), -1))
                navigateToTab(ROUTE_TODAY)
            },
            onViewMonthlySummary = {
                showQuickAddDialog = false
                navigateToTab(ROUTE_SUMMARY)
            },
            onOpenSettingsReminder = {
                showQuickAddDialog = false
                navigateToTab(ROUTE_SETTINGS)
            }
        )
    }
}
