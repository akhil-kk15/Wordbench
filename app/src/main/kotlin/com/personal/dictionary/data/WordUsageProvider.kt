package com.personal.dictionary.data

import com.personal.dictionary.model.WordDetail

data class UsageSentence(
    val sentence: String,
    val pos: String,
    val isCorpusQuote: Boolean,
)

/**
 * Produces clear, readable usage-in-a-sentence examples offline for any word:
 *  1. Direct corpus quotes from definitions that already contain the target word.
 *  2. WordNet synset quotes adapted by substituting an exact sense synonym with the target word.
 *  3. Grammatically accurate POS-based usage sentences using phonetic-aware a/an selection.
 */
object WordUsageProvider {

    fun buildUsageSentences(detail: WordDetail, maxCount: Int = 3): List<UsageSentence> {
        val results = mutableListOf<UsageSentence>()
        val seenLower = mutableSetOf<String>()
        val word = detail.word.trim()
        if (word.isEmpty()) return emptyList()

        val wordPattern = Regex("\\b${Regex.escape(word)}(?:s|es|ed|ing|d)?\\b", RegexOption.IGNORE_CASE)

        // 1. Direct corpus examples that explicitly include the target word
        for ((pos, senses) in detail.definitionsByPos) {
            for (sense in senses) {
                for (rawEx in sense.examples) {
                    val cleaned = polishSentence(rawEx)
                    if (cleaned.length >= 12 && wordPattern.containsMatchIn(cleaned)) {
                        val key = cleaned.lowercase()
                        if (seenLower.add(key)) {
                            results.add(UsageSentence(cleaned, pos, isCorpusQuote = true))
                            if (results.size >= maxCount) return results
                        }
                    }
                }
            }
        }

        // 2. Adapt synset examples where a direct sense synonym appears (common in WordNet)
        if (results.size < maxCount) {
            for ((pos, senses) in detail.definitionsByPos) {
                for (sense in senses) {
                    if (sense.synonyms.isEmpty()) continue
                    for (rawEx in sense.examples) {
                        val adapted = substituteSynonym(rawEx, word, sense.synonyms) ?: continue
                        val cleaned = polishSentence(adapted)
                        val key = cleaned.lowercase()
                        if (cleaned.length >= 12 && seenLower.add(key)) {
                            results.add(UsageSentence(cleaned, pos, isCorpusQuote = true))
                            if (results.size >= maxCount) return results
                        }
                    }
                }
            }
        }

        // 3. Grammatical offline usage patterns if corpus quotes are absent for this word
        if (results.isEmpty()) {
            val pos = detail.primaryPos.lowercase()
            val generated = generateGrammaticalExamples(
                word = word,
                pos = pos,
                phonetic = detail.phonetic,
                shortDef = detail.shortDef,
            )
            for (sentence in generated) {
                val cleaned = polishSentence(sentence)
                if (seenLower.add(cleaned.lowercase())) {
                    results.add(UsageSentence(cleaned, detail.primaryPos, isCorpusQuote = false))
                    if (results.size >= maxCount) break
                }
            }
        }

        return results
    }

    internal fun indefiniteArticle(word: String, phonetic: String?): String {
        val ph = phonetic?.trim()?.lowercase()?.replace(Regex("[^a-z]"), "") ?: ""
        if (ph.isNotEmpty()) {
            // Words like "ubiquitous" (yoo-BIK-wi-tuhs) or "one" (wuhn) start with consonant sounds
            if (ph.startsWith("yoo") || ph.startsWith("w")) return "a"
            if (ph.first() in setOf('a', 'e', 'i', 'o', 'u')) return "an"
            return "a"
        }
        val lower = word.lowercase()
        val silentH = listOf("hour", "honest", "honor", "honour", "heir")
        if (silentH.any { lower.startsWith(it) }) return "an"
        val consonantU = listOf("uni", "use", "usu", "uti", "ubiq", "eul", "eup", "eur")
        if (consonantU.any { lower.startsWith(it) }) return "a"
        return if (lower.firstOrNull() in setOf('a', 'e', 'i', 'o', 'u')) "an" else "a"
    }

    private fun substituteSynonym(example: String, targetWord: String, synonyms: List<String>): String? {
        for (syn in synonyms) {
            val trimmed = syn.trim()
            if (trimmed.length < 3 || trimmed.contains(' ')) continue
            val regex = Regex("\\b${Regex.escape(trimmed)}\\b", RegexOption.IGNORE_CASE)
            val match = regex.find(example) ?: continue
            val replacement = if (match.value.firstOrNull()?.isUpperCase() == true) {
                targetWord.replaceFirstChar { it.uppercase() }
            } else {
                targetWord
            }
            val replaced = example.replaceRange(match.range, replacement)
            // Fix a/an before the substituted word if needed
            return fixAdjacentArticle(replaced, targetWord)
        }
        return null
    }

    private fun fixAdjacentArticle(sentence: String, targetWord: String): String {
        val article = indefiniteArticle(targetWord, null)
        val regex = Regex("\\b(a|an)\\s+(${Regex.escape(targetWord)})\\b", RegexOption.IGNORE_CASE)
        return regex.replace(sentence) { m ->
            val origArt = m.groupValues[1]
            val fixedArt = if (origArt.first().isUpperCase()) {
                article.replaceFirstChar { it.uppercase() }
            } else {
                article
            }
            "$fixedArt ${m.groupValues[2]}"
        }
    }

    private fun generateGrammaticalExamples(
        word: String,
        pos: String,
        phonetic: String?,
        shortDef: String,
    ): List<String> {
        val art = indefiniteArticle(word, phonetic)
        val isProper = word.firstOrNull()?.isUpperCase() == true
        return when {
            pos.contains("adj") -> listOf(
                "The tone of the passage felt remarkably $word to the reader.",
                "In everyday conversation, describing something as $word emphasizes its distinct character.",
            )
            pos.contains("verb") -> listOf(
                "They carefully chose to $word before making a final decision.",
                "In this context, it helps to $word clearly and deliberately.",
            )
            pos.contains("adv") -> listOf(
                "She spoke $word throughout the entire discussion.",
                "The task was handled $word from start to finish.",
            )
            pos.contains("prep") -> listOf(
                "The path continued steadily $word the quiet valley.",
            )
            pos.contains("conj") -> listOf(
                "We paused to check the map $word the trail split ahead.",
            )
            pos.contains("interj") -> listOf(
                "\"${word.replaceFirstChar { it.uppercase() }}!\" she exclaimed upon hearing the news.",
            )
            pos.contains("pron") -> listOf(
                "Everyone wondered how $word fit into the story.",
            )
            else -> { // noun or other
                val phrase = if (isProper) word else "$art $word"
                val hint = shortDef.trim().trimEnd('.').lowercase()
                if (hint.length in 10..70 && !hint.contains(word.lowercase())) {
                    listOf(
                        "The author referred to $phrase — $hint — in the opening chapter.",
                        "Studying the role of $phrase makes the concept much easier to remember.",
                    )
                } else {
                    listOf(
                        "In the opening chapter, the author highlighted the significance of $phrase.",
                        "People often mention $phrase when discussing the subject in detail.",
                    )
                }
            }
        }
    }

    private fun polishSentence(raw: String): String {
        val trimmed = raw.trim().trim('"', '“', '”')
        if (trimmed.isEmpty()) return ""
        val capitalized = if (trimmed[0].isLowerCase()) {
            trimmed[0].uppercaseChar() + trimmed.substring(1)
        } else {
            trimmed
        }
        return if (capitalized.last() in setOf('.', '!', '?')) capitalized else "$capitalized."
    }
}
