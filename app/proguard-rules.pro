# Wordbench ProGuard / R8 keep rules

# Keep WorkManager CoroutineWorker subclasses instantiated via reflection
-keep class com.personal.dictionary.notifications.WotdNotificationWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Keep AppWidgetProvider and Application entry points
-keep class com.personal.dictionary.widget.WordOfTheDayWidgetProvider { *; }
-keep class com.personal.dictionary.DictionaryApplication { *; }
