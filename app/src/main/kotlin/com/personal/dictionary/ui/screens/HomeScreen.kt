package com.personal.dictionary.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.FlosimRectChip
import com.personal.dictionary.ui.components.FlosimSearchInputBar
import com.personal.dictionary.ui.components.PhoneticRespellingText
import com.personal.dictionary.ui.components.WordCloudPacker
import com.personal.dictionary.ui.components.springClickable
import com.personal.dictionary.ui.theme.FlosimAccentGold
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Rotates a composable 90 degrees clockwise AND swaps its measured width and height
 * so vertical words pack tightly alongside horizontal words without overlap.
 */
private fun Modifier.verticalWordClockwise(): Modifier = this
    .layout { measurable, constraints ->
        val placeable = measurable.measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = constraints.maxHeight,
                minHeight = 0,
                maxHeight = constraints.maxWidth,
            )
        )
        layout(placeable.height, placeable.width) {
            placeable.place(
                x = -(placeable.width - placeable.height) / 2,
                y = (placeable.width - placeable.height) / 2,
            )
        }
    }
    .rotate(90f)

private data class CloudWordSpec(
    val rawWord: String,
    val displayText: String,
    val fontSize: TextUnit,
    val fontWeight: FontWeight,
    val vertical: Boolean,
    val alphaTone: Float,
    val highlightBlue: Boolean,
)

@Composable
fun HomeScreen(
    lookupMode: LookupMode,
    searchQuery: String,
    searchByDescription: Boolean,
    searchResults: List<WordSummary>,
    isSearching: Boolean,
    wordCloudWords: List<WordSummary>,
    wordCloudGeneration: Int,
    wordOfTheDay: WordSummary?,
    isWotdBookmarked: Boolean,
    pronunciationStyle: PronunciationStyle,
    stats: DictionaryStats?,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearchByDescription: (Boolean) -> Unit,
    onOpenWord: (String) -> Unit,
    onSpeakWord: (String) -> Unit,
    onToggleWotdBookmark: (WordSummary) -> Unit,
    onOpenWotdArchive: () -> Unit,
    onShuffleCloud: () -> Unit,
) {
    val bg = MaterialTheme.colorScheme.background
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        // Sharp bordered search input directly beneath the top bar
        FlosimSearchInputBar(
            query = searchQuery,
            placeholder = when {
                searchByDescription -> "describe a word (e.g. smell of rain)"
                lookupMode == LookupMode.THESAURUS -> "enter a word for synonyms"
                else -> "enter a word to find"
            },
            onQueryChange = onSearchQueryChange,
            onSubmit = {
                val first = searchResults.firstOrNull()
                if (first != null) {
                    onOpenWord(first.word)
                } else if (searchQuery.isNotBlank() && !searchByDescription) {
                    onOpenWord(searchQuery.trim())
                }
            },
        )

        // Compact rectangular mode switch: Words vs By Description
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlosimRectChip(
                label = "Words",
                selected = !searchByDescription,
                onClick = { onToggleSearchByDescription(false) },
            )
            FlosimRectChip(
                label = "By Description",
                selected = searchByDescription,
                onClick = { onToggleSearchByDescription(true) },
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

        // Smooth transition between live search list and dense 2D packed typographic word cloud
        AnimatedContent(
            targetState = searchQuery.isNotBlank(),
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 16 })
                    .togetherWith(fadeOut(tween(150)))
            },
            label = "home_search_vs_cloud",
        ) { showingSearchResults ->
            if (showingSearchResults) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    if (!isSearching && searchResults.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "No matches for \"$searchQuery\"",
                                    color = muted,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                if (!searchByDescription) {
                                    FlosimRectChip(
                                        label = "Search by Description instead",
                                        selected = true,
                                        onClick = { onToggleSearchByDescription(true) },
                                    )
                                } else {
                                    Text(
                                        text = "Try 2–4 key words from the meaning (e.g. \"obsessive romantic infatuation\").",
                                        color = muted.copy(alpha = 0.8f),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    } else {
                        items(searchResults, key = { it.id }) { item ->
                            InlineResultRow(
                                item = item,
                                pronunciationStyle = pronunciationStyle,
                                onClick = { onOpenWord(item.word) },
                            )
                            HorizontalDivider(color = hairline.copy(alpha = 0.6f))
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Dense 2D-packed typographic word cloud filling the canvas cleanly
                    item {
                        DenseTypographicWordCloud(
                            words = wordCloudWords,
                            generation = wordCloudGeneration,
                            thesaurusAccent = lookupMode == LookupMode.THESAURUS,
                            onWordClick = onOpenWord,
                            onShuffle = onShuffleCloud,
                        )
                    }

                    // Compact pitch-black Word of the Day panel right below
                    if (wordOfTheDay != null) {
                        item {
                            FlosimWordOfTheDayPanel(
                                word = wordOfTheDay,
                                isBookmarked = isWotdBookmarked,
                                pronunciationStyle = pronunciationStyle,
                                onOpenWord = { onOpenWord(wordOfTheDay.word) },
                                onSpeak = { onSpeakWord(wordOfTheDay.word) },
                                onToggleBookmark = { onToggleWotdBookmark(wordOfTheDay) },
                                onOpenArchive = onOpenWotdArchive,
                            )
                        }
                    }

                    // Offline Lexicon Footer
                    if (stats != null) {
                        item {
                            val nf = NumberFormat.getIntegerInstance()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${nf.format(stats.wordCount)} offline words • ${nf.format(stats.definitionCount)} definitions",
                                    color = muted.copy(alpha = 0.72f),
                                    fontSize = 12.sp,
                                )
                                Text(
                                    text = "100% OFFLINE",
                                    color = FlosimThesaurusBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val FALLBACK_CLOUD_WORDS = listOf(
    "ephemeral", "serendipity", "ubiquitous", "eloquent", "mellifluous",
    "perspicacious", "imprimis", "labyrinthine", "resplendent", "halcyon",
    "laconic", "ebullient", "alacrity", "sanguine", "quixotic",
    "sonorous", "equanimity", "zephyr", "magnanimous", "ineffable",
    "candor", "clarity", "vivid", "lucid", "spark", "apex", "rift",
    "glyph", "prism", "vigor", "mirth", "plume", "ember", "crest",
    "pulse", "haven", "quest", "forge", "gleam", "zenith", "myriad",
    "ethereal", "panache", "verve", "pithy", "acumen", "nuance",
    "lithe", "noble", "brisk", "agile", "fable", "echo", "nova", "aura"
)

@Composable
private fun DenseTypographicWordCloud(
    words: List<WordSummary>,
    generation: Int,
    thesaurusAccent: Boolean,
    onWordClick: (String) -> Unit,
    onShuffle: () -> Unit,
) {
    val primaryText = MaterialTheme.colorScheme.onBackground
    val density = LocalDensity.current

    val specs = remember(words, generation, thesaurusAccent) {
        val rawPool = if (words.size >= 24) {
            words.map { it.word }
        } else {
            (words.map { it.word } + FALLBACK_CLOUD_WORDS).distinctBy { it.lowercase() }
        }.take(54)

        // Separate longer impactful words (for big hero/large slots) and shorter words (for tight gap-fillers)
        val mediumLong = rawPool.filter { it.length >= 6 }
        val shortFillers = rawPool.filter { it.length <= 7 }
        val orderedWords = (mediumLong.take(26) + shortFillers + rawPool)
            .distinctBy { it.lowercase() }
            .take(52)

        orderedWords.mapIndexed { idx, word ->
            val tier = when {
                idx < 6 -> 0   // Hero words (33–38sp)
                idx < 17 -> 1  // Large words (25–30sp)
                idx < 33 -> 2  // Medium words (19–23sp)
                else -> 3      // Compact gap-fillers (15–18sp)
            }
            val fontSize = when (tier) {
                0 -> (38 - (idx % 3) * 2).sp
                1 -> (30 - (idx % 4) * 1.5f).sp
                2 -> (23 - (idx % 4) * 1.2f).sp
                else -> (18 - (idx % 3) * 1.2f).sp
            }
            // ~38% vertical words interleaved across all tiers for iconic flosim.net texture
            val isVertical = when (tier) {
                0 -> idx == 1 || idx == 4
                1 -> idx % 3 == 0
                2 -> idx % 3 == 1
                else -> idx % 3 == 2
            }
            val display = when ((idx + generation) % 5) {
                0 -> word.uppercase()
                1, 2 -> word.lowercase()
                3 -> word.replaceFirstChar { it.uppercase() }
                else -> word.lowercase()
            }
            val weight = when {
                tier == 0 && idx % 2 == 0 -> FontWeight.Light
                tier == 0 -> FontWeight.Normal
                idx % 4 == 0 -> FontWeight.Normal
                else -> FontWeight.Light
            }
            val alphaTone = when (tier) {
                0 -> 1.0f
                1 -> if (idx % 2 == 0) 0.94f else 0.84f
                2 -> if (idx % 2 == 0) 0.82f else 0.72f
                else -> if (idx % 2 == 0) 0.72f else 0.60f
            }
            val highlightBlue = thesaurusAccent && (idx == 0 || idx == 3 || idx == 9 || idx == 15)

            CloudWordSpec(
                rawWord = word,
                displayText = display,
                fontSize = fontSize,
                fontWeight = weight,
                vertical = isVertical,
                alphaTone = alphaTone,
                highlightBlue = highlightBlue,
            )
        }
    }

    val spinRotation by animateFloatAsState(
        targetValue = generation * 360f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "shuffle_spin",
    )

    val maxCloudHeightPx = with(density) { 540.dp.roundToPx() }
    val gapPx = with(density) { 4.dp.roundToPx() }
    val stepPx = with(density) { 5.dp.roundToPx() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Layout(
            modifier = Modifier.fillMaxWidth(),
            content = {
                specs.forEachIndexed { idx, spec ->
                    PackedCloudWordItem(
                        spec = spec,
                        baseColor = primaryText,
                        staggerIndex = idx,
                        generation = generation,
                        onClick = { onWordClick(spec.rawWord) },
                    )
                }
            },
        ) { measurables, constraints ->
            val maxWidth = constraints.maxWidth
            val unconstrained = Constraints(
                minWidth = 0,
                maxWidth = maxWidth,
                minHeight = 0,
                maxHeight = maxCloudHeightPx,
            )
            val placeables = measurables.map { it.measure(unconstrained) }
            val boxes = placeables.map { WordCloudPacker.BoxSize(it.width, it.height) }

            val packed = WordCloudPacker.pack(
                items = boxes,
                containerWidth = maxWidth,
                maxHeight = maxCloudHeightPx,
                gapPx = gapPx,
                stepPx = stepPx,
                seed = generation,
            )

            val finalHeight = packed.totalHeight.coerceAtLeast(with(density) { 260.dp.roundToPx() })
            layout(maxWidth, finalHeight) {
                for (p in packed.placements) {
                    placeables[p.index].placeRelative(p.x, p.y)
                }
            }
        }

        // Subtle animated shuffle control right underneath the dense cloud
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, end = 2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .springClickable(scaleDown = 0.92f, onClick = onShuffle)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Shuffle words",
                    tint = FlosimThesaurusBlue,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = spinRotation },
                )
                Text(
                    text = "shuffle words",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun PackedCloudWordItem(
    spec: CloudWordSpec,
    baseColor: Color,
    staggerIndex: Int,
    generation: Int,
    onClick: () -> Unit,
) {
    val inPreview = LocalInspectionMode.current
    val alphaAnim = remember(generation) { Animatable(if (inPreview) 1f else 0f) }
    val scaleAnim = remember(generation) { Animatable(if (inPreview) 1f else 0.88f) }

    LaunchedEffect(generation, spec.rawWord) {
        if (inPreview) return@LaunchedEffect
        delay((staggerIndex * 14L).coerceAtMost(420L))
        launch { alphaAnim.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
        launch {
            scaleAnim.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    val color = if (spec.highlightBlue) {
        FlosimThesaurusBlue
    } else {
        baseColor.copy(alpha = spec.alphaTone)
    }

    val tightStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = spec.fontSize,
        lineHeight = spec.fontSize,
        fontWeight = spec.fontWeight,
        color = color,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )

    val baseModifier = if (spec.vertical) {
        Modifier.verticalWordClockwise()
    } else {
        Modifier
    }

    Text(
        text = spec.displayText,
        style = tightStyle,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = baseModifier
            .graphicsLayer {
                alpha = alphaAnim.value
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .springClickable(scaleDown = 0.92f, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 1.dp),
    )
}

@Composable
private fun FlosimWordOfTheDayPanel(
    word: WordSummary,
    isBookmarked: Boolean,
    pronunciationStyle: PronunciationStyle,
    onOpenWord: () -> Unit,
    onSpeak: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenArchive: () -> Unit,
) {
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    val border = MaterialTheme.colorScheme.outlineVariant
    val panelBg = MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(panelBg, RoundedCornerShape(3.dp))
            .border(1.dp, border, RoundedCornerShape(3.dp))
            .springClickable(scaleDown = 0.98f, onClick = onOpenWord)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "WORD OF THE DAY",
                    color = FlosimAccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                )
                Text(
                    text = today.uppercase(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onSpeak, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Pronounce word of the day",
                        tint = FlosimThesaurusBlue,
                        modifier = Modifier.size(21.dp),
                    )
                }
                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Save word",
                        tint = if (isBookmarked) FlosimAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = word.word,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Light,
            )
            Text(
                text = word.primaryPos,
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = FlosimAccentGold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        if (pronunciationStyle == PronunciationStyle.IPA && !word.ipa.isNullOrBlank()) {
            Text(
                text = word.ipa,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 16.sp,
            )
        } else if (!word.phonetic.isNullOrBlank()) {
            PhoneticRespellingText(
                phonetic = word.phonetic,
                baseColor = MaterialTheme.colorScheme.onSurfaceVariant,
                stressColor = MaterialTheme.colorScheme.primary,
                fontSizeSp = 16f,
            )
        }

        Text(
            text = word.shortDef,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Tap for full definition & synonyms",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
            Text(
                text = "ARCHIVE →",
                color = FlosimThesaurusBlue,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier
                    .clickable(onClick = onOpenArchive)
                    .padding(vertical = 2.dp, horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun InlineResultRow(
    item: WordSummary,
    pronunciationStyle: PronunciationStyle,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = item.word,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = item.primaryPos,
                style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic),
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
                    fontSizeSp = 13.5f,
                    showBrackets = false,
                )
            }
        }
        Text(
            text = item.shortDef,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
