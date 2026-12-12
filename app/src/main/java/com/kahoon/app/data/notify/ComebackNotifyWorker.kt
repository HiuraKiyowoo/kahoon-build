package com.kahoon.app.data.notify

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kahoon.app.KahoonApp
import com.kahoon.app.MainActivity
import com.kahoon.app.R
import com.kahoon.app.util.localizedContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** One day in milliseconds; shared by the worker and the debug simulation. */
const val COMEBACK_DAY_MS = 24L * 60 * 60 * 1000

/** Day thresholds mapped to a 1-based stage number, ascending. */
private val COMEBACK_LADDER = listOf(1 to 1, 3 to 2, 5 to 3, 7 to 4, 14 to 5)

/** Highest stage whose day threshold the elapsed [days] has reached, or null before day 1. */
fun comebackStageForDays(days: Int): Int? = COMEBACK_LADDER.lastOrNull { days >= it.first }?.second

/**
 * "We miss you" nudge: once a day it checks how long the app has stayed unopened and posts a playful
 * notification. The tone escalates through a ladder of stages (day 1 → 3 → 5 → 7 → 14); each stage
 * announces only once, and opening the app resets the ladder so a returning user starts clean.
 */
class ComebackNotifyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as KahoonApp).container
        val settings = container.settingsStore.settings.first()
        if (!settings.notifyComeback) return Result.success()

        val lastSeen = container.settingsStore.lastSeen() ?: return Result.success()
        val days = ((System.currentTimeMillis() - lastSeen) / COMEBACK_DAY_MS).toInt()
        val stage = comebackStageForDays(days) ?: return Result.success()

        // Each stage fires once; the ladder is cleared whenever the app is opened again.
        if (stage <= container.settingsStore.comebackStage()) return Result.success()

        ComebackNotifier(applicationContext).post(stage)
        container.settingsStore.setComebackStage(stage)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "comeback_nudge"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ComebackNotifyWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        /** Runs the check right away; the settings screen uses it after toggling the switch on. */
        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<ComebackNotifyWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "${WORK_NAME}_now",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}

/** Posts the escalating "comeback" notification on its own channel; a silent no-op without permission. */
class ComebackNotifier(private val context: Context) {

    private val res get() = localizedContext(context).resources
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun ready(): Boolean = ensureChannel(
        context, manager, CHANNEL_ID,
        res.getString(R.string.system_channel_comeback_name),
        res.getString(R.string.system_channel_comeback_desc),
    )

    /** Posts a random line from the pool for [stage] (1-based, as returned by [comebackStageForDays]). */
    fun post(stage: Int) {
        if (!ready()) return
        val pool = res.getStringArray(arrayFor(stage))
        if (pool.isEmpty()) return
        val message = pool[Random.nextInt(pool.size)]

        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFY_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_kahoon)
            .setContentTitle(res.getString(R.string.system_comeback_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        manager.notify(NOTIFY_ID, notification)
    }

    /** Removes a lingering comeback notification; called when the user opens the app again. */
    fun dismiss() = manager.cancel(NOTIFY_ID)

    companion object {
        const val CHANNEL_ID = "comeback"
        const val NOTIFY_ID = 0xC0BE
        private val ARRAYS = arrayOf(
            R.array.system_comeback_day1,
            R.array.system_comeback_day3,
            R.array.system_comeback_day5,
            R.array.system_comeback_day7,
            R.array.system_comeback_day14,
        )
        private fun arrayFor(stage: Int) = ARRAYS[(stage - 1).coerceIn(0, ARRAYS.lastIndex)]
    }
}
