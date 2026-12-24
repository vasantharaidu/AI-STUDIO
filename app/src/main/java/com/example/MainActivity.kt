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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryBooks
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
import com.example.core.SecureTokenStore
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.model.UiDataState
import com.example.data.remote.GeminiRepository
import com.example.data.remote.GitHubRepository
import com.example.data.repository.StudioRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuildScreen
import com.example.ui.screens.GitHubScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.PromptsScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.state.StudioTab
import com.example.ui.theme.StudioMobileTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.GitHubViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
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

@Composable
private fun StudioRoot(
    prefsStore: PreferencesStore,
    themeMode: ThemeMode,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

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
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = { /* Stay on AuthScreen with visible button */ },
            )
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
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

    val buildState by studioViewModel.buildState.collectAsStateWithLifecycle()
    val projectsState by studioViewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by studioViewModel.selectedProjectId.collectAsStateWithLifecycle()
    val projectFilesState by studioViewModel.projectFilesState.collectAsStateWithLifecycle()
    val sessionsState by studioViewModel.sessionsState.collectAsStateWithLifecycle()
    val templatesState by studioViewModel.templatesState.collectAsStateWithLifecycle()
    val gitHubState by gitHubViewModel.uiState.collectAsStateWithLifecycle()

    val projects = (projectsState as? UiDataState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiDataState.Success)?.data.orEmpty()

    var activeTab by remember { mutableStateOf(StudioTab.BUILD) }
    var gitHubInitialSubTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(buildState.statusSnackbar) {
        buildState.statusSnackbar?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearSnackbar()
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
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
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
                                    activeTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                    )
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
                            userPhotoUrl = user.photoUrl?.toString(),
                            userDisplayName = user.displayName ?: user.email,
                            viewModel = studioViewModel,
                            onOpenSettings = { showSettings = true },
                        )
                        StudioTab.PROJECTS -> ProjectsScreen(
                            projectsState = projectsState,
                            selectedProjectId = selectedProjectId,
                            projectFilesState = projectFilesState,
                            userPhotoUrl = user.photoUrl?.toString(),
                            userDisplayName = user.displayName ?: user.email,
                            onSelectProject = studioViewModel::selectProject,
                            onCreateProject = { name, desc, stack ->
                                studioViewModel.createProject(name, desc, stack)
                            },
                            onDeleteProject = studioViewModel::deleteProject,
                            onSaveFile = { projId, fileId, path, lang, content ->
                                studioViewModel.saveFile(projId, fileId, path, lang, content)
                            },
                            onDeleteFile = studioViewModel::deleteFile,
                            onSendFileToBuild = { fileName, content ->
                                studioViewModel.loadFileIntoBuildPrompt(fileName, content)
                                activeTab = StudioTab.BUILD
                            },
                            onOpenGitHubPush = { projectId ->
                                studioViewModel.selectProject(projectId)
                                gitHubInitialSubTab = 1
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
                            onSaveTemplate = studioViewModel::saveTemplate,
                            onDeleteTemplate = studioViewModel::deleteTemplate,
                            onOpenSettings = { showSettings = true },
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
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            user = user,
            themeMode = themeMode,
            defaultModelId = buildState.selectedModel.modelId,
            isGitHubConnected = gitHubState.isConnected,
            gitHubLogin = gitHubState.user?.login,
            onSelectTheme = { mode ->
                scope.launch { prefsStore.setThemeMode(mode) }
            },
            onSelectDefaultModel = { spec ->
                studioViewModel.selectModel(spec)
            },
            onSignOut = {
                showSettings = false
                onSignOut()
            },
            onDismiss = { showSettings = false },
        )
    }
}

private fun tabIcon(tab: StudioTab, selected: Boolean) = when (tab) {
    StudioTab.BUILD -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    StudioTab.PROJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
    StudioTab.PROMPTS -> if (selected) Icons.Filled.LibraryBooks else Icons.Outlined.LibraryBooks
    StudioTab.GITHUB -> if (selected) Icons.Filled.Code else Icons.Outlined.Code
}
