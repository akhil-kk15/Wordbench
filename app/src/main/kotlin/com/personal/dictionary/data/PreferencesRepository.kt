package com.personal.dictionary.data

import android.content.Context
import com.personal.dictionary.model.PronunciationStyle
import com.personal.dictionary.model.TtsAccent
import com.personal.dictionary.model.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesRepository(context: Context) {

    companion object {
        private const val PREFS_NAME = "dictionary_user_prefs"
        private const val KEY_PRON_STYLE = "pronunciation_style"
        private const val KEY_WOTD_NOTIFY = "wotd_notify_enabled"
        private const val KEY_WOTD_HOUR = "wotd_notify_hour"
        private const val KEY_WOTD_MINUTE = "wotd_notify_minute"
        private const val KEY_TTS_ACCENT = "tts_accent"
        private const val KEY_DARK_MODE = "dark_mode_pref"
        private const val KEY_TAP_DEF_WORDS = "tap_def_words"
        private const val KEY_SHOW_USAGE = "show_usage_in_sentence"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _preferences = MutableStateFlow(readPrefs())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun readPrefs(): UserPreferences {
        val styleName = prefs.getString(KEY_PRON_STYLE, PronunciationStyle.PHONETIC_RESPELLING.name)
        val style = runCatching { PronunciationStyle.valueOf(styleName ?: "") }
            .getOrDefault(PronunciationStyle.PHONETIC_RESPELLING)
        val accentName = prefs.getString(KEY_TTS_ACCENT, TtsAccent.US.name)
        val accent = runCatching { TtsAccent.valueOf(accentName ?: "") }.getOrDefault(TtsAccent.US)

        return UserPreferences(
            pronunciationStyle = style,
            wotdNotificationEnabled = prefs.getBoolean(KEY_WOTD_NOTIFY, false),
            wotdNotificationHour = prefs.getInt(KEY_WOTD_HOUR, 8),
            wotdNotificationMinute = prefs.getInt(KEY_WOTD_MINUTE, 30),
            ttsAccent = accent,
            darkModePreference = prefs.getInt(KEY_DARK_MODE, 0),
            tapWordsInDefinitions = prefs.getBoolean(KEY_TAP_DEF_WORDS, true),
            showUsageInSentence = prefs.getBoolean(KEY_SHOW_USAGE, true),
        )
    }

    fun setPronunciationStyle(style: PronunciationStyle) {
        prefs.edit().putString(KEY_PRON_STYLE, style.name).apply()
        _preferences.value = _preferences.value.copy(pronunciationStyle = style)
    }

    fun setTtsAccent(accent: TtsAccent) {
        prefs.edit().putString(KEY_TTS_ACCENT, accent.name).apply()
        _preferences.value = _preferences.value.copy(ttsAccent = accent)
    }

    fun setWotdNotification(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean(KEY_WOTD_NOTIFY, enabled)
            .putInt(KEY_WOTD_HOUR, hour)
            .putInt(KEY_WOTD_MINUTE, minute)
            .apply()
        _preferences.value = _preferences.value.copy(
            wotdNotificationEnabled = enabled,
            wotdNotificationHour = hour,
            wotdNotificationMinute = minute,
        )
    }

    fun setDarkModePreference(mode: Int) {
        prefs.edit().putInt(KEY_DARK_MODE, mode.coerceIn(0, 2)).apply()
        _preferences.value = _preferences.value.copy(darkModePreference = mode.coerceIn(0, 2))
    }

    fun setTapWordsInDefinitions(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TAP_DEF_WORDS, enabled).apply()
        _preferences.value = _preferences.value.copy(tapWordsInDefinitions = enabled)
    }

    fun setShowUsageInSentence(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_USAGE, enabled).apply()
        _preferences.value = _preferences.value.copy(showUsageInSentence = enabled)
    }
}
