package com.example

import android.content.Intent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import com.example.ui.icons.filled.AutoAwesome
import com.example.ui.icons.filled.Code
import com.example.ui.icons.filled.Folder
import com.example.ui.icons.filled.LibraryBooks
import com.example.ui.icons.filled.SystemUpdate
import com.example.ui.icons.outlined.AutoAwesome
import com.example.ui.icons.outlined.Code
import com.example.ui.icons.outlined.Folder
import com.example.ui.icons.outlined.LibraryBooks
import com.example.ui.icons.outlined.SystemUpdate
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import com.example.ui.components.StudioSideDrawerContent
import com.example.ui.screens.DatabaseBrowserPanel
import com.example.ui.screens.WorkspacePreviewPanel
import com.example.data.model.GeminiModelSpec
import com.example.data.repository.StarterCatalog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PreferencesStore
import com.example.core.ProjectIsolationStore
import com.example.core.RepoWorkspaceTarget
import com.example.core.SecureTokenStore
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.model.ProjectFile
import com.example.data.model.UiDataState
import com.example.data.model.UpdaterStatus
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GitHubRepository
import com.example.data.remote.UpdaterRepository
import com.example.data.repository.StudioRepository
import com.example.data.repository.ThemePackSpec
import com.example.ui.components.ConnectingExperienceOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuildScreen
import com.example.ui.screens.GitHubScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.PromptsScreen
import com.example.ui.screens.UpdaterScreen
import com.example.ui.state.StudioTab
import com.example.ui.theme.StudioMobileTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.GitHubViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.example.core.BackgroundUpdateScheduler
import com.example.core.CrashGuard
import com.example.core.UpdateNotificationHelper
import com.example.ui.components.BuildGameStatus
import com.example.ui.components.BuildWaitMiniGameSheet
import com.example.ui.components.ChangelogStore
import com.example.ui.components.ShareAppSheet
import com.example.ui.components.SwitchAllReposSheet
import com.example.ui.components.UpdateAvailablePopupDialog
import com.example.ui.components.WhatsNewChangelogSheet
import com.example.ui.viewmodel.UpdaterViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var openUpdatesSignal by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Capture unexpected crashes locally so diagnostics can be sent to the owner for the next fix
        CrashGuard.install(this)

        // REQUIRED: Configure App Check with launch intent before setContent, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
        BackgroundUpdateScheduler.schedulePeriodicCheck(this)
        openUpdatesSignal = intent?.getBooleanExtra("open_updates_tab", false) == true
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
            val themeMode by prefsStore.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)

            StudioMobileTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    StudioRoot(
                        prefsStore = prefsStore,
                        themeMode = themeMode,
                        openUpdatesFromIntent = openUpdatesSignal,
                        onMoveToBackground = { moveTaskToBack(true) },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_updates_tab", false)) {
            openUpdatesSignal = true
        }
    }
}

private enum class RootStage { CONNECTING, AUTH, SHELL }

private val NAV_TABS = listOf(
    StudioTab.BUILD,
    StudioTab.PROJECTS,
    StudioTab.PROMPTS,
    StudioTab.GITHUB,
)

@Composable
private fun StudioRoot(
    prefsStore: PreferencesStore,
    themeMode: ThemeMode,
    openUpdatesFromIntent: Boolean = false,
    onMoveToBackground: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isBootstrapping by remember { mutableStateOf(true) }
    var isHandingOff by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    scope.launch {
                        isHandingOff = true
                        delay(800L)
                        isHandingOff = false
                    }
                    isBootstrapping = false
                },
                onUnauthenticated = {
                    isBootstrapping = false
                },
            )
        } else {
            // Brief polished connecting reveal when launching straight into an active session
            delay(950L)
            isBootstrapping = false
        }
    }

    val stage = when {
        isBootstrapping || isHandingOff -> RootStage.CONNECTING
        currentUser == null -> RootStage.AUTH
        else -> RootStage.SHELL
    }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            (fadeIn(tween(340)) + scaleIn(initialScale = 0.97f, animationSpec = tween(340)))
                .togetherWith(fadeOut(tween(240)))
        },
        label = "root_stage_transition",
    ) { targetStage ->
        when (targetStage) {
            RootStage.CONNECTING -> ConnectingExperienceOverlay(
                title = if (isHandingOff) "Workspace Ready" else "Connecting Studio",
                subtitle = if (isHandingOff) {
                    "Opening your cloud projects, blueprints & GitHub links"
                } else {
                    "Syncing your AI workspace, cloud projects & GitHub"
                },
            )
            RootStage.AUTH -> AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    scope.launch {
                        isHandingOff = true
                        delay(900L)
                        isHandingOff = false
                    }
                },
            )
            RootStage.SHELL -> {
                val signedInUser = currentUser
                if (signedInUser != null) {
                    key(signedInUser.uid) {
                        StudioShell(
                            user = signedInUser,
                            prefsStore = prefsStore,
                            themeMode = themeMode,
                            openUpdatesFromIntent = openUpdatesFromIntent,
                            onMoveToBackground = onMoveToBackground,
                            onSignOut = {
                                signOutUser(credentialManager, scope) {
                                    currentUser = null
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioShell(
    user: FirebaseUser,
    prefsStore: PreferencesStore,
    themeMode: ThemeMode,
    openUpdatesFromIntent: Boolean = false,
    onMoveToBackground: () -> Unit = {},
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appContext = context.applicationContext

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_${user.uid}",
        factory = viewModelFactory {
            initializer {
                StudioViewModel(
                    repository = StudioRepository(appContext),
                    geminiRepository = GeminiRepository(),
                    preferencesStore = prefsStore,
                    userId = user.uid,
                    isolationStore = ProjectIsolationStore(appContext),
                )
            }
        },
    )

    val gitHubViewModel: GitHubViewModel = viewModel(
        key = "github_${user.uid}",
        factory = viewModelFactory {
            initializer {
                GitHubViewModel(
                    userId = user.uid,
                    tokenStore = SecureTokenStore(appContext),
                    gitHubRepository = GitHubRepository(),
                    studioRepository = StudioRepository(appContext),
                )
            }
        },
    )

    val updaterViewModel: UpdaterViewModel = viewModel(
        key = "updater_${user.uid}",
        factory = viewModelFactory {
            initializer {
                UpdaterViewModel(
                    userId = user.uid,
                    tokenStore = SecureTokenStore(appContext),
                    preferencesStore = prefsStore,
                    updaterRepository = UpdaterRepository(),
                    gitHubRepository = GitHubRepository(),
                )
            }
        },
    )

    val buildState by studioViewModel.buildState.collectAsStateWithLifecycle()
    val projectsState by studioViewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by studioViewModel.selectedProjectId.collectAsStateWithLifecycle()
    val isolationConfigs by studioViewModel.isolationConfigs.collectAsStateWithLifecycle()
    val projectFilesState by studioViewModel.projectFilesState.collectAsStateWithLifecycle()
    val sessionsState by studioViewModel.sessionsState.collectAsStateWithLifecycle()
    val templatesState by studioViewModel.templatesState.collectAsStateWithLifecycle()
    val gitHubState by gitHubViewModel.uiState.collectAsStateWithLifecycle()
    val updaterState by updaterViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(gitHubState.isConnected, gitHubState.selectedRepo, gitHubState.selectedBranch) {
        studioViewModel.setRepoWorkspaceProvider {
            val token = gitHubViewModel.getActiveTokenForProfile()
            val repo = gitHubViewModel.uiState.value.selectedRepo
            val branch = gitHubViewModel.uiState.value.selectedBranch
            if (!token.isNullOrBlank() && repo != null) {
                RepoWorkspaceTarget(token = token, repo = repo, branch = branch)
            } else {
                null
            }
        }
        studioViewModel.setOnApkBuildDispatched {
            val repoFullName = gitHubViewModel.uiState.value.selectedRepo?.fullName
            updaterViewModel.checkForUpdates(repoOverride = repoFullName)
        }
    }

    val projects = (projectsState as? UiDataState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiDataState.Success)?.data.orEmpty()
    val hasUpdateBadge = updaterState.status is UpdaterStatus.UpdateAvailable ||
        updaterState.status is UpdaterStatus.ReadyToInstall

    var activeTab by remember { mutableStateOf(if (openUpdatesFromIntent) StudioTab.UPDATES else StudioTab.BUILD) }
    LaunchedEffect(openUpdatesFromIntent) {
        if (openUpdatesFromIntent) {
            activeTab = StudioTab.UPDATES
        }
    }
    var workspacePane by remember { mutableIntStateOf(0) } // 0=Chat, 1=Preview, 2=Database
    var historySignal by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var gitHubInitialSubTab by remember { mutableIntStateOf(0) }
    var promptsInitialSubTab by remember { mutableIntStateOf(0) }
    var updatesInitialSubTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var showArcadeDialog by remember { mutableStateOf(false) }
    var showShareAppSheet by remember { mutableStateOf(false) }
    var showSwitchAllReposSheet by remember { mutableStateOf(false) }
    val hasCrashReport = remember(context, showSettings) {
        CrashGuard.getLatestCrash(context) != null
    }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }
    var notifiedUpdateTag by remember { mutableStateOf<String?>(null) }
    val changelogStore = remember(appContext) { ChangelogStore(appContext) }
    var showWhatsNewAfterInstall by remember {
        mutableStateOf(!openUpdatesFromIntent && changelogStore.hasUnseenLatest())
    }

    val activeDrawerKey = when {
        activeTab == StudioTab.GITHUB -> "github"
        activeTab == StudioTab.PROMPTS -> "prompts"
        activeTab == StudioTab.UPDATES -> "updates"
        activeTab == StudioTab.PROJECTS -> "projects"
        workspacePane == 1 -> "preview"
        workspacePane == 2 -> "database"
        buildState.selectedModel.isImageModel -> "images"
        else -> "chat"
    }

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    LaunchedEffect(activeTab, showSettings) {
        val screenLabel = if (showSettings) "Profile & Connections" else activeTab.label
        CrashGuard.recordScreen(context, screenLabel)
    }

    LaunchedEffect(updaterState.status) {
        val available = updaterState.status as? UpdaterStatus.UpdateAvailable ?: return@LaunchedEffect
        val tag = available.release.tagName
        if (notifiedUpdateTag != tag) {
            notifiedUpdateTag = tag
            UpdateNotificationHelper.postUpdateAvailableNotification(context, available.release)
        }
    }

    // Live Theme Packs update state (backed by theme-packs.json in selected GitHub repo)
    var remoteThemePacks by remember { mutableStateOf<List<ThemePackSpec>>(emptyList()) }
    var isCheckingThemeUpdates by remember { mutableStateOf(false) }
    var themeUpdateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(gitHubState.isConnected, gitHubState.selectedRepo?.fullName) {
        val repo = gitHubState.selectedRepo
        if (gitHubState.isConnected && repo != null) {
            gitHubViewModel.checkRemoteThemePacks(
                repo = repo,
                branch = gitHubState.selectedBranch,
            ) { packs, status ->
                if (packs.isNotEmpty()) {
                    remoteThemePacks = packs
                    themeUpdateStatusMessage = status
                }
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(buildState.statusSnackbar) {
        buildState.statusSnackbar?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearSnackbar()
        }
    }
    LaunchedEffect(updaterState.actionBanner, activeTab) {
        val msg = updaterState.actionBanner
        if (msg != null && activeTab != StudioTab.UPDATES) {
            snackbarHostState.showSnackbar(msg)
            updaterViewModel.clearBanner()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    BackHandler(enabled = (activeTab == StudioTab.UPDATES || (activeTab == StudioTab.BUILD && workspacePane != 0)) && !showSettings && !drawerState.isOpen) {
        if (activeTab == StudioTab.UPDATES) activeTab = StudioTab.BUILD
        else workspacePane = 0
    }

    // Keep app running smoothly in the background when pressing Back on the home screen
    BackHandler(enabled = activeTab == StudioTab.BUILD && workspacePane == 0 && !showSettings && !drawerState.isOpen && !showArcadeDialog && !showShareAppSheet && !showSwitchAllReposSheet && !showWhatsNewAfterInstall) {
        onMoveToBackground()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showSettings,
        drawerContent = {
            StudioSideDrawerContent(
                userDisplayName = user.displayName ?: user.email,
                userPhotoUrl = user.photoUrl?.toString(),
                hasUpdateBadge = hasUpdateBadge || hasCrashReport,
                activeRouteKey = activeDrawerKey,
                onClose = { scope.launch { drawerState.close() } },
                onOpenPlayground = {
                    if (buildState.selectedModel.isImageModel) studioViewModel.selectModel(GeminiModelSpec.DEFAULT)
                    activeTab = StudioTab.BUILD
                    workspacePane = 0
                },
                onOpenImages = {
                    if (!buildState.hasBlazePlan) studioViewModel.setHasBlazePlan(true)
                    studioViewModel.selectModel(GeminiModelSpec.NANO_BANANA_21)
                    activeTab = StudioTab.BUILD
                    workspacePane = 0
                },
                onOpenHistory = {
                    activeTab = StudioTab.BUILD
                    workspacePane = 0
                    historySignal++
                },
                onNewApp = {
                    studioViewModel.startNewSession()
                    studioViewModel.setComposerMode(com.example.ui.state.StudioComposerMode.BUILD_APP)
                    activeTab = StudioTab.BUILD
                    workspacePane = 0
                },
                onOpenMyApps = {
                    studioViewModel.selectProject(null)
                    activeTab = StudioTab.PROJECTS
                },
                onOpenGallery = {
                    promptsInitialSubTab = 0
                    activeTab = StudioTab.PROMPTS
                },
                onOpenGitHub = {
                    gitHubInitialSubTab = 0
                    activeTab = StudioTab.GITHUB
                },
                onOpenPreview = {
                    activeTab = StudioTab.BUILD
                    workspacePane = 1
                },
                onOpenDatabase = {
                    activeTab = StudioTab.BUILD
                    workspacePane = 2
                },
                onOpenUpdates = {
                    updatesInitialSubTab = 0
                    activeTab = StudioTab.UPDATES
                },
                onOpenSettings = { showSettings = true },
                onOpenSearch = {
                    studioViewModel.selectProject(null)
                    activeTab = StudioTab.PROJECTS
                },
                onOpenArcade = {
                    showArcadeDialog = true
                },
                onShareApp = {
                    showShareAppSheet = true
                },
            )
        },
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NAV_TABS.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    when (tab) {
                                        StudioTab.BUILD -> workspacePane = 0
                                        StudioTab.GITHUB -> gitHubInitialSubTab = 0
                                        StudioTab.PROMPTS -> promptsInitialSubTab = 0
                                        else -> Unit
                                    }
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        NAV_TABS.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    when (tab) {
                                        StudioTab.BUILD -> workspacePane = 0
                                        StudioTab.GITHUB -> gitHubInitialSubTab = 0
                                        StudioTab.PROMPTS -> promptsInitialSubTab = 0
                                        else -> Unit
                                    }
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        StudioTab.BUILD -> {
                            val activeCiRun = updaterState.workflowRuns.firstOrNull {
                                it.status == "in_progress" || it.status == "queued"
                            }
                            when (workspacePane) {
                                1 -> {
                                    val htmlArtifact = remember(buildState.messages) {
                                        buildState.messages
                                            .asReversed()
                                            .filter { it.role == "model" && !it.isError }
                                            .flatMap { StarterCatalog.extractCodeBlocks(it.text) }
                                            .firstOrNull {
                                                it.language.lowercase() in setOf("html", "svg") ||
                                                    it.suggestedPath.lowercase().endsWith(".html")
                                            }
                                    }
                                    val activeAppTitle = projects.firstOrNull { it.id == buildState.activeProjectId }?.name
                                        ?: gitHubState.selectedRepo?.name
                                        ?: "Studio Mobile"
                                    WorkspacePreviewPanel(
                                        appName = activeAppTitle,
                                        htmlArtifact = htmlArtifact,
                                        connectedRepoName = if (gitHubState.isConnected) gitHubState.selectedRepo?.fullName else null,
                                        connectedRepoBranch = gitHubState.selectedBranch,
                                        isCiRunning = activeCiRun != null || updaterState.isAutoUpdateDispatching,
                                        onAskAiToBuildWebPreview = {
                                            workspacePane = 0
                                            studioViewModel.sendPrompt("Create a sleek single-file interactive HTML dashboard for $activeAppTitle with dark mode and live controls.")
                                        },
                                        onOpenUpdates = {
                                            updatesInitialSubTab = 0
                                            activeTab = StudioTab.UPDATES
                                        },
                                        onOpenGitHub = {
                                            gitHubInitialSubTab = 0
                                            activeTab = StudioTab.GITHUB
                                        },
                                        onBackToChat = { workspacePane = 0 },
                                        onOpenDrawer = openDrawer,
                                        onOpenDatabase = { workspacePane = 2 },
                                    )
                                }
                                2 -> {
                                    val dbRepo = remember(appContext) { StudioRepository(appContext) }
                                    DatabaseBrowserPanel(
                                        repository = dbRepo,
                                        onOptimizeWithAi = { prompt ->
                                            workspacePane = 0
                                            studioViewModel.sendPrompt(prompt)
                                        },
                                        onOpenSettings = { showSettings = true },
                                        onFeedback = studioViewModel::showMessage,
                                        onBackToChat = { workspacePane = 0 },
                                        onOpenDrawer = openDrawer,
                                        onOpenPreview = { workspacePane = 1 },
                                    )
                                }
                                else -> {
                            val externalBuildStatus = when (val st = updaterState.status) {
                                is UpdaterStatus.Downloading -> BuildGameStatus(
                                    isRunning = true,
                                    title = "Downloading ${st.release.tagName}",
                                    detail = "${(st.progress * 100).toInt()}% downloaded · auto-pauses when ready",
                                    progress = st.progress,
                                )
                                is UpdaterStatus.ReadyToInstall -> BuildGameStatus(
                                    isRunning = false,
                                    title = "Ready to install ${st.release.tagName}",
                                    detail = "Download finished — open Profile → App Updates to install.",
                                )
                                else -> if (activeCiRun != null || updaterState.isAutoUpdateDispatching) {
                                    BuildGameStatus(
                                        isRunning = true,
                                        title = "CI Build #${activeCiRun?.runNumber ?: ""} Running",
                                        detail = "GitHub Actions is building your APK…",
                                    )
                                } else null
                            }
                            BuildScreen(
                                state = buildState,
                                projects = projects,
                                sessions = sessions,
                                isolationConfigs = isolationConfigs,
                                userPhotoUrl = user.photoUrl?.toString(),
                                userDisplayName = user.displayName ?: user.email,
                                viewModel = studioViewModel,
                                onOpenSettings = { showSettings = true },
                                onOpenStudioHub = { subTab ->
                                    promptsInitialSubTab = subTab
                                    activeTab = StudioTab.PROMPTS
                                },
                                onOpenProjectsTab = { activeTab = StudioTab.PROJECTS },
                                onOpenGitHubTab = {
                                    gitHubInitialSubTab = 0
                                    activeTab = StudioTab.GITHUB
                                },
                                onOpenBuiltProject = { projId ->
                                    studioViewModel.selectProject(projId)
                                    activeTab = StudioTab.PROJECTS
                                },
                                onPushBuiltProject = { projId ->
                                    studioViewModel.selectProject(projId)
                                    gitHubInitialSubTab = 1
                                    activeTab = StudioTab.GITHUB
                                },
                                onOpenDrawer = openDrawer,
                                openHistorySignal = historySignal,
                                connectedRepoName = if (gitHubState.isConnected) gitHubState.selectedRepo?.fullName else null,
                                connectedRepoBranch = gitHubState.selectedBranch,
                                hasUpdateBadge = hasUpdateBadge || hasCrashReport,
                                externalBuildStatus = externalBuildStatus,
                            )
                                }
                            }
                        }
                        StudioTab.PROJECTS -> ProjectsScreen(
                            projectsState = projectsState,
                            selectedProjectId = selectedProjectId,
                            projectFilesState = projectFilesState,
                            isolationConfigs = isolationConfigs,
                            userPhotoUrl = user.photoUrl?.toString(),
                            userDisplayName = user.displayName ?: user.email,
                            onSelectProject = studioViewModel::selectProject,
                            onCreateProject = { name, desc, stack, dbMode, dbNamespace, customHost ->
                                studioViewModel.createProject(
                                    name = name,
                                    description = desc,
                                    stack = stack,
                                    dbMode = dbMode,
                                    dbNamespace = dbNamespace,
                                    customHostOrProjectId = customHost,
                                )
                            },
                            onDeleteProject = studioViewModel::deleteProject,
                            onSaveFile = { projId, fileId, path, lang, content ->
                                studioViewModel.saveFile(projId, fileId, path, lang, content) {
                                    val proj = projects.firstOrNull { it.id == projId }
                                    val linkedRepoName = proj?.githubRepoFullName
                                    if (updaterState.autoPushEnabled && gitHubState.isConnected && !linkedRepoName.isNullOrBlank()) {
                                        val repoObj = gitHubState.repos.firstOrNull { it.fullName == linkedRepoName }
                                        if (repoObj != null) {
                                            gitHubViewModel.selectRepository(repoObj)
                                            gitHubViewModel.pushProjectFiles(
                                                projectId = projId,
                                                files = listOf(
                                                    ProjectFile(
                                                        id = fileId.orEmpty(),
                                                        path = path,
                                                        language = lang,
                                                        content = content,
                                                    )
                                                ),
                                                commitMessage = "auto: update $path from Studio Mobile",
                                            )
                                        }
                                    }
                                }
                            },
                            onDeleteFile = studioViewModel::deleteFile,
                            onSendFileToBuild = { fileName, content ->
                                studioViewModel.loadFileIntoBuildPrompt(fileName, content)
                                activeTab = StudioTab.BUILD
                            },
                            onOpenInBuildCoach = { projId ->
                                val proj = projects.firstOrNull { it.id == projId }
                                studioViewModel.linkProjectToBuild(proj)
                                activeTab = StudioTab.BUILD
                            },
                            onOpenGitHubPush = { projectId ->
                                studioViewModel.selectProject(projectId)
                                gitHubInitialSubTab = 1
                                activeTab = StudioTab.GITHUB
                            },
                            onOpenGitHubRepos = {
                                gitHubInitialSubTab = 0
                                activeTab = StudioTab.GITHUB
                            },
                            connectedRepos = gitHubState.repos,
                            onUpdateProjectRepo = studioViewModel::updateProjectGitHubRepo,
                            onOpenSwitchAllRepos = { showSwitchAllReposSheet = true },
                            onOpenSettings = { showSettings = true },
                            onOpenDrawer = openDrawer,
                            onOpenGallery = {
                                promptsInitialSubTab = 0
                                activeTab = StudioTab.PROMPTS
                            },
                            onCopyFeedback = studioViewModel::showMessage,
                        )
                        StudioTab.PROMPTS -> PromptsScreen(
                            templatesState = templatesState,
                            userPhotoUrl = user.photoUrl?.toString(),
                            userDisplayName = user.displayName ?: user.email,
                            onOpenTemplateInBuild = { template ->
                                studioViewModel.applyTemplateToBuild(template)
                                activeTab = StudioTab.BUILD
                            },
                            onOpenCustomPromptInBuild = { title, prompt, sys ->
                                studioViewModel.loadCustomPrompt(title, prompt, sys)
                                activeTab = StudioTab.BUILD
                            },
                            onSaveTemplate = studioViewModel::saveTemplate,
                            onDeleteTemplate = studioViewModel::deleteTemplate,
                            onOpenSettings = { showSettings = true },
                            onCopyFeedback = studioViewModel::showMessage,
                            initialHubTab = promptsInitialSubTab,
                            remoteThemePacks = remoteThemePacks,
                            isCheckingThemeUpdates = isCheckingThemeUpdates,
                            isGitHubConnected = gitHubState.isConnected,
                            linkedRepoName = gitHubState.selectedRepo?.fullName,
                            themeUpdateStatusMessage = themeUpdateStatusMessage,
                            onCheckThemeUpdates = {
                                isCheckingThemeUpdates = true
                                themeUpdateStatusMessage = null
                                gitHubViewModel.checkRemoteThemePacks(
                                    repo = gitHubState.selectedRepo,
                                    branch = gitHubState.selectedBranch,
                                ) { packs, status ->
                                    isCheckingThemeUpdates = false
                                    if (packs.isNotEmpty()) remoteThemePacks = packs
                                    themeUpdateStatusMessage = status
                                }
                            },
                            onPublishThemeManifest = {
                                isCheckingThemeUpdates = true
                                gitHubViewModel.pushThemePacksManifest(
                                    repo = gitHubState.selectedRepo,
                                    branch = gitHubState.selectedBranch,
                                ) { status ->
                                    isCheckingThemeUpdates = false
                                    themeUpdateStatusMessage = status
                                    studioViewModel.showMessage(status)
                                }
                            },
                            onOpenDrawer = openDrawer,
                        )
                        StudioTab.GITHUB -> GitHubScreen(
                            state = gitHubState,
                            projects = projects,
                            selectedProjectId = selectedProjectId,
                            projectFilesState = projectFilesState,
                            initialModeTab = gitHubInitialSubTab,
                            userPhotoUrl = user.photoUrl?.toString(),
                            userDisplayName = user.displayName ?: user.email,
                            gitHubViewModel = gitHubViewModel,
                            onSelectProjectForPush = studioViewModel::selectProject,
                            onImportFileToBuild = { fileName, content ->
                                studioViewModel.loadFileIntoBuildPrompt(fileName, content)
                                activeTab = StudioTab.BUILD
                            },
                            onOpenSettings = { showSettings = true },
                            isWorkflowPushing = updaterState.isWorkflowPushing,
                            onPushWorkflow = { repo, branch ->
                                updaterViewModel.pushAutoReleaseWorkflow(repo, branch)
                            },
                            onOpenGitHubUpdates = {
                                updatesInitialSubTab = 1
                                activeTab = StudioTab.UPDATES
                            },
                            onLinkRepoToProject = studioViewModel::updateProjectGitHubRepo,
                            onSwitchAllRepos = { showSwitchAllReposSheet = true },
                            onOpenDrawer = openDrawer,
                        )
                        StudioTab.UPDATES -> UpdaterScreen(
                            state = updaterState,
                            connectedRepos = gitHubState.repos,
                            isGitHubConnected = gitHubState.isConnected,
                            userPhotoUrl = user.photoUrl?.toString(),
                            userDisplayName = user.displayName ?: user.email,
                            viewModel = updaterViewModel,
                            onOpenSettings = { showSettings = true },
                            initialSubTab = updatesInitialSubTab,
                            onOpenGitHubTokens = {
                                gitHubInitialSubTab = 2
                                activeTab = StudioTab.GITHUB
                            },
                        )
                    }
                }
            }
        }
    }
    }

    if (showSettings) {
        ProfileScreen(
            user = user,
            themeMode = themeMode,
            defaultModelId = buildState.selectedModel.modelId,
            gitHubState = gitHubState,
            gitHubToken = gitHubViewModel.getActiveTokenForProfile(),
            updaterState = updaterState,
            projects = projects,
            isolationConfigs = isolationConfigs,
            hasBlazePlan = buildState.hasBlazePlan,
            tokenSaverEnabled = buildState.tokenSaverEnabled,
            hasUpdateBadge = hasUpdateBadge,
            onToggleBlazePlan = studioViewModel::setHasBlazePlan,
            onToggleTokenSaver = studioViewModel::toggleTokenSaver,
            onOpenDatabasesHub = {
                showSettings = false
                promptsInitialSubTab = 1
                activeTab = StudioTab.PROMPTS
            },
            onSelectTheme = { mode ->
                scope.launch { prefsStore.setThemeMode(mode) }
            },
            onSelectDefaultModel = { spec ->
                studioViewModel.selectModel(spec)
            },
            onSaveGitHubToken = { newToken, onDone ->
                gitHubViewModel.replaceToken(newToken, onSuccess = onDone)
            },
            onDisconnectGitHub = {
                gitHubViewModel.disconnect()
            },
            onOpenGitHubTab = { subTab ->
                showSettings = false
                gitHubInitialSubTab = subTab
                activeTab = StudioTab.GITHUB
            },
            onOpenUpdatesTab = {
                showSettings = false
                updatesInitialSubTab = 0
                activeTab = StudioTab.UPDATES
            },
            onOpenSwitchAllRepos = {
                showSwitchAllReposSheet = true
            },
            onCopyFeedback = { msg ->
                studioViewModel.showMessage(msg)
            },
            onSignOut = {
                showSettings = false
                onSignOut()
            },
            onBack = { showSettings = false },
        )
    }

    if (showArcadeDialog) {
        val activeCiRun = updaterState.workflowRuns.firstOrNull {
            it.status == "in_progress" || it.status == "queued"
        }
        val drawerBuildStatus = when (val st = updaterState.status) {
            is UpdaterStatus.Downloading -> BuildGameStatus(
                isRunning = true,
                title = "Downloading ${st.release.tagName}",
                detail = "${(st.progress * 100).toInt()}% downloaded · auto-pauses when ready",
                progress = st.progress,
            )
            is UpdaterStatus.ReadyToInstall -> BuildGameStatus(
                isRunning = false,
                title = "Ready to install ${st.release.tagName}",
                detail = "Download finished — open App Updates to install.",
            )
            else -> when {
                activeCiRun != null || updaterState.isAutoUpdateDispatching -> BuildGameStatus(
                    isRunning = true,
                    title = "CI Build #${activeCiRun?.runNumber ?: ""} Running",
                    detail = "GitHub Actions is building your APK…",
                )
                buildState.isGenerating -> BuildGameStatus(
                    isRunning = true,
                    title = "${buildState.selectedModel.displayName} Building",
                    detail = "Generating code & app updates · auto-pauses when done",
                )
                else -> BuildGameStatus(
                    isRunning = false,
                    title = "App Build Idle",
                    detail = "Start a build or CI run anytime — live build status appears here",
                )
            }
        }
        BuildWaitMiniGameSheet(
            buildStatus = drawerBuildStatus,
            onDismiss = { showArcadeDialog = false },
        )
    }

    val availableUpdate = updaterState.status as? UpdaterStatus.UpdateAvailable
    if (availableUpdate != null &&
        dismissedUpdateTag != availableUpdate.release.tagName &&
        activeTab != StudioTab.UPDATES
    ) {
        UpdateAvailablePopupDialog(
            release = availableUpdate.release,
            apkAsset = availableUpdate.apkAsset,
            onUpdateNow = {
                dismissedUpdateTag = availableUpdate.release.tagName
                showSettings = false
                updatesInitialSubTab = 0
                activeTab = StudioTab.UPDATES
                if (availableUpdate.apkAsset != null) {
                    updaterViewModel.downloadAndPrepareUpdate(context, availableUpdate.release)
                }
            },
            onLater = {
                dismissedUpdateTag = availableUpdate.release.tagName
            },
        )
    }

    if (showWhatsNewAfterInstall && availableUpdate == null && !showSettings && !showShareAppSheet && !showSwitchAllReposSheet) {
        WhatsNewChangelogSheet(
            onDismiss = {
                showWhatsNewAfterInstall = false
                changelogStore.markLatestSeen()
            },
        )
    }

    if (showShareAppSheet) {
        ShareAppSheet(
            repoFullName = updaterState.repoFullName,
            onDismiss = { showShareAppSheet = false },
        )
    }

    if (showSwitchAllReposSheet) {
        SwitchAllReposSheet(
            projects = projects,
            connectedRepos = gitHubState.repos,
            connectedLogin = gitHubState.user?.login,
            currentUpdateRepo = updaterState.repoFullName,
            onApplyUpdates = { targets, newUpdateRepo ->
                if (targets.isNotEmpty()) {
                    studioViewModel.switchAllProjectsGitHubRepos(
                        targets = targets.map { it.projectId to (it.repoFullName to it.branch) },
                    )
                }
                if (!newUpdateRepo.isNullOrBlank()) {
                    updaterViewModel.saveAndCheckRepo(newUpdateRepo)
                }
            },
            onOpenReplaceToken = {
                showSettings = false
                gitHubInitialSubTab = 0
                activeTab = StudioTab.GITHUB
            },
            onDismiss = { showSwitchAllReposSheet = false },
        )
    }
}

private fun tabIcon(tab: StudioTab, selected: Boolean) = when (tab) {
    StudioTab.BUILD -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    StudioTab.PROJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
    StudioTab.PROMPTS -> if (selected) Icons.Filled.LibraryBooks else Icons.Outlined.LibraryBooks
    StudioTab.GITHUB -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
    StudioTab.UPDATES -> if (selected) Icons.Filled.SystemUpdate else Icons.Outlined.SystemUpdate
}
