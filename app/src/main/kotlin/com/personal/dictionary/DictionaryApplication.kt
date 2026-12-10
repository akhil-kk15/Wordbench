package com.personal.dictionary

import android.app.Application
import com.personal.dictionary.audio.PronunciationSpeaker
import com.personal.dictionary.data.DictionaryDatabaseHelper
import com.personal.dictionary.data.DictionaryRepository
import com.personal.dictionary.data.PreferencesRepository
import com.personal.dictionary.data.UserDataDatabaseHelper

class DictionaryApplication : Application() {

    lateinit var dictionaryDatabaseHelper: DictionaryDatabaseHelper
        private set

    lateinit var userDataDatabaseHelper: UserDataDatabaseHelper
        private set

    lateinit var preferencesRepository: PreferencesRepository
        private set

    lateinit var dictionaryRepository: DictionaryRepository
        private set

    lateinit var pronunciationSpeaker: PronunciationSpeaker
        private set

    override fun onCreate() {
        super.onCreate()
        dictionaryDatabaseHelper = DictionaryDatabaseHelper(this)
        userDataDatabaseHelper = UserDataDatabaseHelper(this)
        preferencesRepository = PreferencesRepository(this)
        dictionaryRepository = DictionaryRepository(
            dictionaryDb = dictionaryDatabaseHelper,
            userDataDb = userDataDatabaseHelper,
            preferencesRepo = preferencesRepository,
        )
        pronunciationSpeaker = PronunciationSpeaker(this)
    }

    override fun onTerminate() {
        pronunciationSpeaker.shutdown()
        super.onTerminate()
    }
}
