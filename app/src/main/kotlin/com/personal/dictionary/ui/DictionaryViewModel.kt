package com.personal.dictionary.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personal.dictionary.audio.PronunciationSpeaker
import com.personal.dictionary.data.DictionaryRepository
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.QuizQuestion
import com.personal.dictionary.model.SavedWordItem
import com.personal.dictionary.model.SearchHistoryItem
import com.personal.dictionary.model.StudyDeckSource
import com.personal.dictionary.model.TtsAccent
import com.personal.dictionary.model.UserPreferences
import com.personal.dictionary.model.WordDetail
import com.personal.dictionary.model.WordOfTheDayEntry
import com.personal.dictionary.model.WordSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DictionaryUiState(
    val isInitializing: Boolean = true,
    val initError: String? = null,
    val lookupMode: LookupMode = LookupMode.DICTIONARY,
    val stats: DictionaryStats? = null,
    val wordOfTheDay: WordSummary? = null,
    val wotdArchive: List<WordOfTheDayEntry> = emptyList(),
    val wordCloudWords: List<WordSummary> = emptyList(),
    val wordCloudGeneration: Int = 0,
    // Search state
    val searchQuery: String = "",
    val searchByMeaning: Boolean = false,
    val searchResults: List<WordSummary> = emptyList(),
    val isSearching: Boolean = false,
    // Word Detail state
    val currentWordDetail: WordDetail? = null,
    val isLoadingDetail: Boolean = false,
    val detailNotFoundWord: String? = null,
    // Word Games state (Flashcards, Quiz & Scramble)
    val studySource: StudyDeckSource = StudyDeckSource.WORD_OF_THE_DAY,
    val flashcards: List<WordSummary> = emptyList(),
    val flashcardIndex: Int = 0,
    val flashcardFlipped: Boolean = false,
    val flashcardKnownCount: Int = 0,
    val quizQuestions: List<QuizQuestion> = emptyList(),
    val quizIndex: Int = 0,
    val quizSelectedOption: String? = null,
    val quizScore: Int = 0,
    val quizFinished: Boolean = false,
    val isLoadingStudy: Boolean = false,
)

class DictionaryViewModel(
    private val repository: DictionaryRepository,
    private val speaker: PronunciationSpeaker,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DictionaryUiState())
    val uiState: StateFlow<DictionaryUiState> = _uiState.asStateFlow()

    val savedWords: StateFlow<List<SavedWordItem>> = repository.savedWords
    val savedWordKeys: StateFlow<Set<String>> = repository.savedWordKeys
    val searchHistory: StateFlow<List<SearchHistoryItem>> = repository.searchHistory
    val preferences: StateFlow<UserPreferences> = repository.preferences
    val isSpeaking: StateFlow<Boolean> = speaker.isSpeaking

    private var searchJob: Job? = null

    init {
        speaker.setAccent(repository.preferences.value.ttsAccent)
        initializeDictionary()
    }

    private fun initializeDictionary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitializing = true, initError = null) }
            runCatching {
                repository.initialize()
                val stats = repository.getStats()
                val wotd = repository.getWordOfTheDay()
                val archive = repository.getWordOfTheDayArchive(days = 30)
                val cloud = repository.getWordCloudPool(count = 56)
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        stats = stats,
                        wordOfTheDay = wotd,
                        wotdArchive = archive,
                        wordCloudWords = cloud,
                        wordCloudGeneration = it.wordCloudGeneration + 1,
                    )
                }
                loadStudyDeck(StudyDeckSource.WORD_OF_THE_DAY)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isInitializing = false,
                        initError = err.message ?: "Failed to load offline dictionary",
                    )
                }
            }
        }
    }

    fun retryInit() = initializeDictionary()

    fun setLookupMode(mode: LookupMode) {
        _uiState.update { it.copy(lookupMode = mode) }
    }

    fun shuffleWordCloud() {
        viewModelScope.launch {
            val cloud = repository.getWordCloudPool(count = 56)
            if (cloud.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        wordCloudWords = cloud,
                        wordCloudGeneration = it.wordCloudGeneration + 1,
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        runSearchDebounced(query, _uiState.value.searchByMeaning)
    }

    fun onToggleSearchByMeaning(byMeaning: Boolean) {
        _uiState.update { it.copy(searchByMeaning = byMeaning) }
        runSearchDebounced(_uiState.value.searchQuery, byMeaning)
    }

    private fun runSearchDebounced(query: String, byMeaning: Boolean) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            delay(if (byMeaning) 160L else 50L)
            val results = if (byMeaning) {
                repository.searchByMeaning(trimmed, limit = 30)
            } else {
                repository.searchWords(trimmed, limit = 40)
            }
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun loadWordDetail(word: String, recordHistory: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingDetail = true, detailNotFoundWord = null)
            }
            val detail = repository.getWordDetail(word, recordHistory = recordHistory)
            _uiState.update {
                it.copy(
                    currentWordDetail = detail,
                    isLoadingDetail = false,
                    detailNotFoundWord = if (detail == null) word else null,
                )
            }
        }
    }

    fun loadRandomWord(onLoaded: (String) -> Unit) {
        viewModelScope.launch {
            val word = repository.getRandomWord(preferCurated = true)
            if (word != null) {
                onLoaded(word.word)
            }
        }
    }

    fun toggleBookmark(word: WordSummary) {
        viewModelScope.launch {
            val nowSaved = repository.toggleBookmark(word)
            _uiState.update { state ->
                val current = state.currentWordDetail
                if (current != null && current.word.equals(word.word, ignoreCase = true)) {
                    state.copy(currentWordDetail = current.copy(isBookmarked = nowSaved))
                } else {
                    state
                }
            }
        }
    }

    fun toggleBookmark(detail: WordDetail) {
        viewModelScope.launch {
            val nowSaved = repository.toggleBookmark(detail)
            _uiState.update { state ->
                val current = state.currentWordDetail
                if (current != null && current.word.equals(detail.word, ignoreCase = true)) {
                    state.copy(currentWordDetail = current.copy(isBookmarked = nowSaved))
                } else {
                    state
                }
            }
        }
    }

    fun removeSavedWord(word: String) {
        viewModelScope.launch {
            repository.removeSavedWord(word)
        }
    }

    fun removeHistoryItem(word: String) {
        viewModelScope.launch {
            repository.removeHistoryItem(word)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun speakWord(word: String, slow: Boolean = false) {
        speaker.speak(word, slow = slow)
    }

    // --- Word Games (Flashcards & Quiz) ---

    fun selectStudySource(source: StudyDeckSource) {
        loadStudyDeck(source)
    }

    fun loadStudyDeck(source: StudyDeckSource = _uiState.value.studySource) {
        viewModelScope.launch {
            _uiState.update { it.copy(studySource = source, isLoadingStudy = true) }
            val deck = repository.getFlashcardDeck(source).shuffled()
            val questions = repository.generateQuizQuestions(source, count = 10)
            _uiState.update {
                it.copy(
                    flashcards = deck,
                    flashcardIndex = 0,
                    flashcardFlipped = false,
                    flashcardKnownCount = 0,
                    quizQuestions = questions,
                    quizIndex = 0,
                    quizSelectedOption = null,
                    quizScore = 0,
                    quizFinished = false,
                    isLoadingStudy = false,
                )
            }
        }
    }

    fun flipFlashcard() {
        _uiState.update { it.copy(flashcardFlipped = !it.flashcardFlipped) }
    }

    fun answerFlashcard(known: Boolean) {
        val state = _uiState.value
        val currentCard = state.flashcards.getOrNull(state.flashcardIndex)
        if (currentCard != null && savedWordKeys.value.contains(currentCard.word.lowercase())) {
            viewModelScope.launch {
                repository.updateMastery(currentCard.word, if (known) 2 else 1)
            }
        }
        val nextIndex = state.flashcardIndex + 1
        _uiState.update {
            it.copy(
                flashcardIndex = nextIndex,
                flashcardFlipped = false,
                flashcardKnownCount = if (known) it.flashcardKnownCount + 1 else it.flashcardKnownCount,
            )
        }
    }

    fun restartFlashcards() {
        _uiState.update {
            it.copy(
                flashcards = it.flashcards.shuffled(),
                flashcardIndex = 0,
                flashcardFlipped = false,
                flashcardKnownCount = 0,
            )
        }
    }

    fun selectQuizOption(option: String) {
        val state = _uiState.value
        if (state.quizSelectedOption != null || state.quizFinished) return
        val current = state.quizQuestions.getOrNull(state.quizIndex) ?: return
        val isCorrect = option.equals(current.correctAnswer, ignoreCase = true)
        if (savedWordKeys.value.contains(current.word.word.lowercase())) {
            viewModelScope.launch {
                repository.updateMastery(current.word.word, if (isCorrect) 2 else 1)
            }
        }
        _uiState.update {
            it.copy(
                quizSelectedOption = option,
                quizScore = if (isCorrect) it.quizScore + 1 else it.quizScore,
            )
        }
    }

    fun nextQuizQuestion() {
        val state = _uiState.value
        val nextIdx = state.quizIndex + 1
        if (nextIdx >= state.quizQuestions.size) {
            _uiState.update { it.copy(quizFinished = true) }
        } else {
            _uiState.update { it.copy(quizIndex = nextIdx, quizSelectedOption = null) }
        }
    }

    fun restartQuiz() {
        viewModelScope.launch {
            val questions = repository.generateQuizQuestions(_uiState.value.studySource, count = 10)
            _uiState.update {
                it.copy(
                    quizQuestions = questions,
                    quizIndex = 0,
                    quizSelectedOption = null,
                    quizScore = 0,
                    quizFinished = false,
                )
            }
        }
    }

    // --- Preferences ---

    fun setPronunciationStyle(style: PronunciationStyle) {
        repository.setPronunciationStyle(style)
    }

    fun setTtsAccent(accent: TtsAccent) {
        repository.setTtsAccent(accent)
        speaker.setAccent(accent)
    }

    fun setWotdNotification(enabled: Boolean, hour: Int, minute: Int) {
        repository.setWotdNotification(enabled, hour, minute)
    }

    fun setDarkModePreference(mode: Int) {
        repository.setDarkModePreference(mode)
    }

    fun setTapWordsInDefinitions(enabled: Boolean) {
        repository.setTapWordsInDefinitions(enabled)
    }

    fun setShowUsageInSentence(enabled: Boolean) {
        repository.setShowUsageInSentence(enabled)
    }

    class Factory(
        private val repository: DictionaryRepository,
        private val speaker: PronunciationSpeaker,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DictionaryViewModel(repository, speaker) as T
        }
    }
}
