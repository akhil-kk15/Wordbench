package com.personal.dictionary.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.WordOfTheDayEntry
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.PhoneticRespellingText
import com.personal.dictionary.ui.theme.FlosimAccentGold
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WotdArchiveScreen(
    entries: List<WordOfTheDayEntry>,
    savedWordKeys: Set<String>,
    pronunciationStyle: PronunciationStyle,
    onBack: () -> Unit,
    onOpenWord: (String) -> Unit,
    onSpeakWord: (String) -> Unit,
    onToggleBookmark: (WordSummary) -> Unit,
) {
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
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
                text = "WORD OF THE DAY ARCHIVE",
                style = MaterialTheme.typography.labelMedium,
                color = FlosimAccentGold,
                letterSpacing = 1.sp,
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(entries, key = { it.date.toEpochDay() }) { entry ->
                val isBookmarked = savedWordKeys.contains(entry.word.word.lowercase())
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(3.dp))
                        .border(
                            width = 1.dp,
                            color = if (entry.isToday) FlosimAccentGold.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(3.dp),
                        )
                        .clickable { onOpenWord(entry.word.word) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (entry.isToday) "TODAY" else entry.date.format(dateFormatter).uppercase(),
                            color = if (entry.isToday) FlosimAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.word.primaryPos,
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = FlosimAccentGold,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { onSpeakWord(entry.word.word) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Pronounce",
                                tint = FlosimThesaurusBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { onToggleBookmark(entry.word) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) FlosimAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Text(
                        text = entry.word.word,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Light,
                    )

                    if (pronunciationStyle == PronunciationStyle.IPA && !entry.word.ipa.isNullOrBlank()) {
                        Text(
                            text = entry.word.ipa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (!entry.word.phonetic.isNullOrBlank()) {
                        PhoneticRespellingText(
                            phonetic = entry.word.phonetic,
                            fontSizeSp = 14f,
                        )
                    }

                    Text(
                        text = entry.word.shortDef,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
