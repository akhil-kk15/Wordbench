package com.personal.dictionary.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.dictionary.data.PhoneticSyllableParser
import com.personal.dictionary.model.PronunciationStyle

@Composable
fun PhoneticRespellingText(
    phonetic: String,
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    stressColor: Color = MaterialTheme.colorScheme.primary,
    fontSizeSp: Float = 16f,
    showBrackets: Boolean = true,
) {
    val parts = PhoneticSyllableParser.parse(phonetic)
    val annotated = buildAnnotatedString {
        if (showBrackets) {
            withStyle(SpanStyle(color = baseColor.copy(alpha = 0.65f))) {
                append("[ ")
            }
        }
        for (part in parts) {
            if (part.isStressed) {
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.ExtraBold,
                        color = stressColor,
                    )
                ) {
                    append(part.text)
                }
            } else {
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Normal,
                        color = baseColor,
                    )
                ) {
                    append(part.text)
                }
            }
        }
        if (showBrackets) {
            withStyle(SpanStyle(color = baseColor.copy(alpha = 0.65f))) {
                append(" ]")
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp + 6f).sp,
    )
}

@Composable
fun PronunciationDisplayRow(
    phonetic: String?,
    ipa: String?,
    style: PronunciationStyle,
    onSpeak: () -> Unit,
    modifier: Modifier = Modifier,
    baseColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    stressColor: Color = MaterialTheme.colorScheme.primary,
    fontSizeSp: Float = 15f,
    showSpeaker: Boolean = true,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            when (style) {
                PronunciationStyle.PHONETIC_RESPELLING -> {
                    if (!phonetic.isNullOrBlank()) {
                        PhoneticRespellingText(
                            phonetic = phonetic,
                            baseColor = baseColor,
                            stressColor = stressColor,
                            fontSizeSp = fontSizeSp,
                        )
                    } else if (!ipa.isNullOrBlank()) {
                        Text(
                            text = ipa,
                            color = baseColor,
                            fontSize = fontSizeSp.sp,
                        )
                    }
                }
                PronunciationStyle.IPA -> {
                    if (!ipa.isNullOrBlank()) {
                        Text(
                            text = ipa,
                            color = baseColor,
                            fontSize = fontSizeSp.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    } else if (!phonetic.isNullOrBlank()) {
                        PhoneticRespellingText(
                            phonetic = phonetic,
                            baseColor = baseColor,
                            stressColor = stressColor,
                            fontSizeSp = fontSizeSp,
                        )
                    }
                }
                PronunciationStyle.BOTH -> {
                    if (!phonetic.isNullOrBlank()) {
                        PhoneticRespellingText(
                            phonetic = phonetic,
                            baseColor = baseColor,
                            stressColor = stressColor,
                            fontSizeSp = fontSizeSp,
                        )
                    }
                    if (!ipa.isNullOrBlank()) {
                        Text(
                            text = ipa,
                            color = baseColor.copy(alpha = 0.8f),
                            fontSize = (fontSizeSp - 2f).sp,
                        )
                    }
                }
            }
        }
        if (showSpeaker) {
            Surface(
                shape = RoundedCornerShape(50),
                color = stressColor.copy(alpha = 0.14f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onSpeak),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Listen to pronunciation",
                    tint = stressColor,
                    modifier = Modifier
                        .padding(6.dp)
                        .size(18.dp),
                )
            }
        }
    }
}

@Composable
fun PartOfSpeechBadge(
    pos: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
    ) {
        Text(
            text = pos.lowercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThesaurusChipGroup(
    words: List<String>,
    containerColor: Color,
    contentColor: Color,
    onWordClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        words.forEach { word ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                border = BorderStroke(1.dp, contentColor.copy(alpha = 0.18f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onWordClick(word) },
            ) {
                Text(
                    text = word,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
fun PronunciationKeyDialog(onDismiss: () -> Unit) {
    val entries = listOf(
        "CAPS" to "Primary stressed syllable (e.g. ih-FEM-er-uhl)",
        "ah" to "as in father, calm (FAH-ther)",
        "a" to "as in cat, apple (kat)",
        "ay" to "as in day, late (day)",
        "aw" to "as in saw, thought (thawt)",
        "e / eh" to "as in bed, met (bed)",
        "ee" to "as in see, happy (HAP-ee)",
        "er" to "as in bird, mother (MUHTH-er)",
        "i / ih" to "as in sit, vivid (VIV-id)",
        "ahy / eye" to "as in time, sky (tahym)",
        "oh" to "as in go, home (goh)",
        "oi" to "as in boy, voice (boi)",
        "oo" to "as in food or book (food)",
        "ow" to "as in now, cloud (klowd)",
        "uh" to "as in about, cup (uh-BOWT)",
        "zh" to "as in measure, vision (VIZH-uhn)",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pronunciation Guide",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Hyphens separate syllables. Syllables in ALL CAPS carry the main stress.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                entries.forEach { (symbol, example) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = symbol,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(72.dp),
                        )
                        Text(
                            text = example,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        },
    )
}

object ClickableWordTokenizer {
    data class TextToken(val text: String, val lookupWord: String?)

    private val tokenRegex = Regex("([A-Za-z]+(?:['’\\-][A-Za-z]+)*|[^A-Za-z]+)")

    fun tokenize(input: String): List<TextToken> {
        if (input.isEmpty()) return emptyList()
        return tokenRegex.findAll(input).map { match ->
            val raw = match.value
            if (raw.any(Char::isLetter)) {
                val cleaned = cleanWordForLookup(raw)
                TextToken(text = raw, lookupWord = cleaned.takeIf { it.isNotEmpty() })
            } else {
                TextToken(text = raw, lookupWord = null)
            }
        }.toList()
    }

    fun cleanWordForLookup(raw: String): String {
        var s = raw.trim().replace('’', '\'')
        if (s.endsWith("'s", ignoreCase = true) && s.length > 2) {
            s = s.dropLast(2)
        }
        return s.trim('\'', '-')
    }
}

/**
 * Renders definition or example text where every individual word can be tapped
 * to jump directly to that word's dictionary entry.
 */
@Composable
fun ClickableDefinitionText(
    text: String,
    enabled: Boolean,
    style: TextStyle,
    color: Color,
    onWordClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    pressedHighlightColor: Color = MaterialTheme.colorScheme.primary,
) {
    if (!enabled) {
        Text(
            text = text,
            style = style,
            color = color,
            modifier = modifier,
        )
        return
    }

    val tokens = ClickableWordTokenizer.tokenize(text)
    val annotated = buildAnnotatedString {
        for (token in tokens) {
            val lookup = token.lookupWord
            if (lookup != null) {
                val link = LinkAnnotation.Clickable(
                    tag = lookup,
                    styles = TextLinkStyles(
                        style = SpanStyle(color = color),
                        pressedStyle = SpanStyle(
                            color = pressedHighlightColor,
                            textDecoration = TextDecoration.Underline,
                        ),
                    ),
                    linkInteractionListener = { onWordClick(lookup) },
                )
                withLink(link) {
                    append(token.text)
                }
            } else {
                withStyle(SpanStyle(color = color)) {
                    append(token.text)
                }
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        modifier = modifier,
    )
}

/**
 * Renders a usage sentence with occurrences of [highlightWord] emphasized in bold accent color,
 * while optionally keeping every other word clickable to jump to its definition.
 */
@Composable
fun HighlightedUsageSentenceText(
    sentence: String,
    highlightWord: String,
    tapWordsEnabled: Boolean,
    style: TextStyle,
    baseColor: Color,
    highlightColor: Color,
    onWordClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = ClickableWordTokenizer.tokenize(sentence)
    val targetLower = highlightWord.trim().lowercase()
    val annotated = buildAnnotatedString {
        for (token in tokens) {
            val lookup = token.lookupWord
            val isTarget = lookup != null && (
                lookup.equals(targetLower, ignoreCase = true) ||
                    (targetLower.length >= 4 && lookup.lowercase().startsWith(targetLower) && lookup.length <= targetLower.length + 3)
                )
            if (isTarget) {
                withStyle(
                    SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Bold,
                    )
                ) {
                    append(token.text)
                }
            } else if (lookup != null && tapWordsEnabled) {
                val link = LinkAnnotation.Clickable(
                    tag = lookup,
                    styles = TextLinkStyles(
                        style = SpanStyle(color = baseColor),
                        pressedStyle = SpanStyle(
                            color = highlightColor,
                            textDecoration = TextDecoration.Underline,
                        ),
                    ),
                    linkInteractionListener = { onWordClick(lookup) },
                )
                withLink(link) {
                    append(token.text)
                }
            } else {
                withStyle(SpanStyle(color = baseColor)) {
                    append(token.text)
                }
            }
        }
    }

    Text(
        text = annotated,
        style = style,
        modifier = modifier,
    )
}
