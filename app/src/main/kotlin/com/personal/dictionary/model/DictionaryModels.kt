package com.personal.dictionary.model

import java.time.LocalDate

enum class LookupMode {
    DICTIONARY,
    THESAURUS,
}

enum class PronunciationStyle {
    PHONETIC_RESPELLING, // Dictionary.com style: ih-FEM-er-uhl
    IPA,                 // International Phonetic Alphabet: /ɪˈfɛm.ər.əl/
    BOTH,                // Show both phonetic respelling + IPA
}

data class WordSummary(
    val id: Long,
    val word: String,
    val phonetic: String?,
    val ipa: String?,
    val primaryPos: String,
    val shortDef: String,
    val frequency: Int = 0,
)

data class DefinitionSense(
    val id: Long,
    val pos: String,
    val senseOrder: Int,
    val definition: String,
    val examples: List<String>,
    val synonyms: List<String>,
    val antonyms: List<String>,
)

data class WordDetail(
    val id: Long,
    val word: String,
    val phonetic: String?,
    val ipa: String?,
    val primaryPos: String,
    val shortDef: String,
    val definitionsByPos: Map<String, List<DefinitionSense>>,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val relatedWords: List<String>,
    val isBookmarked: Boolean = false,
)

data class WordOfTheDayEntry(
    val date: LocalDate,
    val word: WordSummary,
    val isToday: Boolean,
)

data class SavedWordItem(
    val word: String,
    val phonetic: String?,
    val primaryPos: String,
    val shortDef: String,
    val savedAtMillis: Long,
    val masteryLevel: Int = 0, // 0 = new, 1 = learning, 2 = mastered
)

data class SearchHistoryItem(
    val word: String,
    val searchedAtMillis: Long,
)

data class QuizQuestion(
    val word: WordSummary,
    val promptDefinition: String,
    val options: List<String>,
    val correctAnswer: String,
)

enum class StudyDeckSource {
    WORD_OF_THE_DAY,
    SAVED_WORDS,
    MIXED_VOCABULARY,
}

data class UserPreferences(
    val pronunciationStyle: PronunciationStyle = PronunciationStyle.PHONETIC_RESPELLING,
    val wotdNotificationEnabled: Boolean = false,
    val wotdNotificationHour: Int = 8,
    val wotdNotificationMinute: Int = 30,
    val ttsAccent: TtsAccent = TtsAccent.US,
    val darkModePreference: Int = 0, // 0 = Dark (Black), 1 = Light, 2 = System
    val tapWordsInDefinitions: Boolean = true,
    val showUsageInSentence: Boolean = true,
)

enum class TtsAccent(val label: String) {
    US("American (US)"),
    UK("British (UK)"),
}

data class DictionaryStats(
    val wordCount: Int,
    val definitionCount: Int,
    val wotdCount: Int,
)
