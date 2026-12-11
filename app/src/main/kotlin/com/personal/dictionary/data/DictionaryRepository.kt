package com.personal.dictionary.data

import com.personal.dictionary.model.DictionaryStats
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
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import kotlin.random.Random

object QuizQuestionBuilder {
    fun buildQuestions(
        targets: List<WordSummary>,
        distractorPool: List<WordSummary>,
        maxQuestions: Int = 10,
        random: Random = Random.Default,
    ): List<QuizQuestion> {
        if (targets.isEmpty()) return emptyList()
        val poolWords = (targets + distractorPool)
            .distinctBy { it.word.lowercase() }
        if (poolWords.size < 4) return emptyList()

        return targets.shuffled(random).take(maxQuestions).map { target ->
            val distractors = poolWords
                .filter { !it.word.equals(target.word, ignoreCase = true) }
                .shuffled(random)
                .take(3)
                .map { it.word }
            val options = (distractors + target.word).shuffled(random)
            QuizQuestion(
                word = target,
                promptDefinition = target.shortDef,
                options = options,
                correctAnswer = target.word,
            )
        }
    }
}

object PhoneticSyllableParser {
    data class SyllablePart(val text: String, val isStressed: Boolean)

    /**
     * Parses Dictionary.com-style phonetic respelling (e.g. "ih-FEM-er-uhl") into
     * syllable chunks indicating which syllable(s) carry primary stress (ALL CAPS).
     */
    fun parse(phonetic: String): List<SyllablePart> {
        if (phonetic.isBlank()) return emptyList()
        val parts = mutableListOf<SyllablePart>()
        val tokenRegex = Regex("([A-Za-z]+|[^A-Za-z]+)")
        for (match in tokenRegex.findAll(phonetic)) {
            val token = match.value
            val hasLetters = token.any { it.isLetter() }
            val isStressed = hasLetters && token.all { !it.isLetter() || it.isUpperCase() }
            parts.add(SyllablePart(token, isStressed))
        }
        return parts
    }
}

class DictionaryRepository(
    private val dictionaryDb: DictionaryDatabaseHelper,
    private val userDataDb: UserDataDatabaseHelper,
    private val preferencesRepo: PreferencesRepository,
) {
    val savedWords: StateFlow<List<SavedWordItem>> = userDataDb.savedWords
    val savedWordKeys: StateFlow<Set<String>> = userDataDb.savedWordKeys
    val searchHistory: StateFlow<List<SearchHistoryItem>> = userDataDb.searchHistory
    val preferences: StateFlow<UserPreferences> = preferencesRepo.preferences

    suspend fun initialize() {
        dictionaryDb.ensureReady()
        userDataDb.refreshAll()
    }

    suspend fun getStats(): DictionaryStats = dictionaryDb.getStats()

    suspend fun searchWords(query: String, limit: Int = 35): List<WordSummary> =
        dictionaryDb.searchWords(query, limit)

    suspend fun searchByMeaning(query: String, limit: Int = 25): List<WordSummary> =
        dictionaryDb.searchByMeaning(query, limit)

    suspend fun getWordDetail(word: String, recordHistory: Boolean = false): WordDetail? {
        val bookmarked = userDataDb.isBookmarked(word)
        val detail = dictionaryDb.getWordDetail(word, isBookmarked = bookmarked)
        if (detail != null && recordHistory) {
            userDataDb.recordSearch(detail.word)
        }
        return detail
    }

    suspend fun getWordOfTheDay(date: LocalDate = LocalDate.now()): WordSummary? =
        dictionaryDb.getWordOfTheDay(date)

    fun getWordOfTheDayBlocking(date: LocalDate = LocalDate.now()): WordSummary? =
        dictionaryDb.getWordOfTheDayBlocking(date)

    suspend fun getWordOfTheDayArchive(
        today: LocalDate = LocalDate.now(),
        days: Int = 30
    ): List<WordOfTheDayEntry> = dictionaryDb.getWordOfTheDayArchive(today, days)

    suspend fun getRandomWord(preferCurated: Boolean = true): WordSummary? =
        dictionaryDb.getRandomWord(preferCurated)

    suspend fun getWordCloudPool(count: Int = 56): List<WordSummary> =
        dictionaryDb.getWordCloudCandidates(limit = (count + 10).coerceAtLeast(60))
            .take(count)

    suspend fun toggleBookmark(word: WordSummary): Boolean =
        userDataDb.toggleBookmark(word)

    suspend fun toggleBookmark(detail: WordDetail): Boolean =
        userDataDb.toggleBookmark(
            WordSummary(
                id = detail.id,
                word = detail.word,
                phonetic = detail.phonetic,
                ipa = detail.ipa,
                primaryPos = detail.primaryPos,
                shortDef = detail.shortDef,
            )
        )

    suspend fun removeSavedWord(word: String) = userDataDb.removeSavedWord(word)

    suspend fun updateMastery(word: String, level: Int) = userDataDb.updateMastery(word, level)

    suspend fun removeHistoryItem(word: String) = userDataDb.removeHistoryItem(word)

    suspend fun clearHistory() = userDataDb.clearHistory()

    suspend fun getFlashcardDeck(source: StudyDeckSource): List<WordSummary> {
        return when (source) {
            StudyDeckSource.WORD_OF_THE_DAY -> {
                dictionaryDb.getWordOfTheDayArchive(LocalDate.now(), days = 30).map { it.word }
            }
            StudyDeckSource.SAVED_WORDS -> {
                val saved = savedWords.value
                if (saved.isEmpty()) {
                    emptyList()
                } else {
                    val fetched = dictionaryDb.getWordsByExactNames(saved.map { it.word })
                    val map = fetched.associateBy { it.word.lowercase() }
                    saved.mapNotNull { item ->
                        map[item.word.lowercase()] ?: WordSummary(
                            id = 0L,
                            word = item.word,
                            phonetic = item.phonetic,
                            ipa = null,
                            primaryPos = item.primaryPos,
                            shortDef = item.shortDef,
                        )
                    }
                }
            }
            StudyDeckSource.MIXED_VOCABULARY -> {
                dictionaryDb.getCuratedStudyPool(limit = 25)
            }
        }
    }

    suspend fun generateQuizQuestions(source: StudyDeckSource, count: Int = 10): List<QuizQuestion> {
        val targets = getFlashcardDeck(source)
        val distractorPool = dictionaryDb.getCuratedStudyPool(limit = 40)
        return QuizQuestionBuilder.buildQuestions(
            targets = targets,
            distractorPool = distractorPool,
            maxQuestions = count,
        )
    }

    fun setPronunciationStyle(style: PronunciationStyle) =
        preferencesRepo.setPronunciationStyle(style)

    fun setTtsAccent(accent: TtsAccent) =
        preferencesRepo.setTtsAccent(accent)

    fun setWotdNotification(enabled: Boolean, hour: Int, minute: Int) =
        preferencesRepo.setWotdNotification(enabled, hour, minute)

    fun setDarkModePreference(mode: Int) =
        preferencesRepo.setDarkModePreference(mode)

    fun setTapWordsInDefinitions(enabled: Boolean) =
        preferencesRepo.setTapWordsInDefinitions(enabled)

    fun setShowUsageInSentence(enabled: Boolean) =
        preferencesRepo.setShowUsageInSentence(enabled)
}
