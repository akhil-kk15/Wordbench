package com.personal.dictionary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.personal.dictionary.ui.components.FlosimRectChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.SearchHistoryItem
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.FlosimSearchInputBar
import com.personal.dictionary.ui.components.PhoneticRespellingText
import com.personal.dictionary.ui.theme.FlosimAccentGold
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue

private val DESCRIPTION_EXAMPLES = listOf(
    "obsessive romantic infatuation",
    "smell of rain on dry soil",
    "buying books without reading",
    "platforms degrading in quality",
    "too long didn't read",
    "explain simply",
    "fear of missing out",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    lookupMode: LookupMode,
    query: String,
    searchByMeaning: Boolean,
    results: List<WordSummary>,
    isSearching: Boolean,
    recentHistory: List<SearchHistoryItem>,
    pronunciationStyle: PronunciationStyle,
    onQueryChange: (String) -> Unit,
    onToggleSearchByMeaning: (Boolean) -> Unit,
    onWordSelected: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        FlosimSearchInputBar(
            query = query,
            placeholder = when {
                searchByMeaning -> "describe a word (e.g. obsessive crush, smell of rain)"
                lookupMode == LookupMode.THESAURUS -> "enter a word for synonyms"
                else -> "enter a word to find"
            },
            onQueryChange = onQueryChange,
            onSubmit = {
                val first = results.firstOrNull()
                if (first != null) {
                    onWordSelected(first.word)
                } else if (query.isNotBlank() && !searchByMeaning) {
                    onWordSelected(query.trim())
                }
            },
            focusRequester = focusRequester,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlosimRectChip(
                label = "Words",
                selected = !searchByMeaning,
                onClick = { onToggleSearchByMeaning(false) },
            )
            FlosimRectChip(
                label = "By Description",
                selected = searchByMeaning,
                onClick = { onToggleSearchByMeaning(true) },
            )
        }

        if (isSearching) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = FlosimThesaurusBlue,
            )
        }

        if (query.isBlank()) {
            if (searchByMeaning) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(
                            text = "SEARCH BY DESCRIPTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlosimThesaurusBlue,
                        )
                    }
                    item {
                        Text(
                            text = "Describe a feeling, concept, slang term, or definition in your own words to find matching entries offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DESCRIPTION_EXAMPLES.forEach { example ->
                                FlosimRectChip(
                                    label = example,
                                    selected = false,
                                    onClick = { onQueryChange(example) },
                                )
                            }
                        }
                    }
                }
            } else if (recentHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Offline Search",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Search 211,000+ English words, modern slang, Reddit terms, and synonyms — or switch to By Description to find words from their meaning.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "RECENT SEARCHES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = onClearHistory) {
                                Text("Clear All")
                            }
                        }
                    }

                    items(recentHistory, key = { it.word.lowercase() }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onWordSelected(item.word) }
                                .padding(vertical = 11.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = item.word,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onRemoveHistory(item.word) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove from history",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        } else if (!isSearching && results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "No matches for \"$query\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (searchByMeaning) "Try 2–4 simpler keywords describing the meaning."
                        else "Check the spelling or search by description instead.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!searchByMeaning) {
                        FlosimRectChip(
                            label = "Search by Description instead",
                            selected = true,
                            onClick = { onToggleSearchByMeaning(true) },
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                items(results, key = { it.id }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onWordSelected(item.word) }
                            .padding(vertical = 11.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = item.word,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = item.primaryPos,
                                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                color = FlosimAccentGold,
                            )
                            Spacer(Modifier.weight(1f))
                            if (pronunciationStyle == PronunciationStyle.IPA && !item.ipa.isNullOrBlank()) {
                                Text(
                                    text = item.ipa,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (!item.phonetic.isNullOrBlank()) {
                                PhoneticRespellingText(
                                    phonetic = item.phonetic,
                                    fontSizeSp = 12.5f,
                                    showBrackets = false,
                                )
                            }
                        }
                        Text(
                            text = item.shortDef,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }
    }
}
