package com.personal.dictionary

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.dictionary.model.StudyDeckSource
import com.personal.dictionary.notifications.WotdNotificationScheduler
import com.personal.dictionary.ui.DictionaryViewModel
import com.personal.dictionary.ui.components.FlosimBottomBar
import com.personal.dictionary.ui.components.FlosimNavTab
import com.personal.dictionary.ui.components.FlosimTopBar
import com.personal.dictionary.ui.screens.HomeScreen
import com.personal.dictionary.ui.screens.SavedScreen
import com.personal.dictionary.ui.screens.SearchScreen
import com.personal.dictionary.ui.screens.SettingsScreen
import com.personal.dictionary.ui.screens.StudyScreen
import com.personal.dictionary.ui.screens.WordDetailScreen
import com.personal.dictionary.ui.screens.WotdArchiveScreen
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue
import com.personal.dictionary.widget.WordOfTheDayWidgetProvider

private sealed interface OverlayRoute {
    data class WordDetail(val word: String) : OverlayRoute
    data object WotdArchive : OverlayRoute
}

private sealed interface ScreenDestination {
    data class Tab(val tab: FlosimNavTab) : ScreenDestination
    data class Overlay(val route: OverlayRoute) : ScreenDestination
}

@Composable
fun DictionaryAppRoot(
    viewModel: DictionaryViewModel,
    deepLinkWord: String?,
    onDeepLinkConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedWords by viewModel.savedWords.collectAsStateWithLifecycle()
    val savedWordKeys by viewModel.savedWordKeys.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FlosimNavTab.HOME) }
    val overlayStack = remember { mutableStateListOf<OverlayRoute>() }

    val isDark = when (preferences.darkModePreference) {
        0 -> true
        1 -> false
        else -> isSystemInDarkTheme()
    }

    fun openWord(word: String) {
        viewModel.loadWordDetail(word, recordHistory = true)
        overlayStack.add(OverlayRoute.WordDetail(word))
    }

    fun popOverlay() {
        if (overlayStack.isNotEmpty()) {
            overlayStack.removeAt(overlayStack.lastIndex)
            val top = overlayStack.lastOrNull()
            if (top is OverlayRoute.WordDetail) {
                viewModel.loadWordDetail(top.word, recordHistory = false)
            }
        }
    }

    // Handle widget / notification deep link once dictionary is initialized
    LaunchedEffect(deepLinkWord, uiState.isInitializing) {
        if (!uiState.isInitializing && !deepLinkWord.isNullOrBlank()) {
            openWord(deepLinkWord)
            onDeepLinkConsumed()
        }
    }

    // Refresh home screen widget once dictionary is initialized
    LaunchedEffect(uiState.isInitializing) {
        if (!uiState.isInitializing && uiState.initError == null) {
            WordOfTheDayWidgetProvider.refreshAllWidgets(context)
        }
    }

    // Initialization / unpacking screen on first launch
    if (uiState.isInitializing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "WORDBENCH",
                    fontSize = 26.sp,
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.Light,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                CircularProgressIndicator(color = FlosimThesaurusBlue)
                Text(
                    text = "Preparing 147,000+ offline words…",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    if (uiState.initError != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Unable to load offline dictionary",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = uiState.initError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Button(onClick = { viewModel.retryInit() }) {
                    Text("Retry")
                }
            }
        }
        return
    }

    // Handle Android Back button cleanly across overlays & tabs
    BackHandler(enabled = overlayStack.isNotEmpty() || currentTab != FlosimNavTab.HOME) {
        if (overlayStack.isNotEmpty()) {
            popOverlay()
        } else {
            currentTab = FlosimNavTab.HOME
        }
    }

    val destination: ScreenDestination = overlayStack.lastOrNull()?.let {
        ScreenDestination.Overlay(it)
    } ?: ScreenDestination.Tab(currentTab)

    // Unified flosim.net shell:
    // Top:    [ DICTIONARY                 | T Thesaurus ]
    // Bottom: [ Home | Search | Games | Saved | Settings ]
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FlosimTopBar(
                lookupMode = uiState.lookupMode,
                onSelectMode = { mode -> viewModel.setLookupMode(mode) },
            )
        },
        bottomBar = {
            FlosimBottomBar(
                activeTab = currentTab,
                onSelectTab = { tab ->
                    overlayStack.clear()
                    currentTab = tab
                    if (tab == FlosimNavTab.HOME && uiState.searchQuery.isNotEmpty()) {
                        viewModel.onSearchQueryChange("")
                    }
                },
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = destination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            transitionSpec = {
                when {
                    // Pushing into a detail/archive overlay: crisp slide in from right
                    targetState is ScreenDestination.Overlay && initialState is ScreenDestination.Tab -> {
                        (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 5 } +
                            fadeIn(tween(220)))
                            .togetherWith(
                                slideOutHorizontally(tween(220)) { -it / 10 } + fadeOut(tween(180))
                            )
                    }
                    // Popping back from overlay to a tab: slide back from left
                    targetState is ScreenDestination.Tab && initialState is ScreenDestination.Overlay -> {
                        (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 } +
                            fadeIn(tween(220)))
                            .togetherWith(
                                slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(180))
                            )
                    }
                    // Switching between two bottom nav tabs: subtle directional horizontal glide
                    targetState is ScreenDestination.Tab && initialState is ScreenDestination.Tab -> {
                        val forward = (targetState as ScreenDestination.Tab).tab.ordinal >=
                            (initialState as ScreenDestination.Tab).tab.ordinal
                        val dir = if (forward) 1 else -1
                        (slideInHorizontally(tween(230, easing = FastOutSlowInEasing)) { dir * it / 12 } +
                            fadeIn(tween(200)))
                            .togetherWith(
                                slideOutHorizontally(tween(200)) { -dir * it / 16 } + fadeOut(tween(160))
                            )
                    }
                    // Jumping from one word detail to a synonym word detail
                    else -> {
                        (fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.97f))
                            .togetherWith(fadeOut(tween(160)))
                    }
                }
            },
            label = "main_screen_transition",
        ) { target ->
            when (target) {
                is ScreenDestination.Overlay -> {
                    when (target.route) {
                        is OverlayRoute.WordDetail -> {
                            WordDetailScreen(
                                detail = uiState.currentWordDetail,
                                lookupMode = uiState.lookupMode,
                                isLoading = uiState.isLoadingDetail,
                                notFoundWord = uiState.detailNotFoundWord,
                                pronunciationStyle = preferences.pronunciationStyle,
                                darkThemeOverride = isDark,
                                onBack = { popOverlay() },
                                onSelectLookupMode = { viewModel.setLookupMode(it) },
                                onSpeak = { word, slow -> viewModel.speakWord(word, slow) },
                                onToggleBookmark = { detail -> viewModel.toggleBookmark(detail) },
                                onChangePronunciationStyle = { viewModel.setPronunciationStyle(it) },
                                onNavigateWord = { nextWord -> openWord(nextWord) },
                            )
                        }
                        OverlayRoute.WotdArchive -> {
                            WotdArchiveScreen(
                                entries = uiState.wotdArchive,
                                savedWordKeys = savedWordKeys,
                                pronunciationStyle = preferences.pronunciationStyle,
                                onBack = { popOverlay() },
                                onOpenWord = { word -> openWord(word) },
                                onSpeakWord = { word -> viewModel.speakWord(word) },
                                onToggleBookmark = { word -> viewModel.toggleBookmark(word) },
                            )
                        }
                    }
                }
                is ScreenDestination.Tab -> {
                    when (target.tab) {
                        FlosimNavTab.HOME -> {
                            val wotd = uiState.wordOfTheDay
                            HomeScreen(
                                lookupMode = uiState.lookupMode,
                                searchQuery = uiState.searchQuery,
                                searchResults = uiState.searchResults,
                                isSearching = uiState.isSearching,
                                wordCloudWords = uiState.wordCloudWords,
                                wordCloudGeneration = uiState.wordCloudGeneration,
                                wordOfTheDay = wotd,
                                isWotdBookmarked = wotd != null && savedWordKeys.contains(wotd.word.lowercase()),
                                pronunciationStyle = preferences.pronunciationStyle,
                                stats = uiState.stats,
                                onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                                onOpenWord = { openWord(it) },
                                onSpeakWord = { viewModel.speakWord(it) },
                                onToggleWotdBookmark = { viewModel.toggleBookmark(it) },
                                onOpenWotdArchive = { overlayStack.add(OverlayRoute.WotdArchive) },
                                onShuffleCloud = { viewModel.shuffleWordCloud() },
                            )
                        }
                        FlosimNavTab.SEARCH -> {
                            SearchScreen(
                                lookupMode = uiState.lookupMode,
                                query = uiState.searchQuery,
                                searchByMeaning = uiState.searchByMeaning,
                                results = uiState.searchResults,
                                isSearching = uiState.isSearching,
                                recentHistory = searchHistory,
                                pronunciationStyle = preferences.pronunciationStyle,
                                onQueryChange = { viewModel.onSearchQueryChange(it) },
                                onToggleSearchByMeaning = { viewModel.onToggleSearchByMeaning(it) },
                                onWordSelected = { openWord(it) },
                                onRemoveHistory = { viewModel.removeHistoryItem(it) },
                                onClearHistory = { viewModel.clearHistory() },
                            )
                        }
                        FlosimNavTab.GAMES -> {
                            StudyScreen(
                                source = uiState.studySource,
                                isLoading = uiState.isLoadingStudy,
                                flashcards = uiState.flashcards,
                                flashcardIndex = uiState.flashcardIndex,
                                flashcardFlipped = uiState.flashcardFlipped,
                                flashcardKnownCount = uiState.flashcardKnownCount,
                                quizQuestions = uiState.quizQuestions,
                                quizIndex = uiState.quizIndex,
                                quizSelectedOption = uiState.quizSelectedOption,
                                quizScore = uiState.quizScore,
                                quizFinished = uiState.quizFinished,
                                savedWordKeys = savedWordKeys,
                                onSelectSource = { viewModel.selectStudySource(it) },
                                onFlipFlashcard = { viewModel.flipFlashcard() },
                                onAnswerFlashcard = { viewModel.answerFlashcard(it) },
                                onRestartFlashcards = { viewModel.restartFlashcards() },
                                onSelectQuizOption = { viewModel.selectQuizOption(it) },
                                onNextQuizQuestion = { viewModel.nextQuizQuestion() },
                                onRestartQuiz = { viewModel.restartQuiz() },
                                onSpeakWord = { viewModel.speakWord(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                onOpenWord = { openWord(it) },
                            )
                        }
                        FlosimNavTab.SAVED -> {
                            SavedScreen(
                                savedWords = savedWords,
                                searchHistory = searchHistory,
                                onWordClick = { openWord(it) },
                                onSpeakWord = { viewModel.speakWord(it) },
                                onRemoveSaved = { viewModel.removeSavedWord(it) },
                                onRemoveHistory = { viewModel.removeHistoryItem(it) },
                                onClearHistory = { viewModel.clearHistory() },
                                onStudySavedWords = {
                                    viewModel.selectStudySource(StudyDeckSource.SAVED_WORDS)
                                    currentTab = FlosimNavTab.GAMES
                                },
                            )
                        }
                        FlosimNavTab.SETTINGS -> {
                            SettingsScreen(
                                preferences = preferences,
                                stats = uiState.stats,
                                onSetPronunciationStyle = { viewModel.setPronunciationStyle(it) },
                                onSetTtsAccent = { viewModel.setTtsAccent(it) },
                                onSetWotdNotification = { enabled, hour, minute ->
                                    viewModel.setWotdNotification(enabled, hour, minute)
                                    if (enabled) {
                                        WotdNotificationScheduler.scheduleDaily(context, hour, minute)
                                    } else {
                                        WotdNotificationScheduler.cancelDaily(context)
                                    }
                                },
                                onSendTestNotification = {
                                    uiState.wordOfTheDay?.let { word ->
                                        WotdNotificationScheduler.showNotification(context, word)
                                    }
                                },
                                onSetDarkMode = { viewModel.setDarkModePreference(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}
