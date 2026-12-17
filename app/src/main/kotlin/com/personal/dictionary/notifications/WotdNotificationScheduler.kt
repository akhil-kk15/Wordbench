package com.personal.dictionary.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.personal.dictionary.DictionaryApplication
import com.personal.dictionary.MainActivity
import com.personal.dictionary.R
import com.personal.dictionary.model.WordSummary
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

object WotdNotificationScheduler {

    const val CHANNEL_ID = "wotd_daily_channel"
    private const val NOTIFICATION_ID = 1001
    private const val WORK_NAME = "daily_word_of_the_day_reminder"

    fun computeInitialDelayMillis(
        now: ZonedDateTime,
        targetHour: Int,
        targetMinute: Int,
    ): Long {
        var next = now.withHour(targetHour).withMinute(targetMinute).withSecond(0).withNano(0)
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next).toMillis().coerceAtLeast(1000L)
    }

    fun scheduleDaily(context: Context, hour: Int, minute: Int) {
        ensureChannel(context)
        val initialDelay = computeInitialDelayMillis(ZonedDateTime.now(), hour, minute)
        val request = PeriodicWorkRequestBuilder<WotdNotificationWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun cancelDaily(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Word of the Day",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Daily offline Word of the Day reminder with pronunciation and meaning"
        }
        manager.createNotificationChannel(channel)
    }

    fun showNotificationForToday(context: Context) {
        val app = context.applicationContext as? DictionaryApplication ?: return
        val word = app.dictionaryRepository.getWordOfTheDayBlocking() ?: return
        showNotification(context, word)
    }

    fun showNotification(context: Context, word: WordSummary) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_WORD, word.word)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = buildString {
            append("Word of the Day: ")
            append(word.word)
            if (!word.phonetic.isNullOrBlank()) {
                append(" [${word.phonetic}]")
            }
        }
        val body = "(${word.primaryPos}) ${word.shortDef}"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_book)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
