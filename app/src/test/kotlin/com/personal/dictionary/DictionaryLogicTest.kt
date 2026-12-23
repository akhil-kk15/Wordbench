package com.personal.dictionary

import com.personal.dictionary.data.DescriptionSearchParser
import com.personal.dictionary.data.MorphologyResolver
import com.personal.dictionary.data.PhoneticSyllableParser
import com.personal.dictionary.data.QuizQuestionBuilder
import com.personal.dictionary.data.WordUsageProvider
import com.personal.dictionary.data.WotdDateCalculator
import com.personal.dictionary.model.DefinitionSense
import com.personal.dictionary.model.WordDetail
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.notifications.WotdNotificationScheduler
import com.personal.dictionary.ui.components.ClickableWordTokenizer
import com.personal.dictionary.ui.components.WordCloudPacker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

class DictionaryLogicTest {

    @Test
    fun wotdDateCalculator_isRandomWithoutRepeatsAndDeterministicPerDate() {
        val poolSize = 735
        val start = LocalDate.of(2026, 12, 17)

        // Same date is always deterministic (consistent across Home, Archive, Widget, Notification)
        val rToday = WotdDateCalculator.rankForDate(start, poolSize)
        assertEquals(rToday, WotdDateCalculator.rankForDate(start, poolSize))
        assertTrue(rToday in 0 until poolSize)

        // A full aligned cycle visits every single word in the pool exactly once (zero repeats)
        val cycleStartEpoch = Math.floorDiv(start.toEpochDay(), poolSize.toLong()) * poolSize.toLong()
        val cycleStart = LocalDate.ofEpochDay(cycleStartEpoch)
        val cycleRanks = (0 until poolSize).map { offset ->
            WotdDateCalculator.rankForDate(cycleStart.plusDays(offset.toLong()), poolSize)
        }
        assertEquals(poolSize, cycleRanks.toSet().size)

        // Consecutive days are genuinely shuffled (not sequential/alphabetical)
        val window30 = (0 until 30).map { offset ->
            WotdDateCalculator.rankForDate(start.plusDays(offset.toLong()), poolSize)
        }
        val sequentialSteps = window30.zipWithNext().count { (a, b) -> b == (a + 1) % poolSize }
        assertTrue("Expected non-sequential order, got $sequentialSteps sequential steps", sequentialSteps <= 1)

        // Next cycle produces a fresh permutation
        val nextCycleRanks = (0 until 30).map { offset ->
            WotdDateCalculator.rankForDate(cycleStart.plusDays((poolSize + offset).toLong()), poolSize)
        }
        assertFalse(cycleRanks.take(30) == nextCycleRanks)
    }

    @Test
    fun phoneticSyllableParser_identifiesPrimaryStressedSyllables() {
        val parts = PhoneticSyllableParser.parse("ih-FEM-er-uhl")
        val stressed = parts.filter { it.isStressed }.map { it.text }
        val unstressed = parts.filter { !it.isStressed && it.text.all(Char::isLetter) }.map { it.text }

        assertEquals(listOf("FEM"), stressed)
        assertEquals(listOf("ih", "er", "uhl"), unstressed)
    }

    @Test
    fun phoneticSyllableParser_handlesSingleSyllableWithoutCaps() {
        val parts = PhoneticSyllableParser.parse("kat")
        assertEquals(1, parts.size)
        assertFalse(parts[0].isStressed)
        assertEquals("kat", parts[0].text)
    }

    @Test
    fun quizQuestionBuilder_buildsFourUniqueOptionsIncludingCorrectAnswer() {
        val words = listOf(
            WordSummary(1, "ephemeral", "ih-FEM-er-uhl", null, "adjective", "Lasting a very short time"),
            WordSummary(2, "serendipity", "ser-uhn-DIP-ih-tee", null, "noun", "Fortunate discovery by chance"),
            WordSummary(3, "ubiquitous", "yoo-BIK-wi-tuhs", null, "adjective", "Present everywhere at once"),
            WordSummary(4, "eloquent", "EL-uh-kwuhnt", null, "adjective", "Fluent and persuasive in speaking"),
            WordSummary(5, "laconic", "luh-KON-ik", null, "adjective", "Brief and to the point"),
        )

        val questions = QuizQuestionBuilder.buildQuestions(
            targets = words,
            distractorPool = words,
            maxQuestions = 4,
            random = Random(42),
        )

        assertEquals(4, questions.size)
        for (q in questions) {
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.options.contains(q.correctAnswer))
            assertEquals(q.word.shortDef, q.promptDefinition)
        }
    }

    @Test
    fun notificationInitialDelay_rollsToNextDayWhenTimeAlreadyPassed() {
        val zone = ZoneId.of("UTC")
        val nowMorning = ZonedDateTime.of(2026, 12, 10, 7, 0, 0, 0, zone)
        val delaySameDay = WotdNotificationScheduler.computeInitialDelayMillis(nowMorning, 8, 30)
        assertEquals(90L * 60L * 1000L, delaySameDay)

        val nowEvening = ZonedDateTime.of(2026, 12, 10, 20, 0, 0, 0, zone)
        val delayNextDay = WotdNotificationScheduler.computeInitialDelayMillis(nowEvening, 8, 30)
        assertEquals((12L * 60L + 30L) * 60L * 1000L, delayNextDay)
    }

    @Test
    fun wordCloudPacker_packsDenselyWithZeroOverlaps() {
        val boxes = listOf(
            WordCloudPacker.BoxSize(420, 96),
            WordCloudPacker.BoxSize(92, 340),
            WordCloudPacker.BoxSize(360, 88),
            WordCloudPacker.BoxSize(310, 80),
            WordCloudPacker.BoxSize(80, 290),
            WordCloudPacker.BoxSize(280, 74),
            WordCloudPacker.BoxSize(240, 68),
            WordCloudPacker.BoxSize(64, 210),
            WordCloudPacker.BoxSize(200, 60),
            WordCloudPacker.BoxSize(180, 56),
            WordCloudPacker.BoxSize(160, 52),
            WordCloudPacker.BoxSize(140, 48),
            WordCloudPacker.BoxSize(130, 44),
            WordCloudPacker.BoxSize(120, 42),
            WordCloudPacker.BoxSize(110, 40),
            WordCloudPacker.BoxSize(100, 38),
            WordCloudPacker.BoxSize(95, 36),
            WordCloudPacker.BoxSize(90, 36),
            WordCloudPacker.BoxSize(85, 36),
            WordCloudPacker.BoxSize(80, 34),
        )

        val result = WordCloudPacker.pack(
            items = boxes,
            containerWidth = 1000,
            maxHeight = 1400,
            gapPx = 8,
            stepPx = 12,
            seed = 1,
        )

        assertTrue("Expected most words to be packed", result.placements.size >= 18)
        // Verify zero overlaps and all boxes stay inside bounds
        for (i in result.placements.indices) {
            val a = result.placements[i]
            assertTrue(a.x >= 0 && a.y >= 0)
            assertTrue(a.x + a.width <= 1000)
            assertTrue(a.y + a.height <= 1400)
            for (j in i + 1 until result.placements.size) {
                val b = result.placements[j]
                val overlaps = a.x < b.x + b.width && a.x + a.width > b.x &&
                    a.y < b.y + b.height && a.y + a.height > b.y
                assertFalse("Boxes $a and $b should not overlap", overlaps)
            }
        }
    }

    @Test
    fun morphologyResolver_generatesExpectedEnglishBaseLemmas() {
        assertTrue(MorphologyResolver.candidateLemmas("running").contains("run"))
        assertTrue(MorphologyResolver.candidateLemmas("studied").contains("study"))
        assertTrue(MorphologyResolver.candidateLemmas("happiest").contains("happy"))
        assertTrue(MorphologyResolver.candidateLemmas("knives").contains("knife"))
        assertTrue(MorphologyResolver.candidateLemmas("stopped").contains("stop"))
        assertTrue(MorphologyResolver.candidateLemmas("making").contains("make"))
    }

    @Test
    fun clickableWordTokenizer_preservesTextAndCleansLookupWords() {
        val sentence = "A person's short-lived, 'ephemeral' joy!"
        val tokens = ClickableWordTokenizer.tokenize(sentence)
        assertEquals(sentence, tokens.joinToString("") { it.text })

        val lookupWords = tokens.mapNotNull { it.lookupWord }
        assertEquals(listOf("A", "person", "short-lived", "ephemeral", "joy"), lookupWords)
    }

    @Test
    fun wordUsageProvider_adaptsSynsetQuotesAndUsesPhoneticArticles() {
        // 1. Synonym-substituted WordNet synset example
        val mellifluous = WordDetail(
            id = 1L,
            word = "mellifluous",
            phonetic = "muh-LIF-loo-uhs",
            ipa = null,
            primaryPos = "adjective",
            shortDef = "Pleasing to the ear",
            definitionsByPos = mapOf(
                "adjective" to listOf(
                    DefinitionSense(1L, "adjective", 0, "Pleasing to the ear", listOf("the dulcet tones of the cello"), listOf("dulcet"), emptyList())
                )
            ),
            synonyms = listOf("dulcet"),
            antonyms = emptyList(),
            relatedWords = emptyList(),
        )
        val usages = WordUsageProvider.buildUsageSentences(mellifluous)
        assertTrue(usages.isNotEmpty())
        assertTrue(usages[0].isCorpusQuote)
        assertEquals("The mellifluous tones of the cello.", usages[0].sentence)

        // 2. Fallback grammatical usage with phonetic a/an accuracy
        assertEquals("a", WordUsageProvider.indefiniteArticle("ubiquitous", "yoo-BIK-wi-tuhs"))
        assertEquals("an", WordUsageProvider.indefiniteArticle("ephemeral", "ih-FEM-er-uhl"))
        assertEquals("an", WordUsageProvider.indefiniteArticle("algorithm", "AL-guh-ri-thuhm"))

        val algorithm = WordDetail(
            id = 2L,
            word = "algorithm",
            phonetic = "AL-guh-ri-thuhm",
            ipa = null,
            primaryPos = "noun",
            shortDef = "A step-by-step procedure for solving a problem",
            definitionsByPos = mapOf(
                "noun" to listOf(
                    DefinitionSense(2L, "noun", 0, "A step-by-step procedure for solving a problem", emptyList(), emptyList(), emptyList())
                )
            ),
            synonyms = emptyList(),
            antonyms = emptyList(),
            relatedWords = emptyList(),
        )
        val algoUsages = WordUsageProvider.buildUsageSentences(algorithm)
        assertTrue(algoUsages.isNotEmpty())
        assertFalse(algoUsages[0].isCorpusQuote)
        assertTrue(algoUsages[0].sentence.contains("an algorithm", ignoreCase = true))
    }

    @Test
    fun descriptionSearchParser_extractsKeywordsSanitizesPunctuationAndBuildsQueries() {
        val kw1 = DescriptionSearchParser.extractKeywords("The smell of rain on dry soil!")
        assertEquals(listOf("smell", "rain", "dry", "soil"), kw1)
        assertEquals("smell rain dry soil", DescriptionSearchParser.buildAndQuery(kw1))
        assertEquals("smell rain dry soil*", DescriptionSearchParser.buildPrefixAndQuery(kw1))
        assertTrue(DescriptionSearchParser.buildPairwiseOrQuery(kw1).contains("rain dry"))

        // Punctuation & contractions like "too long; didn't read" produce safe FTS4 tokens
        val kw2 = DescriptionSearchParser.extractKeywords("too long; didn't read")
        assertTrue(kw2.containsAll(listOf("too", "long", "read")))
        assertFalse(DescriptionSearchParser.buildAndQuery(kw2).contains(";"))

        // Stopword-only queries fall back to raw tokens rather than returning empty
        val kw3 = DescriptionSearchParser.extractKeywords("to be or not")
        assertTrue(kw3.isNotEmpty())
    }
}
