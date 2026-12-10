package com.personal.dictionary.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.personal.dictionary.DictionaryApplication
import com.personal.dictionary.widget.WordOfTheDayWidgetProvider

class WotdNotificationWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DictionaryApplication ?: return Result.failure()
        val word = app.dictionaryRepository.getWordOfTheDay() ?: return Result.retry()
        WotdNotificationScheduler.showNotification(applicationContext, word)
        WordOfTheDayWidgetProvider.refreshAllWidgets(applicationContext)
        return Result.success()
    }
}
