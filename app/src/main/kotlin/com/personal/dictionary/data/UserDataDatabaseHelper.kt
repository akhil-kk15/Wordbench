package com.personal.dictionary.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.personal.dictionary.model.SavedWordItem
import com.personal.dictionary.model.SearchHistoryItem
import com.personal.dictionary.model.WordSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class UserDataDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "user_data.db"
        private const val DB_VERSION = 1
        private const val MAX_HISTORY_ITEMS = 60
    }

    private val _savedWords = MutableStateFlow<List<SavedWordItem>>(emptyList())
    val savedWords: StateFlow<List<SavedWordItem>> = _savedWords.asStateFlow()

    private val _savedWordKeys = MutableStateFlow<Set<String>>(emptySet())
    val savedWordKeys: StateFlow<Set<String>> = _savedWordKeys.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<SearchHistoryItem>>(emptyList())
    val searchHistory: StateFlow<List<SearchHistoryItem>> = _searchHistory.asStateFlow()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE saved_words (
                word_lower TEXT PRIMARY KEY,
                word TEXT NOT NULL,
                phonetic TEXT,
                primary_pos TEXT NOT NULL,
                short_def TEXT NOT NULL,
                saved_at INTEGER NOT NULL,
                mastery_level INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE search_history (
                word_lower TEXT PRIMARY KEY,
                word TEXT NOT NULL,
                searched_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        loadSavedWordsInternal()
        loadHistoryInternal()
    }

    suspend fun toggleBookmark(word: WordSummary): Boolean = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val key = word.word.lowercase()
        val exists = db.rawQuery(
            "SELECT 1 FROM saved_words WHERE word_lower = ? LIMIT 1",
            arrayOf(key)
        ).use { it.moveToFirst() }

        val nowBookmarked = if (exists) {
            db.delete("saved_words", "word_lower = ?", arrayOf(key))
            false
        } else {
            val values = ContentValues().apply {
                put("word_lower", key)
                put("word", word.word)
                put("phonetic", word.phonetic)
                put("primary_pos", word.primaryPos)
                put("short_def", word.shortDef)
                put("saved_at", System.currentTimeMillis())
                put("mastery_level", 0)
            }
            db.insertWithOnConflict("saved_words", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
        loadSavedWordsInternal()
        nowBookmarked
    }

    suspend fun updateMastery(word: String, masteryLevel: Int) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("mastery_level", masteryLevel.coerceIn(0, 2))
        }
        writableDatabase.update(
            "saved_words",
            values,
            "word_lower = ?",
            arrayOf(word.lowercase())
        )
        loadSavedWordsInternal()
    }

    suspend fun removeSavedWord(word: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("saved_words", "word_lower = ?", arrayOf(word.lowercase()))
        loadSavedWordsInternal()
    }

    suspend fun isBookmarked(word: String): Boolean = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery(
            "SELECT 1 FROM saved_words WHERE word_lower = ? LIMIT 1",
            arrayOf(word.lowercase())
        ).use { it.moveToFirst() }
    }

    suspend fun recordSearch(word: String) = withContext(Dispatchers.IO) {
        val trimmed = word.trim()
        if (trimmed.isEmpty()) return@withContext
        val db = writableDatabase
        val values = ContentValues().apply {
            put("word_lower", trimmed.lowercase())
            put("word", trimmed)
            put("searched_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict("search_history", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL(
            """
            DELETE FROM search_history
            WHERE word_lower NOT IN (
                SELECT word_lower FROM search_history ORDER BY searched_at DESC LIMIT $MAX_HISTORY_ITEMS
            )
            """.trimIndent()
        )
        loadHistoryInternal()
    }

    suspend fun removeHistoryItem(word: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("search_history", "word_lower = ?", arrayOf(word.lowercase()))
        loadHistoryInternal()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        writableDatabase.delete("search_history", null, null)
        loadHistoryInternal()
    }

    private fun loadSavedWordsInternal() {
        val list = mutableListOf<SavedWordItem>()
        readableDatabase.rawQuery(
            "SELECT word, phonetic, primary_pos, short_def, saved_at, mastery_level FROM saved_words ORDER BY saved_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    SavedWordItem(
                        word = c.getString(0),
                        phonetic = c.getString(1),
                        primaryPos = c.getString(2),
                        shortDef = c.getString(3),
                        savedAtMillis = c.getLong(4),
                        masteryLevel = c.getInt(5),
                    )
                )
            }
        }
        _savedWords.value = list
        _savedWordKeys.value = list.map { it.word.lowercase() }.toSet()
    }

    private fun loadHistoryInternal() {
        val list = mutableListOf<SearchHistoryItem>()
        readableDatabase.rawQuery(
            "SELECT word, searched_at FROM search_history ORDER BY searched_at DESC LIMIT $MAX_HISTORY_ITEMS",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    SearchHistoryItem(
                        word = c.getString(0),
                        searchedAtMillis = c.getLong(1),
                    )
                )
            }
        }
        _searchHistory.value = list
    }
}
