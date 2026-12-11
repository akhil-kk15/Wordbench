package com.personal.dictionary.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.personal.dictionary.ui.components.springClickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.personal.dictionary.ui.components.FlosimRectChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.dictionary.data.UsageSentence
import com.personal.dictionary.data.WordUsageProvider
import com.personal.dictionary.model.DefinitionSense
import com.personal.dictionary.model.LookupMode
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.WordDetail
import com.personal.dictionary.ui.components.ClickableDefinitionText
import com.personal.dictionary.ui.components.HighlightedUsageSentenceText
import com.personal.dictionary.ui.components.PartOfSpeechBadge
import com.personal.dictionary.ui.components.PhoneticRespellingText
import com.personal.dictionary.ui.components.PronunciationKeyDialog
import com.personal.dictionary.ui.components.ThesaurusChipGroup
import com.personal.dictionary.ui.theme.AntonymChipBgDark
import com.personal.dictionary.ui.theme.AntonymChipBgLight
import com.personal.dictionary.ui.theme.AntonymChipFgDark
import com.personal.dictionary.ui.theme.AntonymChipFgLight
import com.personal.dictionary.ui.theme.FlosimAccentGold
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue
import com.personal.dictionary.ui.theme.RelatedChipBgDark
import com.personal.dictionary.ui.theme.RelatedChipBgLight
import com.personal.dictionary.ui.theme.RelatedChipFgDark
import com.personal.dictionary.ui.theme.RelatedChipFgLight
import com.personal.dictionary.ui.theme.SynonymChipBgDark
import com.personal.dictionary.ui.theme.SynonymChipBgLight
import com.personal.dictionary.ui.theme.SynonymChipFgDark
import com.personal.dictionary.ui.theme.SynonymChipFgLight

@Composable
fun WordDetailScreen(
    detail: WordDetail?,
    lookupMode: LookupMode,
    isLoading: Boolean,
    notFoundWord: String?,
    pronunciationStyle: PronunciationStyle,
    tapWordsInDefinitions: Boolean = true,
    showUsageInSentenceDefault: Boolean = true,
    darkThemeOverride: Boolean? = null,
    onBack: () -> Unit,
    onSelectLookupMode: (LookupMode) -> Unit,
    onSpeak: (String, Boolean) -> Unit,
    onToggleBookmark: (WordDetail) -> Unit,
    onChangePronunciationStyle: (PronunciationStyle) -> Unit,
    onNavigateWord: (String) -> Unit,
) {
    val context = LocalContext.current
    val isDark = darkThemeOverride ?: isSystemInDarkTheme()
    var selectedPosFilter by remember(detail?.id) { mutableStateOf<String?>(null) }
    var showPronKeyDialog by remember { mutableStateOf(false) }
    var usageExpanded by remember(detail?.id, showUsageInSentenceDefault) {
        mutableStateOf(showUsageInSentenceDefault)
    }
    val usageSentences = remember(detail?.id) {
        if (detail != null) WordUsageProvider.buildUsageSentences(detail, maxCount = 3) else emptyList()
    }

    if (showPronKeyDialog) {
        PronunciationKeyDialog(onDismiss = { showPronKeyDialog = false })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Minimal back + bookmark/share action strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = if (lookupMode == LookupMode.THESAURUS) "THESAURUS" else "DEFINITION",
                style = MaterialTheme.typography.labelMedium,
                color = if (lookupMode == LookupMode.THESAURUS) FlosimThesaurusBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f),
            )
            if (detail != null) {
                IconButton(onClick = { onToggleBookmark(detail) }) {
                    Icon(
                        imageVector = if (detail.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (detail.isBookmarked) "Remove favorite" else "Save favorite",
                        tint = if (detail.isBookmarked) FlosimAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = {
                    val shareText = buildString {
                        append(detail.word)
                        if (!detail.phonetic.isNullOrBlank()) append(" [${detail.phonetic}]")
                        append(" (${detail.primaryPos}): ")
                        append(detail.shortDef)
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share word"))
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share word",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FlosimThesaurusBlue)
                }
            }
            detail == null -> {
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
                            text = "Word not found",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (notFoundWord != null) {
                            Text(
                                text = "\"$notFoundWord\" wasn't found in the offline dictionary.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            else -> {
                val hasThesaurus = detail.synonyms.isNotEmpty() || detail.antonyms.isNotEmpty() || detail.relatedWords.isNotEmpty()
                val posList = detail.definitionsByPos.keys.toList()
                val filteredEntries = if (selectedPosFilter == null) {
                    detail.definitionsByPos.entries.toList()
                } else {
                    detail.definitionsByPos.entries.filter { it.key == selectedPosFilter }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Hero Headword + Pronunciation Showcase
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = detail.word,
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )

                            // Crisp Bordered Pronunciation Bar
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(3.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = when (styleLabel(pronunciationStyle)) {
                                            "IPA" -> "PRONUNCIATION • IPA"
                                            "BOTH" -> "PRONUNCIATION • PHONETIC & IPA"
                                            else -> "PRONUNCIATION • PHONETIC"
                                        },
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = when (pronunciationStyle) {
                                                PronunciationStyle.PHONETIC_RESPELLING -> "IPA"
                                                PronunciationStyle.BOTH -> "IPA ONLY"
                                                PronunciationStyle.IPA -> "PHONETIC"
                                            },
                                            color = FlosimThesaurusBlue,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clickable {
                                                    val next = when (pronunciationStyle) {
                                                        PronunciationStyle.PHONETIC_RESPELLING -> PronunciationStyle.BOTH
                                                        PronunciationStyle.BOTH -> PronunciationStyle.IPA
                                                        PronunciationStyle.IPA -> PronunciationStyle.PHONETIC_RESPELLING
                                                    }
                                                    onChangePronunciationStyle(next)
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp),
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = "Pronunciation guide",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { showPronKeyDialog = true },
                                        )
                                    }
                                }

                                if (!detail.phonetic.isNullOrBlank() || !detail.ipa.isNullOrBlank()) {
                                    when (pronunciationStyle) {
                                        PronunciationStyle.PHONETIC_RESPELLING -> {
                                            if (!detail.phonetic.isNullOrBlank()) {
                                                PhoneticRespellingText(
                                                    phonetic = detail.phonetic,
                                                    fontSizeSp = 22f,
                                                    baseColor = MaterialTheme.colorScheme.onBackground,
                                                    stressColor = MaterialTheme.colorScheme.primary,
                                                )
                                            } else if (!detail.ipa.isNullOrBlank()) {
                                                Text(detail.ipa, fontSize = 21.sp, color = MaterialTheme.colorScheme.onBackground)
                                            }
                                        }
                                        PronunciationStyle.IPA -> {
                                            Text(
                                                text = detail.ipa ?: detail.phonetic ?: "",
                                                fontSize = 19.sp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                        }
                                        PronunciationStyle.BOTH -> {
                                            if (!detail.phonetic.isNullOrBlank()) {
                                                PhoneticRespellingText(
                                                    phonetic = detail.phonetic,
                                                    fontSizeSp = 19f,
                                                    baseColor = MaterialTheme.colorScheme.onBackground,
                                                    stressColor = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            if (!detail.ipa.isNullOrBlank()) {
                                                Text(
                                                    text = detail.ipa,
                                                    fontSize = 15.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Tap Listen to hear offline pronunciation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                // Offline TTS Listen + Slow buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FlatActionButton(
                                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                        label = "Listen",
                                        highlighted = true,
                                        onClick = { onSpeak(detail.word, false) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    FlatActionButton(
                                        icon = Icons.Rounded.SlowMotionVideo,
                                        label = "Slow",
                                        highlighted = false,
                                        onClick = { onSpeak(detail.word, true) },
                                    )
                                }
                            }

                            // Quick inline jump pill between Dictionary & Thesaurus (syncs with top bar!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val defCount = detail.definitionsByPos.values.sumOf { it.size }
                                val relCount = detail.synonyms.size + detail.antonyms.size
                                ModeTabPill(
                                    label = "Definitions ($defCount)",
                                    selected = lookupMode == LookupMode.DICTIONARY,
                                    accentColor = MaterialTheme.colorScheme.onBackground,
                                    onClick = { onSelectLookupMode(LookupMode.DICTIONARY) },
                                    modifier = Modifier.weight(1f),
                                )
                                ModeTabPill(
                                    label = if (relCount > 0) "Thesaurus ($relCount)" else "Thesaurus",
                                    selected = lookupMode == LookupMode.THESAURUS,
                                    accentColor = FlosimThesaurusBlue,
                                    onClick = { onSelectLookupMode(LookupMode.THESAURUS) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    item(key = "detail_mode_body") {
                        AnimatedContent(
                            targetState = lookupMode,
                            transitionSpec = {
                                val dir = if (targetState == LookupMode.THESAURUS) 1 else -1
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { dir * it / 6 } +
                                    fadeIn(tween(200)))
                                    .togetherWith(
                                        slideOutHorizontally(tween(180)) { -dir * it / 8 } + fadeOut(tween(150))
                                    )
                            },
                            label = "dict_vs_thesaurus_slide",
                        ) { activeMode ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (activeMode == LookupMode.DICTIONARY) {
                                    if (posList.size > 1) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            item {
                                                FlosimRectChip(
                                                    label = "All",
                                                    selected = selectedPosFilter == null,
                                                    onClick = { selectedPosFilter = null },
                                                )
                                            }
                                            items(posList) { pos ->
                                                FlosimRectChip(
                                                    label = pos,
                                                    selected = selectedPosFilter == pos,
                                                    onClick = {
                                                        selectedPosFilter = if (selectedPosFilter == pos) null else pos
                                                    },
                                                )
                                            }
                                        }
                                    }

                                    if (usageSentences.isNotEmpty()) {
                                        UsageInSentencePanel(
                                            word = detail.word,
                                            usages = usageSentences,
                                            expanded = usageExpanded,
                                            tapWordsEnabled = tapWordsInDefinitions,
                                            onToggleExpanded = { usageExpanded = !usageExpanded },
                                            onSpeakSentence = { sentence -> onSpeak(sentence, false) },
                                            onWordClick = onNavigateWord,
                                        )
                                    }

                                    if (tapWordsInDefinitions) {
                                        Text(
                                            text = "Tap any word in a definition or example to look it up",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                        )
                                    }

                                    filteredEntries.forEach { (pos, senses) ->
                                        PosDefinitionBlock(
                                            pos = pos,
                                            senses = senses,
                                            currentWord = detail.word,
                                            tapWordsEnabled = tapWordsInDefinitions,
                                            isDark = isDark,
                                            onWordClick = onNavigateWord,
                                        )
                                    }
                                } else {
                                    if (!hasThesaurus) {
                                        Text(
                                            text = "No synonyms or antonyms recorded for \"${detail.word}\".",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 12.dp),
                                        )
                                    } else {
                                        if (detail.synonyms.isNotEmpty()) {
                                            ThesaurusBlock(
                                                title = "SYNONYMS",
                                                words = detail.synonyms,
                                                chipBg = if (isDark) SynonymChipBgDark else SynonymChipBgLight,
                                                chipFg = if (isDark) SynonymChipFgDark else SynonymChipFgLight,
                                                onWordClick = onNavigateWord,
                                            )
                                        }
                                        if (detail.antonyms.isNotEmpty()) {
                                            ThesaurusBlock(
                                                title = "ANTONYMS",
                                                words = detail.antonyms,
                                                chipBg = if (isDark) AntonymChipBgDark else AntonymChipBgLight,
                                                chipFg = if (isDark) AntonymChipFgDark else AntonymChipFgLight,
                                                onWordClick = onNavigateWord,
                                            )
                                        }
                                        if (detail.relatedWords.isNotEmpty()) {
                                            ThesaurusBlock(
                                                title = "RELATED & DERIVED",
                                                words = detail.relatedWords,
                                                chipBg = if (isDark) RelatedChipBgDark else RelatedChipBgLight,
                                                chipFg = if (isDark) RelatedChipFgDark else RelatedChipFgLight,
                                                onWordClick = onNavigateWord,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

private fun styleLabel(style: PronunciationStyle): String = when (style) {
    PronunciationStyle.PHONETIC_RESPELLING -> "PHONETIC"
    PronunciationStyle.IPA -> "IPA"
    PronunciationStyle.BOTH -> "BOTH"
}

@Composable
private fun FlatActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (highlighted) FlosimThesaurusBlue else Color.Transparent
    val fg = if (highlighted) Color.White else MaterialTheme.colorScheme.onBackground
    val borderColor = if (highlighted) FlosimThesaurusBlue else MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = modifier
            .height(40.dp)
            .background(bg, RoundedCornerShape(3.dp))
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .springClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModeTabPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (selected) 2.dp else 1.dp)
                .background(if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        )
    }
}

@Composable
private fun PosDefinitionBlock(
    pos: String,
    senses: List<DefinitionSense>,
    currentWord: String,
    tapWordsEnabled: Boolean,
    isDark: Boolean,
    onWordClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PartOfSpeechBadge(pos = pos)

        senses.forEachIndexed { idx, sense ->
            if (idx > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${idx + 1}.",
                    style = MaterialTheme.typography.titleMedium,
                    color = FlosimThesaurusBlue,
                    fontWeight = FontWeight.Bold,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ClickableDefinitionText(
                        text = sense.definition,
                        enabled = tapWordsEnabled,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        pressedHighlightColor = FlosimThesaurusBlue,
                        onWordClick = { tapped ->
                            if (!tapped.equals(currentWord, ignoreCase = true)) {
                                onWordClick(tapped)
                            }
                        },
                    )
                    sense.examples.forEach { example ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(18.dp)
                                    .background(FlosimAccentGold.copy(alpha = 0.75f)),
                            )
                            Spacer(Modifier.width(10.dp))
                            ClickableDefinitionText(
                                text = "\"$example\"",
                                enabled = tapWordsEnabled,
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                pressedHighlightColor = FlosimThesaurusBlue,
                                onWordClick = { tapped ->
                                    if (!tapped.equals(currentWord, ignoreCase = true)) {
                                        onWordClick(tapped)
                                    }
                                },
                            )
                        }
                    }
                    if (sense.synonyms.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        ThesaurusChipGroup(
                            words = sense.synonyms.take(5),
                            containerColor = if (isDark) SynonymChipBgDark else SynonymChipBgLight,
                            contentColor = if (isDark) SynonymChipFgDark else SynonymChipFgLight,
                            onWordClick = onWordClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageInSentencePanel(
    word: String,
    usages: List<UsageSentence>,
    expanded: Boolean,
    tapWordsEnabled: Boolean,
    onToggleExpanded: () -> Unit,
    onSpeakSentence: (String) -> Unit,
    onWordClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(3.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = null,
                    tint = FlosimAccentGold,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "USAGE IN A SENTENCE",
                    color = FlosimAccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (expanded) "HIDE" else "SHOW (${usages.size})",
                    color = FlosimThesaurusBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide usage examples" else "Show usage examples",
                    tint = FlosimThesaurusBlue,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(150)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                usages.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            HighlightedUsageSentenceText(
                                sentence = item.sentence,
                                highlightWord = word,
                                tapWordsEnabled = tapWordsEnabled,
                                style = MaterialTheme.typography.bodyLarge,
                                baseColor = MaterialTheme.colorScheme.onBackground,
                                highlightColor = FlosimThesaurusBlue,
                                onWordClick = { tapped ->
                                    if (!tapped.equals(word, ignoreCase = true)) {
                                        onWordClick(tapped)
                                    }
                                },
                            )
                            Text(
                                text = "${item.pos} • ${if (item.isCorpusQuote) "Corpus example" else "Usage pattern"}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                            )
                        }
                        IconButton(
                            onClick = { onSpeakSentence(item.sentence) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Listen to example sentence",
                                tint = FlosimThesaurusBlue,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThesaurusBlock(
    title: String,
    words: List<String>,
    chipBg: Color,
    chipFg: Color,
    onWordClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            color = chipFg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        ThesaurusChipGroup(
            words = words,
            containerColor = chipBg,
            contentColor = chipFg,
            onWordClick = onWordClick,
        )
    }
}
