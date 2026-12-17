package com.personal.dictionary.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.personal.dictionary.model.DefinitionSense
import com.personal.dictionary.model.DictionaryStats
import com.personal.dictionary.model.WordDetail
import com.personal.dictionary.model.WordOfTheDayEntry
import com.personal.dictionary.model.WordSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.zip.GZIPInputStream

object WotdDateCalculator {
    // Stable base seed ("WORDBENC") mixed with each cycle index so every 735-day cycle
    // produces a fresh, completely shuffled permutation with zero alphabetical ordering
    // and zero repeats within a cycle, while staying identical across Home, Archive,
    // Widget, and Notifications for any given calendar date.
    private const val BASE_SEED = 0x574F5244_42454E43L
    private const val GOLDEN_GAMMA = -7046029254386353131L // 0x9E3779B97F4A7C15

    private data class CachedPermutation(
        val cycle: Long,
        val poolSize: Int,
        val order: IntArray,
    )

    @Volatile
    private var cache: CachedPermutation? = null

    fun rankForDate(date: LocalDate, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        val epochDay = date.toEpochDay()
        val sizeLong = poolSize.toLong()
        val cycle = Math.floorDiv(epochDay, sizeLong)
        val dayInCycle = Math.floorMod(epochDay, sizeLong).toInt()
        val order = permutationForCycle(cycle, poolSize)
        return order[dayInCycle]
    }

    private fun permutationForCycle(cycle: Long, poolSize: Int): IntArray {
        val current = cache
        if (current != null && current.cycle == cycle && current.poolSize == poolSize) {
            return current.order
        }
        val order = IntArray(poolSize) { it }
        val rng = kotlin.random.Random(BASE_SEED xor (cycle * GOLDEN_GAMMA))
        // Fisher-Yates shuffle for a uniform random permutation of all ranks
        for (i in poolSize - 1 downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = order[i]
            order[i] = order[j]
            order[j] = tmp
        }
        cache = CachedPermutation(cycle, poolSize, order)
        return order
    }
}

object MorphologyResolver {
    /**
     * Generates likely English base lemmas for regular inflected forms
     * (plurals, past tenses, -ing participles, comparatives/superlatives).
     */
    fun candidateLemmas(rawWord: String): List<String> {
        val w = rawWord.trim().lowercase()
        if (w.length < 4) return emptyList()
        val out = LinkedHashSet<String>()

        if (w.endsWith("ies") && w.length > 4) out.add(w.dropLast(3) + "y")
        if (w.endsWith("ves") && w.length > 4) {
            out.add(w.dropLast(3) + "f")
            out.add(w.dropLast(3) + "fe")
        }
        if (w.endsWith("es") && w.length > 4) {
            out.add(w.dropLast(2))
            out.add(w.dropLast(1))
        }
        if (w.endsWith("s") && !w.endsWith("ss") && w.length > 3) {
            out.add(w.dropLast(1))
        }

        if (w.endsWith("ied") && w.length > 4) out.add(w.dropLast(3) + "y")
        if (w.endsWith("ed") && w.length > 4) {
            val stem = w.dropLast(2)
            out.add(stem)
            out.add(stem + "e")
            if (stem.length >= 3 && stem[stem.length - 1] == stem[stem.length - 2]) {
                out.add(stem.dropLast(1))
            }
        }

        if (w.endsWith("ying") && w.length > 5) out.add(w.dropLast(4) + "ie")
        if (w.endsWith("ing") && w.length > 5) {
            val stem = w.dropLast(3)
            out.add(stem)
            out.add(stem + "e")
            if (stem.length >= 3 && stem[stem.length - 1] == stem[stem.length - 2]) {
                out.add(stem.dropLast(1))
            }
        }

        if (w.endsWith("ier") && w.length > 4) out.add(w.dropLast(3) + "y")
        if (w.endsWith("iest") && w.length > 5) out.add(w.dropLast(4) + "y")
        if (w.endsWith("er") && w.length > 4) {
            val stem = w.dropLast(2)
            out.add(stem)
            out.add(stem + "e")
            if (stem.length >= 3 && stem[stem.length - 1] == stem[stem.length - 2]) {
                out.add(stem.dropLast(1))
            }
        }
        if (w.endsWith("est") && w.length > 5) {
            val stem = w.dropLast(3)
            out.add(stem)
            out.add(stem + "e")
            if (stem.length >= 3 && stem[stem.length - 1] == stem[stem.length - 2]) {
                out.add(stem.dropLast(1))
            }
        }

        out.remove(w)
        return out.toList()
    }
}

class DictionaryDatabaseHelper(private val context: Context) {

    companion object {
        private const val ASSET_GZ_NAME = "dictionary.db.bin"
        private const val DB_NAME = "dictionary.db"
        private const val PREFS_NAME = "dictionary_db_meta"
        private const val KEY_INSTALLED_VERSION = "installed_db_version"
        private const val CURRENT_DB_VERSION = 3
    }

    private val initMutex = Mutex()
    @Volatile
    private var database: SQLiteDatabase? = null
    @Volatile
    private var cachedWotdCount: Int = 0

    suspend fun ensureReady(): SQLiteDatabase = withContext(Dispatchers.IO) {
        database?.takeIf { it.isOpen }?.let { return@withContext it }

        initMutex.withLock {
            database?.takeIf { it.isOpen }?.let { return@withLock it }

            val dbFile = context.getDatabasePath(DB_NAME)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val installedVersion = prefs.getInt(KEY_INSTALLED_VERSION, 0)

            if (!dbFile.exists() || dbFile.length() == 0L || installedVersion != CURRENT_DB_VERSION) {
                unpackCompressedDatabase(dbFile)
                prefs.edit().putInt(KEY_INSTALLED_VERSION, CURRENT_DB_VERSION).apply()
            }

            val opened = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
            )
            database = opened
            cachedWotdCount = queryWotdCountInternal(opened)
            opened
        }
    }

    /** Synchronous entry point for widgets / background workers on worker threads. */
    fun ensureReadyBlocking(): SQLiteDatabase {
        database?.takeIf { it.isOpen }?.let { return it }
        synchronized(this) {
            database?.takeIf { it.isOpen }?.let { return it }
            val dbFile = context.getDatabasePath(DB_NAME)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val installedVersion = prefs.getInt(KEY_INSTALLED_VERSION, 0)
            if (!dbFile.exists() || dbFile.length() == 0L || installedVersion != CURRENT_DB_VERSION) {
                unpackCompressedDatabase(dbFile)
                prefs.edit().putInt(KEY_INSTALLED_VERSION, CURRENT_DB_VERSION).apply()
            }
            val opened = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
            )
            database = opened
            cachedWotdCount = queryWotdCountInternal(opened)
            return opened
        }
    }

    private fun unpackCompressedDatabase(targetFile: File) {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "$DB_NAME.tmp")
        if (tempFile.exists()) tempFile.delete()

        context.assets.open(ASSET_GZ_NAME).use { assetStream ->
            GZIPInputStream(assetStream, 65536).use { gzipStream ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        val read = gzipStream.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun queryWotdCountInternal(db: SQLiteDatabase): Int {
        db.rawQuery("SELECT COUNT(*) FROM words WHERE wotd_rank IS NOT NULL", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    suspend fun getStats(): DictionaryStats = withContext(Dispatchers.IO) {
        val db = ensureReady()
        val map = mutableMapOf<String, String>()
        db.rawQuery("SELECT key, value FROM metadata", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        DictionaryStats(
            wordCount = map["word_count"]?.toIntOrNull() ?: 0,
            definitionCount = map["definition_count"]?.toIntOrNull() ?: 0,
            wotdCount = map["wotd_count"]?.toIntOrNull() ?: cachedWotdCount,
        )
    }

    suspend fun searchWords(rawQuery: String, limit: Int = 35): List<WordSummary> =
        withContext(Dispatchers.IO) {
            val q = rawQuery.trim().lowercase()
            if (q.isEmpty()) return@withContext emptyList()
            val db = ensureReady()

            val results = LinkedHashMap<Long, WordSummary>(limit)
            val upperBound = computePrefixUpperBound(q)

            // 1. Exact inflection / morphological base lemma check so queries like "went" or "studied" surface their base word immediately
            resolveInflectedLemma(db, q)?.let { baseLemma ->
                db.rawQuery(
                    "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE word_lower = ? LIMIT 1",
                    arrayOf(baseLemma)
                ).use { c ->
                    if (c.moveToFirst()) {
                        val summary = c.toWordSummary()
                        results[summary.id] = summary
                    }
                }
            }

            // 2. Fast B-tree range scan for exact & prefix matches, ranked by exactness + frequency
            val prefixSql = """
                SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency
                FROM words
                WHERE word_lower >= ? AND word_lower < ?
                ORDER BY
                    CASE WHEN word_lower = ? THEN 0 ELSE 1 END,
                    frequency DESC,
                    LENGTH(word_lower) ASC,
                    word_lower ASC
                LIMIT ?
            """.trimIndent()

            db.rawQuery(prefixSql, arrayOf(q, upperBound, q, limit.toString())).use { c ->
                while (c.moveToNext()) {
                    val summary = c.toWordSummary()
                    results.putIfAbsent(summary.id, summary)
                }
            }

            // 3. If few prefix matches and query >= 3 chars, also find substring matches in headwords
            if (results.size < 12 && q.length >= 3) {
                val remaining = limit - results.size
                val likeArg = "%$q%"
                val subSql = """
                    SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency
                    FROM words
                    WHERE word_lower LIKE ?
                    ORDER BY frequency DESC, LENGTH(word_lower) ASC
                    LIMIT ?
                """.trimIndent()
                db.rawQuery(subSql, arrayOf(likeArg, remaining.toString())).use { c ->
                    while (c.moveToNext()) {
                        val summary = c.toWordSummary()
                        results.putIfAbsent(summary.id, summary)
                    }
                }
            }

            results.values.toList()
        }

    suspend fun searchByMeaning(rawQuery: String, limit: Int = 25): List<WordSummary> =
        withContext(Dispatchers.IO) {
            val q = rawQuery.trim().lowercase()
            if (q.length < 3) return@withContext emptyList()
            val db = ensureReady()
            val list = mutableListOf<WordSummary>()
            val sql = """
                SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency
                FROM words
                WHERE short_def LIKE ?
                ORDER BY frequency DESC, LENGTH(word_lower) ASC
                LIMIT ?
            """.trimIndent()
            db.rawQuery(sql, arrayOf("%$q%", limit.toString())).use { c ->
                while (c.moveToNext()) {
                    list.add(c.toWordSummary())
                }
            }
            list
        }

    suspend fun getWordDetail(word: String, isBookmarked: Boolean = false): WordDetail? =
        withContext(Dispatchers.IO) {
            val db = ensureReady()
            var wLower = word.trim().replace('’', '\'').lowercase()
            if (wLower.endsWith("'s") && wLower.length > 2) {
                wLower = wLower.dropLast(2)
            }
            wLower = wLower.trim('\'', '-')
            var summary = db.rawQuery(
                "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE word_lower = ? LIMIT 1",
                arrayOf(wLower)
            ).use { c ->
                if (c.moveToFirst()) c.toWordSummary() else null
            }

            // Fallback to irregular inflection table or regular English stemmer
            if (summary == null) {
                val resolved = resolveInflectedLemma(db, wLower)
                if (resolved != null) {
                    summary = db.rawQuery(
                        "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE word_lower = ? LIMIT 1",
                        arrayOf(resolved)
                    ).use { c ->
                        if (c.moveToFirst()) c.toWordSummary() else null
                    }
                }
            }

            summary ?: return@withContext null

            val defsByPos = LinkedHashMap<String, MutableList<DefinitionSense>>()
            db.rawQuery(
                """
                SELECT id, pos, sense_order, definition, examples, synonyms, antonyms
                FROM definitions
                WHERE word_id = ?
                ORDER BY sense_order ASC
                """.trimIndent(),
                arrayOf(summary.id.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val pos = c.getString(1)
                    val examplesRaw = c.getString(4)
                    val synRaw = c.getString(5)
                    val antRaw = c.getString(6)
                    val sense = DefinitionSense(
                        id = c.getLong(0),
                        pos = pos,
                        senseOrder = c.getInt(2),
                        definition = c.getString(3),
                        examples = examplesRaw?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
                        synonyms = synRaw?.split(", ")?.filter { it.isNotBlank() } ?: emptyList(),
                        antonyms = antRaw?.split(", ")?.filter { it.isNotBlank() } ?: emptyList(),
                    )
                    defsByPos.getOrPut(pos) { mutableListOf() }.add(sense)
                }
            }

            val synonyms = mutableListOf<String>()
            val antonyms = mutableListOf<String>()
            val related = mutableListOf<String>()
            db.rawQuery(
                "SELECT related_word, relation_type FROM word_relations WHERE word_id = ?",
                arrayOf(summary.id.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    val relWord = c.getString(0)
                    when (c.getString(1)) {
                        "syn" -> synonyms.add(relWord)
                        "ant" -> antonyms.add(relWord)
                        else -> related.add(relWord)
                    }
                }
            }

            WordDetail(
                id = summary.id,
                word = summary.word,
                phonetic = summary.phonetic,
                ipa = summary.ipa,
                primaryPos = summary.primaryPos,
                shortDef = summary.shortDef,
                definitionsByPos = defsByPos,
                synonyms = synonyms.distinct(),
                antonyms = antonyms.distinct(),
                relatedWords = related.distinct(),
                isBookmarked = isBookmarked,
            )
        }

    fun getWordOfTheDayBlocking(date: LocalDate = LocalDate.now()): WordSummary? {
        val db = ensureReadyBlocking()
        val count = if (cachedWotdCount > 0) cachedWotdCount else queryWotdCountInternal(db)
        if (count <= 0) return null
        val rank = WotdDateCalculator.rankForDate(date, count)
        return db.rawQuery(
            "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE wotd_rank = ? LIMIT 1",
            arrayOf(rank.toString())
        ).use { c ->
            if (c.moveToFirst()) c.toWordSummary() else null
        }
    }

    suspend fun getWordOfTheDay(date: LocalDate = LocalDate.now()): WordSummary? =
        withContext(Dispatchers.IO) {
            ensureReady()
            getWordOfTheDayBlocking(date)
        }

    suspend fun getWordOfTheDayArchive(
        today: LocalDate = LocalDate.now(),
        days: Int = 30
    ): List<WordOfTheDayEntry> = withContext(Dispatchers.IO) {
        val db = ensureReady()
        val count = if (cachedWotdCount > 0) cachedWotdCount else queryWotdCountInternal(db)
        if (count <= 0) return@withContext emptyList()

        val datesAndRanks = (0 until days).map { offset ->
            val date = today.minusDays(offset.toLong())
            date to WotdDateCalculator.rankForDate(date, count)
        }
        val uniqueRanks = datesAndRanks.map { it.second }.distinct()
        val byRank = mutableMapOf<Int, WordSummary>()
        // Chunk IN(...) clauses to stay safely below SQLite's 999-parameter limit on Android 8–10
        for (chunk in uniqueRanks.chunked(500)) {
            val placeholders = chunk.joinToString(",") { "?" }
            val args = chunk.map { it.toString() }.toTypedArray()
            db.rawQuery(
                "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency, wotd_rank FROM words WHERE wotd_rank IN ($placeholders)",
                args
            ).use { c ->
                while (c.moveToNext()) {
                    val rank = c.getInt(7)
                    byRank[rank] = c.toWordSummary()
                }
            }
        }

        datesAndRanks.mapNotNull { (date, rank) ->
            byRank[rank]?.let { summary ->
                WordOfTheDayEntry(
                    date = date,
                    word = summary,
                    isToday = date == today,
                )
            }
        }
    }

    suspend fun getRandomWord(preferCurated: Boolean = true): WordSummary? =
        withContext(Dispatchers.IO) {
            val db = ensureReady()
            val sql = if (preferCurated) {
                "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE wotd_rank IS NOT NULL ORDER BY RANDOM() LIMIT 1"
            } else {
                "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE phonetic IS NOT NULL AND frequency > 0 ORDER BY RANDOM() LIMIT 1"
            }
            db.rawQuery(sql, null).use { c ->
                if (c.moveToFirst()) c.toWordSummary() else null
            }
        }

    suspend fun getCuratedStudyPool(limit: Int = 40): List<WordSummary> =
        withContext(Dispatchers.IO) {
            val db = ensureReady()
            val list = mutableListOf<WordSummary>()
            db.rawQuery(
                "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE wotd_rank IS NOT NULL ORDER BY RANDOM() LIMIT ?",
                arrayOf(limit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    list.add(c.toWordSummary())
                }
            }
            list
        }

    suspend fun getWordCloudCandidates(limit: Int = 60): List<WordSummary> =
        withContext(Dispatchers.IO) {
            val db = ensureReady()
            val list = mutableListOf<WordSummary>()
            // Mix curated literary words with shorter common words (3-13 chars, single word)
            // so the 2D word cloud has both bold hero words and tight gap-fillers.
            val curatedLimit = (limit * 2) / 3
            val commonLimit = limit - curatedLimit
            db.rawQuery(
                """
                SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency
                FROM words
                WHERE wotd_rank IS NOT NULL
                  AND word NOT LIKE '% %'
                  AND LENGTH(word) BETWEEN 4 AND 13
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent(),
                arrayOf(curatedLimit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    list.add(c.toWordSummary())
                }
            }
            db.rawQuery(
                """
                SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency
                FROM words
                WHERE frequency >= 3
                  AND word NOT LIKE '% %'
                  AND word NOT LIKE '%-%'
                  AND LENGTH(word) BETWEEN 3 AND 7
                ORDER BY RANDOM()
                LIMIT ?
                """.trimIndent(),
                arrayOf(commonLimit.toString())
            ).use { c ->
                while (c.moveToNext()) {
                    list.add(c.toWordSummary())
                }
            }
            list.distinctBy { it.word.lowercase() }.shuffled()
        }

    suspend fun getWordsByExactNames(words: List<String>): List<WordSummary> =
        withContext(Dispatchers.IO) {
            if (words.isEmpty()) return@withContext emptyList()
            val db = ensureReady()
            val lowered = words.map { it.lowercase() }.distinct()
            val list = mutableListOf<WordSummary>()
            // Chunk IN(...) clauses to stay safely below SQLite's 999-parameter limit on Android 8–10
            for (chunk in lowered.chunked(500)) {
                val placeholders = chunk.joinToString(",") { "?" }
                db.rawQuery(
                    "SELECT id, word, phonetic, ipa, primary_pos, short_def, frequency FROM words WHERE word_lower IN ($placeholders)",
                    chunk.toTypedArray()
                ).use { c ->
                    while (c.moveToNext()) {
                        list.add(c.toWordSummary())
                    }
                }
            }
            list
        }

    private fun resolveInflectedLemma(db: SQLiteDatabase, wordLower: String): String? {
        // 1. Check bundled irregular inflections table (e.g. went -> go, children -> child, better -> good)
        val fromTable = runCatching {
            db.rawQuery(
                "SELECT lemma_lower FROM inflections WHERE form_lower = ? LIMIT 1",
                arrayOf(wordLower)
            ).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
        if (fromTable != null) return fromTable

        // 2. Check regular English morphological candidates (e.g. studied -> study, stopped -> stop)
        val candidates = MorphologyResolver.candidateLemmas(wordLower)
        if (candidates.isEmpty()) return null
        val placeholders = candidates.joinToString(",") { "?" }
        return db.rawQuery(
            "SELECT word_lower FROM words WHERE word_lower IN ($placeholders) ORDER BY frequency DESC LIMIT 1",
            candidates.toTypedArray()
        ).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    private fun computePrefixUpperBound(prefix: String): String {
        val lastChar = prefix.last()
        return prefix.dropLast(1) + (lastChar + 1)
    }

    private fun android.database.Cursor.toWordSummary(): WordSummary = WordSummary(
        id = getLong(0),
        word = getString(1),
        phonetic = getString(2),
        ipa = getString(3),
        primaryPos = getString(4),
        shortDef = getString(5),
        frequency = getInt(6),
    )
}
