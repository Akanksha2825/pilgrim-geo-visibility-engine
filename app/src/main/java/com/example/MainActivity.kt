package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.GeoRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.CompetitorsScreen
import com.example.ui.screens.ContentStudioScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.QuestionsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.theme.Navy900
import com.example.ui.theme.PilgrimGeoTheme
import com.example.ui.theme.Sky400
import com.example.ui.theme.Slate400
import com.example.ui.viewmodel.GeoDashboardData
import com.example.ui.viewmodel.GeoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class GeoTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    RESEARCH("research", "Research", Icons.Filled.Analytics, Icons.Outlined.Analytics),
    QUESTIONS("questions", "Questions", Icons.Filled.HelpOutline, Icons.Outlined.HelpOutline),
    COMPETITORS("competitors", "Compare", Icons.Filled.CompareArrows, Icons.Outlined.CompareArrows),
    STUDIO("content_studio", "Studio", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    REPORTS("reports", "Reports", Icons.Filled.Description, Icons.Outlined.Description)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            PilgrimGeoTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedGeoShell(
                currentUserId = uid,
                userEmail = currentUser?.email.orEmpty()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedGeoShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val vm: GeoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                GeoViewModel(
                    currentUserId = currentUserId,
                    repository = GeoRepository(context.applicationContext)
                )
            }
        }
    )

    val dataState by vm.dataState.collectAsStateWithLifecycle()
    val selectedRunId by vm.selectedRunId.collectAsStateWithLifecycle()
    val pipelineState by vm.pipelineState.collectAsStateWithLifecycle()
    val draftGenerating by vm.draftGenerating.collectAsStateWithLifecycle()
    val healthStatus by vm.healthStatus.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: GeoTab.DASHBOARD.route

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Pilgrim GEO",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = userEmail.ifBlank { "Visibility Engine" },
                                style = MaterialTheme.typography.labelSmall,
                                color = Sky400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                signOut(credentialManager, scope)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = "Sign out",
                                tint = Slate400,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Navy900,
                        titleContentColor = Color.White
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        GeoTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(GeoTab.DASHBOARD.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                    NavigationRail(containerColor = Navy900) {
                        Spacer(modifier = Modifier.height(8.dp))
                        GeoTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(GeoTab.DASHBOARD.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) Sky400 else Slate400
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        color = if (selected) Color.White else Slate400,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = dataState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Syncing Firestore workspace...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Workspace error: ${state.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        is UiState.Success -> {
                            val data: GeoDashboardData = state.data
                            val activeRun = data.runs.firstOrNull { it.id == selectedRunId }
                                ?: data.runs.firstOrNull()
                            val activeBrand = activeRun?.let { r -> data.brands.firstOrNull { it.runId == r.id } }
                            val activeComps = activeRun?.let { r -> data.competitors.filter { it.runId == r.id } }.orEmpty()
                            val activeQuestions = activeRun?.let { r -> data.questions.filter { it.runId == r.id } }.orEmpty()
                            val activeSignals = activeRun?.let { r -> data.signals.filter { it.runId == r.id } }.orEmpty()
                            val activeObs = activeRun?.let { r -> data.observations.filter { it.runId == r.id } }.orEmpty()
                            val activeDrafts = activeRun?.let { r -> data.drafts.filter { it.runId == r.id } }.orEmpty()

                            NavHost(
                                navController = navController,
                                startDestination = GeoTab.DASHBOARD.route,
                                modifier = Modifier.widthIn(max = 960.dp).fillMaxSize()
                            ) {
                                composable(GeoTab.DASHBOARD.route) {
                                    DashboardScreen(
                                        data = data,
                                        selectedRunId = activeRun?.id,
                                        healthStatus = healthStatus,
                                        isBusy = pipelineState.running,
                                        onSelectRun = { vm.selectRun(it) },
                                        onStartNewResearch = {
                                            navController.navigate(GeoTab.RESEARCH.route) {
                                                launchSingleTop = true
                                            }
                                        },
                                        onLoadSampleData = { vm.loadSampleDemo() },
                                        onRunHealthCheck = { vm.runHealthChecks() }
                                    )
                                }
                                composable(GeoTab.RESEARCH.route) {
                                    ResearchScreen(
                                        runs = data.runs,
                                        selectedRunId = activeRun?.id,
                                        pipelineState = pipelineState,
                                        onRunResearch = { req ->
                                            vm.runBrandResearch(req) {
                                                navController.navigate(GeoTab.DASHBOARD.route) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onLoadSampleData = { vm.loadSampleDemo() },
                                        onSelectRun = { vm.selectRun(it) },
                                        onDeleteRun = { vm.deleteRun(it) },
                                        onClearError = { vm.clearPipelineError() }
                                    )
                                }
                                composable(GeoTab.QUESTIONS.route) {
                                    QuestionsScreen(
                                        activeRun = activeRun,
                                        questions = activeQuestions,
                                        onAddQuestion = { run, text, intent, topic, status ->
                                            vm.addQuestion(run, text, intent, topic, status)
                                        },
                                        onUpdateQuestion = { id, text, intent, topic, status, summary ->
                                            vm.updateQuestion(id, text, intent, topic, status, summary)
                                        },
                                        onDeleteQuestion = { vm.deleteQuestion(it) },
                                        onNotify = { vm.showMessage(it) }
                                    )
                                }
                                composable(GeoTab.COMPETITORS.route) {
                                    CompetitorsScreen(
                                        activeRun = activeRun,
                                        brand = activeBrand,
                                        competitors = activeComps,
                                        signals = activeSignals,
                                        observations = activeObs
                                    )
                                }
                                composable(GeoTab.STUDIO.route) {
                                    ContentStudioScreen(
                                        activeRun = activeRun,
                                        signals = activeSignals,
                                        drafts = activeDrafts,
                                        isGenerating = draftGenerating,
                                        onGenerateDrafts = { run, sigs ->
                                            vm.generateDraftsForRun(run, sigs)
                                        },
                                        onNotify = { vm.showMessage(it) }
                                    )
                                }
                                composable(GeoTab.REPORTS.route) {
                                    ReportsScreen(
                                        activeRun = activeRun,
                                        brands = activeBrand?.let { listOf(it) }.orEmpty(),
                                        competitors = activeComps,
                                        questions = activeQuestions,
                                        signals = activeSignals,
                                        drafts = activeDrafts,
                                        onNotify = { vm.showMessage(it) }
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
