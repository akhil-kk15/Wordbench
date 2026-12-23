package com.personal.dictionary.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.personal.dictionary.model.DefinitionSense
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.StudyDeckSource
import com.personal.dictionary.model.WordDetail
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.FlosimBottomBar
import com.personal.dictionary.ui.components.FlosimNavTab
import com.personal.dictionary.ui.components.FlosimTopBar
import com.personal.dictionary.ui.screens.HomeScreen
import com.personal.dictionary.ui.screens.StudyScreen
import com.personal.dictionary.ui.screens.WordDetailScreen
import com.personal.dictionary.ui.theme.DictionaryTheme
import com.personal.dictionary.ui.theme.ThemeMode

private val sampleWotd = WordSummary(
    id = 1L,
    word = "ephemeral",
    phonetic = "ih-FEM-er-uhl",
    ipa = "/ɪˈfɛm.ər.əl/",
    primaryPos = "adjective",
    shortDef = "Lasting a very short time; fleeting or transitory.",
)

private val sampleCloud = listOf(
    "ephemeral", "serendipity", "ubiquitous", "eloquent", "mellifluous",
    "perspicacious", "imprimis", "labyrinthine", "resplendent", "halcyon",
    "laconic", "ebullient", "alacrity", "sanguine", "quixotic",
    "sonorous", "equanimity", "zephyr", "magnanimous", "ineffable",
    "candor", "clarity", "vivid", "lucid", "spark", "apex", "rift",
    "glyph", "prism", "vigor", "mirth", "plume", "ember", "crest",
    "pulse", "haven", "quest", "forge", "gleam", "zenith", "myriad",
    "ethereal", "panache", "verve", "pithy", "acumen", "nuance",
    "lithe", "noble", "brisk", "agile", "fable"
).mapIndexed { i, w -> WordSummary(i.toLong(), w, null, null, "noun", "") }

private val sampleDetail = WordDetail(
    id = 1L,
    word = "ephemeral",
    phonetic = "ih-FEM-er-uhl",
    ipa = "/ɪˈfɛm.ər.əl/",
    primaryPos = "adjective",
    shortDef = "Lasting a very short time.",
    definitionsByPos = mapOf(
        "adjective" to listOf(
            DefinitionSense(
                id = 1L,
                pos = "adjective",
                senseOrder = 0,
                definition = "Lasting a very short time; transitory or fleeting.",
                examples = listOf("The ephemeral joys of childhood", "Autumn foliage is famously ephemeral."),
                synonyms = listOf("fleeting", "transient", "fugacious", "short-lived"),
                antonyms = listOf("permanent", "enduring"),
            )
        ),
        "noun" to listOf(
            DefinitionSense(
                id = 2L,
                pos = "noun",
                senseOrder = 1,
                definition = "Anything short-lived, such as an insect that lives only for a day in its winged form.",
                examples = emptyList(),
                synonyms = listOf("ephemeron"),
                antonyms = emptyList(),
            )
        ),
    ),
    synonyms = listOf("fleeting", "transient", "evanescent", "fugacious", "short-lived", "passing", "momentary", "brief"),
    antonyms = listOf("permanent", "enduring", "perpetual", "lasting", "eternal"),
    relatedWords = listOf("ephemerality", "ephemeron", "ephemera", "impermanent"),
    isBookmarked = true,
)

private val sampleFlashcards = listOf(
    WordSummary(1L, "serendipity", "ser-uhn-DIP-ih-tee", "/ˌsɛr.ənˈdɪp.ɪ.tiː/", "noun", "Good luck in making unexpected and fortunate discoveries."),
    WordSummary(2L, "ubiquitous", "yoo-BIK-wi-tuhs", "/juːˈbɪk.wɪ.təs/", "adjective", "Being present everywhere at once."),
    WordSummary(3L, "mellifluous", "muh-LIF-loo-uhs", "/məˈlɪf.lu.əs/", "adjective", "Pleasing and smooth to the ear."),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 860, name = "Wordbench Home")
@Composable
fun HomeScreenPreview() {
    DictionaryTheme(themeMode = ThemeMode.DARK) {
        Scaffold(
            containerColor = Color.Black,
            topBar = {
                FlosimTopBar(lookupMode = LookupMode.DICTIONARY, onSelectMode = {})
            },
            bottomBar = {
                FlosimBottomBar(activeTab = FlosimNavTab.HOME, onSelectTab = {})
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                HomeScreen(
                    lookupMode = LookupMode.DICTIONARY,
                    searchQuery = "",
                    searchByDescription = false,
                    searchResults = emptyList(),
                    isSearching = false,
                    wordCloudWords = sampleCloud,
                    wordCloudGeneration = 1,
                    wordOfTheDay = sampleWotd,
                    isWotdBookmarked = true,
                    pronunciationStyle = PronunciationStyle.PHONETIC_RESPELLING,
                    stats = DictionaryStats(211436, 276903, 788),
                    onSearchQueryChange = {},
                    onToggleSearchByDescription = {},
                    onOpenWord = {},
                    onSpeakWord = {},
                    onToggleWotdBookmark = {},
                    onOpenWotdArchive = {},
                    onShuffleCloud = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 860, name = "Wordbench Entry")
@Composable
fun WordDetailScreenPreview() {
    DictionaryTheme(themeMode = ThemeMode.DARK) {
        Scaffold(
            containerColor = Color.Black,
            topBar = {
                FlosimTopBar(lookupMode = LookupMode.DICTIONARY, onSelectMode = {})
            },
            bottomBar = {
                FlosimBottomBar(activeTab = FlosimNavTab.HOME, onSelectTab = {})
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                WordDetailScreen(
                    detail = sampleDetail,
                    lookupMode = LookupMode.DICTIONARY,
                    isLoading = false,
                    notFoundWord = null,
                    pronunciationStyle = PronunciationStyle.BOTH,
                    tapWordsInDefinitions = true,
                    showUsageInSentenceDefault = true,
                    darkThemeOverride = true,
                    onBack = {},
                    onSelectLookupMode = {},
                    onSpeak = { _, _ -> },
                    onToggleBookmark = {},
                    onChangePronunciationStyle = {},
                    onNavigateWord = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 860, name = "Wordbench Thesaurus")
@Composable
fun ThesaurusScreenPreview() {
    DictionaryTheme(themeMode = ThemeMode.DARK) {
        Scaffold(
            containerColor = Color.Black,
            topBar = {
                FlosimTopBar(lookupMode = LookupMode.THESAURUS, onSelectMode = {})
            },
            bottomBar = {
                FlosimBottomBar(activeTab = FlosimNavTab.HOME, onSelectTab = {})
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                WordDetailScreen(
                    detail = sampleDetail,
                    lookupMode = LookupMode.THESAURUS,
                    isLoading = false,
                    notFoundWord = null,
                    pronunciationStyle = PronunciationStyle.PHONETIC_RESPELLING,
                    tapWordsInDefinitions = true,
                    showUsageInSentenceDefault = true,
                    darkThemeOverride = true,
                    onBack = {},
                    onSelectLookupMode = {},
                    onSpeak = { _, _ -> },
                    onToggleBookmark = {},
                    onChangePronunciationStyle = {},
                    onNavigateWord = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 860, name = "Wordbench Games")
@Composable
fun WordGamesScreenPreview() {
    DictionaryTheme(themeMode = ThemeMode.DARK) {
        Scaffold(
            containerColor = Color.Black,
            topBar = {
                FlosimTopBar(lookupMode = LookupMode.DICTIONARY, onSelectMode = {})
            },
            bottomBar = {
                FlosimBottomBar(activeTab = FlosimNavTab.GAMES, onSelectTab = {})
            },
        ) { padding ->
            Box(Modifier.padding(padding)) {
                StudyScreen(
                    source = StudyDeckSource.WORD_OF_THE_DAY,
                    isLoading = false,
                    flashcards = sampleFlashcards,
                    flashcardIndex = 0,
                    flashcardFlipped = false,
                    flashcardKnownCount = 4,
                    quizQuestions = emptyList(),
                    quizIndex = 0,
                    quizSelectedOption = null,
                    quizScore = 0,
                    quizFinished = false,
                    savedWordKeys = setOf("serendipity"),
                    onSelectSource = {},
                    onFlipFlashcard = {},
                    onAnswerFlashcard = {},
                    onRestartFlashcards = {},
                    onSelectQuizOption = {},
                    onNextQuizQuestion = {},
                    onRestartQuiz = {},
                    onSpeakWord = {},
                    onToggleBookmark = {},
                    onOpenWord = {},
                )
            }
        }
    }
}
