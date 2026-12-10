package com.personal.dictionary.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.personal.dictionary.DictionaryApplication
import com.personal.dictionary.MainActivity
import com.personal.dictionary.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WordOfTheDayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsInternal(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, WordOfTheDayWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgetsInternal(context, manager, ids)
            }
        }

        private fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val app = context.applicationContext as? DictionaryApplication
            val word = runCatching {
                app?.dictionaryRepository?.getWordOfTheDayBlocking()
            }.getOrNull()

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_word_of_the_day)

                if (word != null) {
                    views.setTextViewText(R.id.widget_word, word.word)
                    val pronText = buildString {
                        if (!word.phonetic.isNullOrBlank()) {
                            append("[ ${word.phonetic} ]  •  ")
                        }
                        append(word.primaryPos)
                    }
                    views.setTextViewText(R.id.widget_pronunciation, pronText)
                    views.setTextViewText(R.id.widget_definition, word.shortDef)
                } else {
                    views.setTextViewText(R.id.widget_word, "Wordbench")
                    views.setTextViewText(R.id.widget_pronunciation, "Offline English Reference")
                    views.setTextViewText(R.id.widget_definition, "Tap to view today's Word of the Day.")
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    if (word != null) {
                        putExtra(MainActivity.EXTRA_OPEN_WORD, word.word)
                    }
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
