package com.personal.dictionary.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.personal.dictionary.model.QuizQuestion
import com.personal.dictionary.model.StudyDeckSource
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.ui.components.FlosimRectChip
import com.personal.dictionary.ui.components.FlosimSegmentedBar
import com.personal.dictionary.ui.components.PartOfSpeechBadge
import com.personal.dictionary.ui.components.PhoneticRespellingText
import com.personal.dictionary.ui.theme.FlosimAccentGold
import com.personal.dictionary.ui.theme.FlosimThesaurusBlue

@Composable
fun StudyScreen(
    source: StudyDeckSource,
    isLoading: Boolean,
    flashcards: List<WordSummary>,
    flashcardIndex: Int,
    flashcardFlipped: Boolean,
    flashcardKnownCount: Int,
    quizQuestions: List<QuizQuestion>,
    quizIndex: Int,
    quizSelectedOption: String?,
    quizScore: Int,
    quizFinished: Boolean,
    savedWordKeys: Set<String>,
    onSelectSource: (StudyDeckSource) -> Unit,
    onFlipFlashcard: () -> Unit,
    onAnswerFlashcard: (Boolean) -> Unit,
    onRestartFlashcards: () -> Unit,
    onSelectQuizOption: (String) -> Unit,
    onNextQuizQuestion: () -> Unit,
    onRestartQuiz: () -> Unit,
    onSpeakWord: (String) -> Unit,
    onToggleBookmark: (WordSummary) -> Unit,
    onOpenWord: (String) -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Flashcards, 1 = Quiz

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Word Games",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Sharp rectangular Deck Source Selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FlosimRectChip(
                    label = "Word of the Day",
                    selected = source == StudyDeckSource.WORD_OF_THE_DAY,
                    onClick = { onSelectSource(StudyDeckSource.WORD_OF_THE_DAY) },
                )
            }
            item {
                FlosimRectChip(
                    label = "Saved Words",
                    selected = source == StudyDeckSource.SAVED_WORDS,
                    onClick = { onSelectSource(StudyDeckSource.SAVED_WORDS) },
                )
            }
            item {
                FlosimRectChip(
                    label = "Curated Mix",
                    selected = source == StudyDeckSource.MIXED_VOCABULARY,
                    onClick = { onSelectSource(StudyDeckSource.MIXED_VOCABULARY) },
                )
            }
        }

        // Crisp 3dp rectangular Mode Switcher: Flashcards | Quiz
        FlosimSegmentedBar(
            options = listOf("Flashcards", "Quiz"),
            selectedIndex = mode,
            onSelect = { mode = it },
        )

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FlosimThesaurusBlue)
            }
        } else if (mode == 0) {
            FlashcardsPane(
                cards = flashcards,
                index = flashcardIndex,
                flipped = flashcardFlipped,
                knownCount = flashcardKnownCount,
                savedWordKeys = savedWordKeys,
                source = source,
                onFlip = onFlipFlashcard,
                onAnswer = onAnswerFlashcard,
                onRestart = onRestartFlashcards,
                onSpeak = onSpeakWord,
                onToggleBookmark = onToggleBookmark,
                onOpenWord = onOpenWord,
            )
        } else {
            QuizPane(
                questions = quizQuestions,
                index = quizIndex,
                selectedOption = quizSelectedOption,
                score = quizScore,
                finished = quizFinished,
                source = source,
                onSelectOption = onSelectQuizOption,
                onNext = onNextQuizQuestion,
                onRestart = onRestartQuiz,
                onSpeak = onSpeakWord,
                onOpenWord = onOpenWord,
            )
        }
    }
}

@Composable
private fun FlashcardsPane(
    cards: List<WordSummary>,
    index: Int,
    flipped: Boolean,
    knownCount: Int,
    savedWordKeys: Set<String>,
    source: StudyDeckSource,
    onFlip: () -> Unit,
    onAnswer: (Boolean) -> Unit,
    onRestart: () -> Unit,
    onSpeak: (String) -> Unit,
    onToggleBookmark: (WordSummary) -> Unit,
    onOpenWord: (String) -> Unit,
) {
    if (cards.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (source == StudyDeckSource.SAVED_WORDS) {
                    "Bookmark some words first to study your personal deck!"
                } else {
                    "No cards available in this deck."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    if (index >= cards.size) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(3.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(52.dp),
                )
                Text(
                    text = "Deck Complete!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "You knew $knownCount of ${cards.size} words.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onRestart,
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlosimThesaurusBlue,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Shuffle & Study Again")
                }
            }
        }
        return
    }

    val card = cards[index]
    val isBookmarked = savedWordKeys.contains(card.word.lowercase())

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Card ${index + 1} of ${cards.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Got it: $knownCount",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        LinearProgressIndicator(
            progress = { (index.toFloat() / cards.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = FlosimThesaurusBlue,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
        )

        val flipRotation by animateFloatAsState(
            targetValue = if (flipped) 180f else 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
            label = "flashcard_3d_rotation",
        )
        val density = LocalDensity.current.density

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer {
                    rotationY = flipRotation
                    cameraDistance = 14f * density
                }
                .clickable(onClick = onFlip),
            shape = RoundedCornerShape(3.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            val showingBack = flipRotation > 90f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = if (showingBack) 180f else 0f
                    }
                    .padding(24.dp),
            ) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = { onSpeak(card.word) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Pronounce",
                            tint = FlosimThesaurusBlue,
                        )
                    }
                    IconButton(onClick = { onToggleBookmark(card) }) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) FlosimAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(),
                ) {
                    if (!showingBack) {
                        Text(
                            text = card.word,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        if (!card.phonetic.isNullOrBlank()) {
                            PhoneticRespellingText(
                                phonetic = card.phonetic,
                                fontSizeSp = 21f,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = "Tap card to flip & reveal definition",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = card.word,
                            style = MaterialTheme.typography.headlineMedium,
                            color = FlosimThesaurusBlue,
                            textAlign = TextAlign.Center,
                        )
                        PartOfSpeechBadge(pos = card.primaryPos)
                        Text(
                            text = card.shortDef,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = { onOpenWord(card.word) }) {
                            Text("View Full Entry & Examples", color = FlosimThesaurusBlue)
                        }
                    }
                }
            }
        }

        // Sharp 3dp rectangular Still Learning / Got It buttons matching Listen / Slow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onAnswer(false) },
                shape = RoundedCornerShape(3.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Still Learning", color = MaterialTheme.colorScheme.onBackground)
            }
            Button(
                onClick = { onAnswer(true) },
                shape = RoundedCornerShape(3.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FlosimThesaurusBlue,
                    contentColor = Color.White,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Got It", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun QuizPane(
    questions: List<QuizQuestion>,
    index: Int,
    selectedOption: String?,
    score: Int,
    finished: Boolean,
    source: StudyDeckSource,
    onSelectOption: (String) -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenWord: (String) -> Unit,
) {
    if (questions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (source == StudyDeckSource.SAVED_WORDS) {
                    "Save at least 1 word to quiz yourself on your Saved Words!"
                } else {
                    "Not enough words to build a quiz."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    if (finished || index >= questions.size) {
        val pct = (score * 100) / questions.size.coerceAtLeast(1)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(3.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(3.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "$score / ${questions.size}",
                    style = MaterialTheme.typography.displayMedium,
                    color = FlosimThesaurusBlue,
                )
                Text(
                    text = when {
                        pct >= 90 -> "Lexicographer Level!"
                        pct >= 70 -> "Great Vocabulary!"
                        pct >= 50 -> "Solid Progress!"
                        else -> "Keep Practicing!"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Button(
                    onClick = onRestart,
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlosimThesaurusBlue,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("New Quiz Round")
                }
            }

            Text(
                text = "Words in This Round",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            questions.forEach { q ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWord(q.word.word) },
                    shape = RoundedCornerShape(3.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(q.word.word, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                q.promptDefinition,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onSpeak(q.word.word) }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Speak",
                                tint = FlosimThesaurusBlue,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        return
    }

    val current = questions[index]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Question ${index + 1} of ${questions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Score: $score",
                style = MaterialTheme.typography.labelLarge,
                color = FlosimThesaurusBlue,
            )
        }

        LinearProgressIndicator(
            progress = { ((index + 1).toFloat() / questions.size).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = FlosimThesaurusBlue,
            trackColor = MaterialTheme.colorScheme.outlineVariant,
        )

        // Definition Prompt Box with smooth question transition
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(180)) { -it / 6 } + fadeOut(tween(150)))
            },
            label = "quiz_question_slide",
        ) { question ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(3.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "WHICH WORD MEANS…",
                            style = MaterialTheme.typography.labelSmall,
                            color = FlosimThesaurusBlue,
                            fontWeight = FontWeight.Bold,
                        )
                        PartOfSpeechBadge(pos = question.word.primaryPos)
                    }
                    Text(
                        text = question.promptDefinition,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        // Sharp 3dp rectangular Answer Options
        current.options.forEach { option ->
            val answered = selectedOption != null
            val isSelected = selectedOption == option
            val isCorrect = option.equals(current.correctAnswer, ignoreCase = true)

            val containerColor = when {
                !answered -> MaterialTheme.colorScheme.surfaceContainerLow
                isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
                isSelected -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainerLowest
            }
            val borderColor = when {
                !answered -> MaterialTheme.colorScheme.outlineVariant
                isCorrect -> MaterialTheme.colorScheme.tertiary
                isSelected -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
            val textColor = when {
                !answered -> MaterialTheme.colorScheme.onBackground
                isCorrect -> MaterialTheme.colorScheme.onTertiaryContainer
                isSelected -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !answered) { onSelectOption(option) },
                shape = RoundedCornerShape(3.dp),
                color = containerColor,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                    )
                    if (answered && isCorrect) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Correct",
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                }
            }
        }

        if (selectedOption != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onSpeak(current.correctAnswer) },
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hear Word")
                }
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FlosimThesaurusBlue,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (index + 1 == questions.size) "See Results" else "Next Question")
                }
            }
        }
    }
}
