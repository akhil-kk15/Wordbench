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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.FlosimSearchInputBar
import com.personal.dictionary.ui.components.PhoneticRespellingText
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

@Composable
fun HomeScreen(
    lookupMode: LookupMode,
    searchQuery: String,
    searchResults: List<WordSummary>,
    isSearching: Boolean,
    wordCloudWords: List<WordSummary>,
    wordCloudGeneration: Int,
    wordOfTheDay: WordSummary?,
    isWotdBookmarked: Boolean,
    pronunciationStyle: PronunciationStyle,
    stats: DictionaryStats?,
    onSearchQueryChange: (String) -> Unit,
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
            placeholder = if (lookupMode == LookupMode.THESAURUS) {
                "enter a word for synonyms"
            } else {
                "enter a word to find"
            },
            onQueryChange = onSearchQueryChange,
            onSubmit = {
                val first = searchResults.firstOrNull()
                if (first != null) {
                    onOpenWord(first.word)
                } else if (searchQuery.isNotBlank()) {
                    onOpenWord(searchQuery.trim())
                }
            },
        )

        if (isSearching) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = FlosimThesaurusBlue,
            )
        }

        // Smooth transition between live search list and kinetic typographic word cloud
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
                            Text(
                                text = "No matches for \"$searchQuery\"",
                                color = muted,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(16.dp),
                            )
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
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Expanded 22-Word Large Typographic Mosaic with staggered entrance animations
                    item {
                        TypographicWordCloud(
                            words = wordCloudWords,
                            generation = wordCloudGeneration,
                            accentBlue = lookupMode == LookupMode.THESAURUS,
                            onWordClick = onOpenWord,
                            onShuffle = onShuffleCloud,
                        )
                    }

                    // Compact pitch-black Word of the Day panel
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

@Composable
private fun TypographicWordCloud(
    words: List<WordSummary>,
    generation: Int,
    accentBlue: Boolean,
    onWordClick: (String) -> Unit,
    onShuffle: () -> Unit,
) {
    val fallbacks = listOf(
        "ephemeral", "serendipity", "ubiquitous", "eloquent", "mellifluous",
        "perspicacious", "imprimis", "labyrinthine", "resplendent", "halcyon",
        "laconic", "verisimilitude", "ebullient", "alacrity", "sanguine",
        "quixotic", "luminescent", "sonorous", "equanimity", "zephyr",
        "magnanimous", "ineffable"
    )
    fun w(idx: Int): String = words.getOrNull(idx)?.word ?: fallbacks[idx % fallbacks.size]

    val primaryText = MaterialTheme.colorScheme.onBackground
    val secondaryText = primaryText.copy(alpha = 0.82f)
    val tertiaryText = primaryText.copy(alpha = 0.65f)
    val accentTint = if (accentBlue) FlosimThesaurusBlue else primaryText

    val spinRotation by animateFloatAsState(
        targetValue = generation * 360f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "shuffle_spin",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // BAND 1 (13 bold interlocking horizontal + vertical words)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // LEFT VERTICAL COLUMN
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    AnimatedVerticalWord(
                        text = w(0).lowercase(),
                        fontSize = 33.sp,
                        color = primaryText,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 0,
                        generation = generation,
                        onClick = { onWordClick(w(0)) },
                    )
                    AnimatedVerticalWord(
                        text = w(1).lowercase(),
                        fontSize = 23.sp,
                        color = secondaryText,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 1,
                        generation = generation,
                        onClick = { onWordClick(w(1)) },
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(start = 2.dp),
                ) {
                    AnimatedVerticalWord(
                        text = w(7).lowercase(),
                        fontSize = 17.sp,
                        color = tertiaryText,
                        fontWeight = FontWeight.Normal,
                        staggerIndex = 7,
                        generation = generation,
                        onClick = { onWordClick(w(7)) },
                    )
                    AnimatedVerticalWord(
                        text = w(8).lowercase(),
                        fontSize = 19.sp,
                        color = secondaryText,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 8,
                        generation = generation,
                        onClick = { onWordClick(w(8)) },
                    )
                }
            }

            Spacer(Modifier.width(6.dp))

            // CENTER HORIZONTAL HERO STACK + LOWER VERTICAL PAIR
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AnimatedHorizontalWord(
                    text = w(2).uppercase(),
                    fontSize = 30.sp,
                    color = accentTint,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 2,
                    generation = generation,
                    onClick = { onWordClick(w(2)) },
                )
                AnimatedHorizontalWord(
                    text = w(3).lowercase(),
                    fontSize = 27.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 3,
                    generation = generation,
                    onClick = { onWordClick(w(3)) },
                )
                AnimatedHorizontalWord(
                    text = w(4).lowercase(),
                    fontSize = 19.sp,
                    color = tertiaryText,
                    fontWeight = FontWeight.Normal,
                    staggerIndex = 4,
                    generation = generation,
                    onClick = { onWordClick(w(4)) },
                )
                Spacer(Modifier.height(2.dp))
                AnimatedHorizontalWord(
                    text = w(5).uppercase(),
                    fontSize = 31.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Normal,
                    staggerIndex = 5,
                    generation = generation,
                    onClick = { onWordClick(w(5)) },
                )
                AnimatedHorizontalWord(
                    text = w(6).lowercase(),
                    fontSize = 36.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 6,
                    generation = generation,
                    onClick = { onWordClick(w(6)) },
                )

                Spacer(Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(start = 4.dp),
                ) {
                    AnimatedVerticalWord(
                        text = w(9).replaceFirstChar { it.uppercase() },
                        fontSize = 22.sp,
                        color = secondaryText,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 9,
                        generation = generation,
                        onClick = { onWordClick(w(9)) },
                    )
                    AnimatedVerticalWord(
                        text = w(10).lowercase(),
                        fontSize = 27.sp,
                        color = primaryText,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 10,
                        generation = generation,
                        onClick = { onWordClick(w(10)) },
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // RIGHT VERTICAL EDGE COLUMN
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(top = 18.dp),
            ) {
                AnimatedVerticalWord(
                    text = w(11).uppercase(),
                    fontSize = 17.sp,
                    color = secondaryText,
                    fontWeight = FontWeight.Normal,
                    staggerIndex = 11,
                    generation = generation,
                    onClick = { onWordClick(w(11)) },
                )
                AnimatedVerticalWord(
                    text = w(12).uppercase(),
                    fontSize = 21.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 12,
                    generation = generation,
                    onClick = { onWordClick(w(12)) },
                )
            }
        }

        // BAND 2 (9 additional bold words creating a full, lush editorial canvas)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left horizontal stack
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AnimatedHorizontalWord(
                    text = w(13).uppercase(),
                    fontSize = 27.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 13,
                    generation = generation,
                    onClick = { onWordClick(w(13)) },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    AnimatedHorizontalWord(
                        text = w(14).lowercase(),
                        fontSize = 31.sp,
                        color = accentTint,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 14,
                        generation = generation,
                        onClick = { onWordClick(w(14)) },
                    )
                    AnimatedHorizontalWord(
                        text = w(15).lowercase(),
                        fontSize = 18.sp,
                        color = tertiaryText,
                        fontWeight = FontWeight.Normal,
                        staggerIndex = 15,
                        generation = generation,
                        onClick = { onWordClick(w(15)) },
                    )
                }
                AnimatedHorizontalWord(
                    text = w(16).replaceFirstChar { it.uppercase() },
                    fontSize = 25.sp,
                    color = secondaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 16,
                    generation = generation,
                    onClick = { onWordClick(w(16)) },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedHorizontalWord(
                        text = w(17).uppercase(),
                        fontSize = 22.sp,
                        color = primaryText,
                        fontWeight = FontWeight.Normal,
                        staggerIndex = 17,
                        generation = generation,
                        onClick = { onWordClick(w(17)) },
                    )
                    AnimatedHorizontalWord(
                        text = w(18).lowercase(),
                        fontSize = 20.sp,
                        color = tertiaryText,
                        fontWeight = FontWeight.Light,
                        staggerIndex = 18,
                        generation = generation,
                        onClick = { onWordClick(w(18)) },
                    )
                }
                AnimatedHorizontalWord(
                    text = w(19).lowercase(),
                    fontSize = 29.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 19,
                    generation = generation,
                    onClick = { onWordClick(w(19)) },
                )
            }

            Spacer(Modifier.width(8.dp))

            // Right dual vertical anchors
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top,
            ) {
                AnimatedVerticalWord(
                    text = w(20).lowercase(),
                    fontSize = 24.sp,
                    color = secondaryText,
                    fontWeight = FontWeight.Light,
                    staggerIndex = 20,
                    generation = generation,
                    onClick = { onWordClick(w(20)) },
                )
                AnimatedVerticalWord(
                    text = w(21).uppercase(),
                    fontSize = 19.sp,
                    color = primaryText,
                    fontWeight = FontWeight.Normal,
                    staggerIndex = 21,
                    generation = generation,
                    onClick = { onWordClick(w(21)) },
                )
            }
        }

        // Animated shuffle trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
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
private fun AnimatedHorizontalWord(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight,
    staggerIndex: Int,
    generation: Int,
    onClick: () -> Unit,
) {
    val alphaAnim = remember(generation) { Animatable(0f) }
    val slideAnim = remember(generation) { Animatable(18f) }
    val scaleAnim = remember(generation) { Animatable(0.93f) }

    LaunchedEffect(generation, text) {
        delay((staggerIndex * 24L).coerceAtMost(420L))
        launch { alphaAnim.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch {
            slideAnim.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
        launch {
            scaleAnim.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    Text(
        text = text,
        fontSize = fontSize,
        lineHeight = (fontSize.value + 4f).sp,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .graphicsLayer {
                alpha = alphaAnim.value
                translationY = slideAnim.value
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .springClickable(scaleDown = 0.93f, onClick = onClick)
            .padding(vertical = 1.dp),
    )
}

@Composable
private fun AnimatedVerticalWord(
    text: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight,
    staggerIndex: Int,
    generation: Int,
    onClick: () -> Unit,
) {
    val alphaAnim = remember(generation) { Animatable(0f) }
    val slideAnim = remember(generation) { Animatable(-16f) }
    val scaleAnim = remember(generation) { Animatable(0.93f) }

    LaunchedEffect(generation, text) {
        delay((staggerIndex * 24L).coerceAtMost(420L))
        launch { alphaAnim.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
        launch {
            slideAnim.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
        launch {
            scaleAnim.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    Text(
        text = text,
        fontSize = fontSize,
        color = color,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
            .verticalWordClockwise()
            .graphicsLayer {
                alpha = alphaAnim.value
                translationX = slideAnim.value
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .springClickable(scaleDown = 0.93f, onClick = onClick)
            .padding(horizontal = 2.dp),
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
