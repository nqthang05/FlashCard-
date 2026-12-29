package com.sotaytuvung.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sotaytuvung.app.data.local.DeckEntity
import com.sotaytuvung.app.data.tts.TtsManager
import com.sotaytuvung.app.domain.exercise.StudyMode
import com.sotaytuvung.app.domain.srs.CardStatusFilter
import com.sotaytuvung.app.notification.NotificationConstants
import com.sotaytuvung.app.ui.MainViewModel
import com.sotaytuvung.app.ui.components.NotebookBottomBar
import com.sotaytuvung.app.ui.navigation.BottomNavTab
import com.sotaytuvung.app.ui.screens.deck.DeckDetailScreen
import com.sotaytuvung.app.ui.screens.flashcard.FlashcardScreen
import com.sotaytuvung.app.ui.screens.flashcard.FlashcardViewModel
import com.sotaytuvung.app.ui.screens.home.HomeScreen
import com.sotaytuvung.app.ui.screens.importdata.ImportTabScreen
import com.sotaytuvung.app.ui.screens.importdata.ImportViewModel
import com.sotaytuvung.app.ui.screens.onboarding.OnboardingScreen
import com.sotaytuvung.app.ui.screens.onboarding.OnboardingViewModel
import com.sotaytuvung.app.ui.screens.review.ReviewTabScreen
import com.sotaytuvung.app.ui.screens.settings.SettingsTabScreen
import com.sotaytuvung.app.ui.screens.study.ExercisePracticeScreen
import com.sotaytuvung.app.ui.screens.study.Repeat3xScreen
import com.sotaytuvung.app.ui.screens.study.SentenceWritingScreen
import com.sotaytuvung.app.ui.theme.NotebookTheme
import com.sotaytuvung.app.ui.theme.SoTayTuVungTheme
import com.sotaytuvung.app.ui.theme.paperGridBackground
import kotlinx.coroutines.launch

private sealed interface ActiveScreen {
    data object Tabs : ActiveScreen
    data class DeckDetail(val deckId: Long) : ActiveScreen
    data class FlashcardSession(
        val deckId: Long?,
        val filter: CardStatusFilter = CardStatusFilter.ALL,
        val returnToDeckId: Long? = null
    ) : ActiveScreen
    data class StudyModeSession(
        val deckId: Long,
        val mode: StudyMode,
        val returnToDeckId: Long? = null
    ) : ActiveScreen
}

class MainActivity : ComponentActivity() {
    private lateinit var ttsManager: TtsManager
    private val deepLinkProjectId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ttsManager = TtsManager(this)
        deepLinkProjectId.value = extractDeepLinkProjectId(intent)
        val container = (application as SoTayApp).container

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(
                    projectRepository = container.projectRepository,
                    vocabRepository = container.vocabRepository,
                    preferences = container.preferences
                )
            )
            val uiState by mainViewModel.uiState.collectAsState()
            val pendingDeepLink by deepLinkProjectId

            SoTayTuVungTheme(darkTheme = uiState.prefs.darkMode) {
                SoTayRootContent(
                    container = container,
                    mainViewModel = mainViewModel,
                    ttsManager = ttsManager,
                    deepLinkProjectId = pendingDeepLink,
                    onConsumeDeepLink = { deepLinkProjectId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkProjectId.value = extractDeepLinkProjectId(intent)
    }

    private fun extractDeepLinkProjectId(intent: Intent?): Long? {
        val id = intent?.getLongExtra(NotificationConstants.EXTRA_PROJECT_ID, -1L) ?: -1L
        return id.takeIf { it > 0L }
    }

    override fun onDestroy() {
        if (::ttsManager.isInitialized) {
            ttsManager.shutdown()
        }
        super.onDestroy()
    }
}

@Composable
private fun SoTayRootContent(
    container: AppContainer,
    mainViewModel: MainViewModel,
    ttsManager: TtsManager,
    deepLinkProjectId: Long?,
    onConsumeDeepLink: () -> Unit
) {
    val state by mainViewModel.uiState.collectAsState()
    val palette = NotebookTheme.palette
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(BottomNavTab.HOME) }
    var activeScreen by remember { mutableStateOf<ActiveScreen>(ActiveScreen.Tabs) }

    // Notification deep-link: jump straight to target Project's SRS Review screen
    LaunchedEffect(deepLinkProjectId, state.isLoading) {
        if (!state.isLoading && deepLinkProjectId != null) {
            mainViewModel.selectProject(deepLinkProjectId)
            activeScreen = ActiveScreen.Tabs
            currentTab = BottomNavTab.REVIEW
            onConsumeDeepLink()
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .paperGridBackground(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = palette.activeBg)
        }
        return
    }

    val activeProject = state.activeProject
    if (activeProject == null) {
        val onboardingVm: OnboardingViewModel = viewModel(
            factory = OnboardingViewModel.Factory(
                projectRepository = container.projectRepository,
                vocabRepository = container.vocabRepository
            )
        )
        OnboardingScreen(
            viewModel = onboardingVm,
            onCompleted = { mainViewModel.refreshNow() }
        )
        return
    }

    when (val screen = activeScreen) {
        is ActiveScreen.DeckDetail -> {
            var deckEntity by remember(screen.deckId) { mutableStateOf<DeckEntity?>(null) }
            LaunchedEffect(screen.deckId) {
                deckEntity = container.vocabRepository.getDeck(screen.deckId)
            }
            BackHandler {
                mainViewModel.refreshNow()
                activeScreen = ActiveScreen.Tabs
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .paperGridBackground()
            ) {
                val loadedDeck = deckEntity
                if (loadedDeck == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.activeBg)
                    }
                } else {
                    DeckDetailScreen(
                        project = activeProject,
                        deck = loadedDeck,
                        ttsRate = state.prefs.ttsRate,
                        vocabRepository = container.vocabRepository,
                        imageStorage = container.imageStorage,
                        aiImageGenerator = container.aiImageGenerator,
                        ttsManager = ttsManager,
                        onBack = {
                            mainViewModel.refreshNow()
                            activeScreen = ActiveScreen.Tabs
                        },
                        onStartStudy = { filter ->
                            activeScreen = ActiveScreen.FlashcardSession(
                                deckId = loadedDeck.id,
                                filter = filter,
                                returnToDeckId = loadedDeck.id
                            )
                        },
                        onOpenStudyMode = { mode ->
                            activeScreen = ActiveScreen.StudyModeSession(
                                deckId = loadedDeck.id,
                                mode = mode,
                                returnToDeckId = loadedDeck.id
                            )
                        }
                    )
                }
            }
        }

        is ActiveScreen.FlashcardSession -> {
            val sessionKey = "${activeProject.id}_${screen.deckId ?: "due"}_${screen.filter.name}"
            val flashcardVm: FlashcardViewModel = viewModel(
                key = sessionKey,
                factory = FlashcardViewModel.Factory(
                    projectId = activeProject.id,
                    deckId = screen.deckId,
                    filter = screen.filter,
                    vocabRepository = container.vocabRepository,
                    projectRepository = container.projectRepository,
                    initialShowImage = state.activeSettings?.autoShowImage ?: true,
                    initialSimpleMode = state.activeSettings?.cardModeSimple ?: false
                )
            )
            val goBack: () -> Unit = {
                mainViewModel.refreshNow()
                activeScreen = if (screen.returnToDeckId != null) {
                    ActiveScreen.DeckDetail(screen.returnToDeckId)
                } else {
                    ActiveScreen.Tabs
                }
            }
            BackHandler(onBack = goBack)

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .paperGridBackground(),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { _ ->
                FlashcardScreen(
                    project = activeProject,
                    ttsRate = state.prefs.ttsRate,
                    autoReadOnFlip = state.prefs.autoReadOnFlip,
                    viewModel = flashcardVm,
                    imageStorage = container.imageStorage,
                    aiImageGenerator = container.aiImageGenerator,
                    ttsManager = ttsManager,
                    onBack = goBack,
                    onToggleAutoRead = mainViewModel::setAutoReadOnFlip,
                    onSelectStudyMode = { mode, targetDeckId ->
                        if (targetDeckId != null) {
                            activeScreen = ActiveScreen.StudyModeSession(
                                deckId = targetDeckId,
                                mode = mode,
                                returnToDeckId = screen.returnToDeckId ?: targetDeckId
                            )
                        }
                    },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        }

        is ActiveScreen.StudyModeSession -> {
            val goBack: () -> Unit = {
                mainViewModel.refreshNow()
                activeScreen = if (screen.returnToDeckId != null) {
                    ActiveScreen.DeckDetail(screen.returnToDeckId)
                } else {
                    ActiveScreen.Tabs
                }
            }
            BackHandler(onBack = goBack)

            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .paperGridBackground(),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { _ ->
                when (screen.mode) {
                    StudyMode.MCQ, StudyMode.FILL_BLANK, StudyMode.TYPING -> {
                        ExercisePracticeScreen(
                            project = activeProject,
                            deckId = screen.deckId,
                            mode = screen.mode,
                            ttsRate = state.prefs.ttsRate,
                            vocabRepository = container.vocabRepository,
                            imageStorage = container.imageStorage,
                            ttsManager = ttsManager,
                            onBack = goBack,
                            onSwitchMode = { newMode ->
                                activeScreen = screen.copy(mode = newMode)
                            }
                        )
                    }

                    StudyMode.REPEAT_3X -> {
                        Repeat3xScreen(
                            project = activeProject,
                            deckId = screen.deckId,
                            ttsRate = state.prefs.ttsRate,
                            vocabRepository = container.vocabRepository,
                            ttsManager = ttsManager,
                            onBack = goBack
                        )
                    }

                    StudyMode.SENTENCE -> {
                        SentenceWritingScreen(
                            project = activeProject,
                            deckId = screen.deckId,
                            ttsRate = state.prefs.ttsRate,
                            vocabRepository = container.vocabRepository,
                            ttsManager = ttsManager,
                            onBack = goBack,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                    }

                    StudyMode.FLASHCARD -> {
                        activeScreen = ActiveScreen.FlashcardSession(
                            deckId = screen.deckId,
                            returnToDeckId = screen.returnToDeckId
                        )
                    }
                }
            }
        }

        ActiveScreen.Tabs -> {
            Scaffold(
                modifier = Modifier
                    .fillMaxSize()
                    .paperGridBackground(),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    NotebookBottomBar(
                        currentTab = currentTab,
                        dueCount = state.dueCount,
                        onSelectTab = { currentTab = it }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    when (currentTab) {
                        BottomNavTab.HOME -> HomeScreen(
                            activeProject = activeProject,
                            projects = state.projects,
                            streakCount = state.activeSettings?.streakCount ?: 0,
                            stats = state.stats,
                            decks = state.decks,
                            dueCount = state.dueCount,
                            onSelectProject = mainViewModel::selectProject,
                            onCreateProject = mainViewModel::createProject,
                            onCreateDeck = mainViewModel::createDeck,
                            onDeleteDeck = mainViewModel::deleteDeck,
                            onOpenReview = {
                                if (state.dueCount > 0) {
                                    activeScreen = ActiveScreen.FlashcardSession(
                                        deckId = null,
                                        filter = CardStatusFilter.DUE
                                    )
                                } else {
                                    currentTab = BottomNavTab.REVIEW
                                }
                            },
                            onOpenImport = { currentTab = BottomNavTab.IMPORT },
                            onDeckClick = { deck ->
                                activeScreen = ActiveScreen.DeckDetail(deck.id)
                            }
                        )

                        BottomNavTab.REVIEW -> ReviewTabScreen(
                            activeProject = activeProject,
                            stats = state.stats,
                            decks = state.decks,
                            ttsRate = state.prefs.ttsRate,
                            vocabRepository = container.vocabRepository,
                            ttsManager = ttsManager,
                            onStartDueSession = {
                                activeScreen = ActiveScreen.FlashcardSession(
                                    deckId = null,
                                    filter = CardStatusFilter.DUE
                                )
                            },
                            onOpenDeckStudy = { deckId, filter ->
                                activeScreen = ActiveScreen.FlashcardSession(
                                    deckId = deckId,
                                    filter = filter,
                                    returnToDeckId = deckId
                                )
                            }
                        )

                        BottomNavTab.IMPORT -> {
                            val importVm: ImportViewModel = viewModel(
                                factory = ImportViewModel.Factory(container.importRepository)
                            )
                            ImportTabScreen(
                                activeProject = activeProject,
                                viewModel = importVm,
                                onImportCompleted = { mainViewModel.refreshNow() },
                                onShowMessage = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }

                        BottomNavTab.SETTINGS -> SettingsTabScreen(
                            activeProject = activeProject,
                            projects = state.projects,
                            prefs = state.prefs,
                            studySettings = state.activeSettings,
                            secureAiPrefs = container.secureAiPrefs,
                            backupManager = container.backupManager,
                            onToggleDarkMode = mainViewModel::setDarkMode,
                            onSelectTtsRate = mainViewModel::setTtsRate,
                            onToggleAutoRead = mainViewModel::setAutoReadOnFlip,
                            onUpdateReminder = mainViewModel::updateReminder,
                            onUpdateEveningReminder = mainViewModel::updateEveningReminder,
                            onCreateProject = mainViewModel::createProject,
                            onDataRestored = {
                                mainViewModel.refreshNow()
                                currentTab = BottomNavTab.HOME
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
}
