package com.personal.dictionary.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.personal.dictionary.model.DefinitionSense
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.WordDetail
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.FlosimBottomBar
import com.personal.dictionary.ui.components.FlosimNavTab
import com.personal.dictionary.ui.components.FlosimTopBar
import com.personal.dictionary.ui.screens.HomeScreen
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
    "piqueria", "epithem", "weblogger", "greengill", "distinguished",
    "copouts", "imprimis", "entombed", "kelper", "Laconia",
    "transpare", "deftness", "thingliness", "ephemeral", "serendipity",
    "ubiquitous", "eloquent", "mellifluous", "halcyon", "laconic",
    "resplendent", "zephyr"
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
                definition = "Lasting a very short time.",
                examples = listOf("The autumn foliage is famously ephemeral."),
                synonyms = listOf("fleeting", "transient", "fugacious", "short-lived"),
                antonyms = listOf("permanent", "enduring"),
            )
        ),
    ),
    synonyms = listOf("fleeting", "transient", "evanescent", "fugacious", "short-lived"),
    antonyms = listOf("permanent", "enduring", "perpetual"),
    relatedWords = listOf("ephemerality", "ephemeron"),
    isBookmarked = true,
)

@Preview(showBackground = true, name = "Flosim Home - Black")
@Composable
fun HomeScreenPreview() {
    DictionaryTheme(themeMode = ThemeMode.DARK) {
        Scaffold(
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
                    searchResults = emptyList(),
                    isSearching = false,
                    wordCloudWords = sampleCloud,
                    wordCloudGeneration = 1,
                    wordOfTheDay = sampleWotd,
                    isWotdBookmarked = true,
                    pronunciationStyle = PronunciationStyle.PHONETIC_RESPELLING,
                    stats = DictionaryStats(147476, 207270, 734),
                    onSearchQueryChange = {},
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

@Preview(showBackground = true, name = "Flosim Word Detail - Black")
@Composable
fun WordDetailScreenPreview() {
    DictionaryTheme(themeMode = ThemeMode.DARK) {
        Scaffold(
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
                    pronunciationStyle = PronunciationStyle.PHONETIC_RESPELLING,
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
