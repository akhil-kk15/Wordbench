package com.personal.dictionary.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.TtsAccent
import com.personal.dictionary.model.UserPreferences
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue
import java.text.NumberFormat

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    stats: DictionaryStats?,
    onSetPronunciationStyle: (PronunciationStyle) -> Unit,
    onSetTtsAccent: (TtsAccent) -> Unit,
    onSetWotdNotification: (Boolean, Int, Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onSetDarkMode: (Int) -> Unit,
    onSetTapWordsInDefinitions: (Boolean) -> Unit,
    onSetShowUsageInSentence: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onSetWotdNotification(true, preferences.wotdNotificationHour, preferences.wotdNotificationMinute)
        }
    }

    val reminderPresets = listOf(
        Triple(7, 30, "7:30 AM"),
        Triple(8, 30, "8:30 AM"),
        Triple(12, 0, "12:00 PM"),
        Triple(18, 0, "6:00 PM"),
        Triple(21, 0, "9:00 PM"),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Pronunciation Settings
        item {
            SettingsPanel(title = "PRONUNCIATION") {
                Text(
                    text = "Written pronunciation style",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val styles = listOf(
                        PronunciationStyle.PHONETIC_RESPELLING to "Phonetic",
                        PronunciationStyle.IPA to "IPA",
                        PronunciationStyle.BOTH to "Both",
                    )
                    styles.forEachIndexed { idx, (style, label) ->
                        SegmentedButton(
                            selected = preferences.pronunciationStyle == style,
                            onClick = { onSetPronunciationStyle(style) },
                            shape = SegmentedButtonDefaults.itemShape(idx, styles.size),
                        ) {
                            Text(label)
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Text(
                    text = "Offline audio accent (Text-to-Speech)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TtsAccent.entries.forEachIndexed { idx, accent ->
                        SegmentedButton(
                            selected = preferences.ttsAccent == accent,
                            onClick = { onSetTtsAccent(accent) },
                            shape = SegmentedButtonDefaults.itemShape(idx, TtsAccent.entries.size),
                        ) {
                            Text(accent.label)
                        }
                    }
                }
            }
        }

        // Daily Word of the Day Notification
        item {
            SettingsPanel(title = "WORD OF THE DAY REMINDER") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily notification",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Get your offline Word of the Day delivered daily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.wotdNotificationEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (!granted) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    return@Switch
                                }
                            }
                            onSetWotdNotification(
                                enable,
                                preferences.wotdNotificationHour,
                                preferences.wotdNotificationMinute,
                            )
                        },
                    )
                }

                if (preferences.wotdNotificationEnabled) {
                    Text(
                        text = "Reminder time",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reminderPresets.size) { i ->
                            val (h, m, label) = reminderPresets[i]
                            FilterChip(
                                selected = preferences.wotdNotificationHour == h && preferences.wotdNotificationMinute == m,
                                onClick = { onSetWotdNotification(true, h, m) },
                                label = { Text(label) },
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text("Send Preview Notification")
                    }
                }
            }
        }

        // Reading & Lookup
        item {
            SettingsPanel(title = "READING & LOOKUP") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tap words in definitions",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Tap any word inside a definition or example sentence to jump to its explanation",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.tapWordsInDefinitions,
                        onCheckedChange = onSetTapWordsInDefinitions,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show usage in a sentence",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Automatically expand example sentences with the word highlighted on each entry",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.showUsageInSentence,
                        onCheckedChange = onSetShowUsageInSentence,
                    )
                }
            }
        }

        // Appearance
        item {
            SettingsPanel(title = "APPEARANCE") {
                val modes = listOf(0 to "Black", 1 to "Light", 2 to "System")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, (code, label) ->
                        SegmentedButton(
                            selected = preferences.darkModePreference == code,
                            onClick = { onSetDarkMode(code) },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }

        // Offline Dictionary Metadata
        item {
            val nf = NumberFormat.getIntegerInstance()
            SettingsPanel(title = "OFFLINE DICTIONARY DATA") {
                if (stats != null) {
                    Text(
                        text = "${nf.format(stats.wordCount)} headwords • ${nf.format(stats.definitionCount)} definitions • ${nf.format(stats.wotdCount)} curated Words of the Day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = "Built from Open English WordNet 2024, GNU GCIDE 0.54, and the CMU Pronouncing Dictionary. Works 100% offline with zero trackers or ads.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Tip: Long-press your Android home screen to add the Word of the Day widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FlosimThesaurusBlue,
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsPanel(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(3.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            color = FlosimThesaurusBlue,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        content()
    }
}
