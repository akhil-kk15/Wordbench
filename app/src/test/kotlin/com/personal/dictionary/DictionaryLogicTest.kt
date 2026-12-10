package com.personal.dictionary

import com.personal.dictionary.data.PhoneticSyllableParser
import com.personal.dictionary.data.QuizQuestionBuilder
import com.personal.dictionary.data.WotdDateCalculator
import com.personal.dictionary.model.WordSummary
import com.personal.dictionary.notifications.WotdNotificationScheduler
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
    fun wotdDateCalculator_isDeterministicAndCyclesCleanly() {
        val poolSize = 734
        val day1 = LocalDate.of(2026, 12, 10)
        val day2 = day1.plusDays(1)
        val dayCycle = day1.plusDays(poolSize.toLong())

        val r1 = WotdDateCalculator.rankForDate(day1, poolSize)
        val r1Again = WotdDateCalculator.rankForDate(day1, poolSize)
        val r2 = WotdDateCalculator.rankForDate(day2, poolSize)
        val rCycle = WotdDateCalculator.rankForDate(dayCycle, poolSize)

        assertEquals(r1, r1Again)
        assertTrue(r1 in 0 until poolSize)
        assertEquals((r1 + 1) % poolSize, r2)
        assertEquals(r1, rCycle)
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
}
