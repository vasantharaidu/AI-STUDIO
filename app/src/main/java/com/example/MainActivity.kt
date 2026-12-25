package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.viewmodel.UpdaterViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // REQUIRED: Configure App Check with launch intent before setContent, ViewModels, or Firebase ops
        configureAppCheck(this, intent)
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
                    )
                }
            }
        }
    }
}

private enum class RootStage { CONNECTING, AUTH, SHELL }

@Composable
private fun StudioRoot(
    prefsStore: PreferencesStore,
    themeMode: ThemeMode,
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

    val projects = (projectsState as? UiDataState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiDataState.Success)?.data.orEmpty()
    val hasUpdateBadge = updaterState.status is UpdaterStatus.UpdateAvailable ||
        updaterState.status is UpdaterStatus.ReadyToInstall

    var activeTab by remember { mutableStateOf(StudioTab.BUILD) }
    var gitHubInitialSubTab by remember { mutableIntStateOf(0) }
    var promptsInitialSubTab by remember { mutableIntStateOf(0) }
    var updatesInitialSubTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab == StudioTab.GITHUB) gitHubInitialSubTab = 0
                                    if (tab == StudioTab.PROMPTS) promptsInitialSubTab = 0
                                    activeTab = tab
                                },
                                icon = {
                                    if (tab == StudioTab.UPDATES && hasUpdateBadge) {
                                        BadgedBox(badge = { Badge() }) {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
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
                        StudioTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab == StudioTab.GITHUB) gitHubInitialSubTab = 0
                                    if (tab == StudioTab.PROMPTS) promptsInitialSubTab = 0
                                    activeTab = tab
                                },
                                icon = {
                                    if (tab == StudioTab.UPDATES && hasUpdateBadge) {
                                        BadgedBox(badge = { Badge() }) {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        StudioTab.BUILD -> BuildScreen(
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
                        )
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
                            onOpenSettings = { showSettings = true },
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

    if (showSettings) {
        ProfileScreen(
            user = user,
            themeMode = themeMode,
            defaultModelId = buildState.selectedModel.modelId,
            gitHubState = gitHubState,
            gitHubToken = gitHubViewModel.getActiveTokenForProfile(),
            updaterState = updaterState,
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
                activeTab = StudioTab.UPDATES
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
}

private fun tabIcon(tab: StudioTab, selected: Boolean) = when (tab) {
    StudioTab.BUILD -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    StudioTab.PROJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
    StudioTab.PROMPTS -> if (selected) Icons.Filled.LibraryBooks else Icons.Outlined.LibraryBooks
    StudioTab.GITHUB -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
    StudioTab.UPDATES -> if (selected) Icons.Filled.SystemUpdate else Icons.Outlined.SystemUpdate
}
