package com.ablanco.workoutjournal

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.edit
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

internal const val ACTION_DAILY_REMINDER = "com.ablanco.workoutjournal.action.DAILY_REMINDER"
internal const val REMINDER_CHANNEL_ID = "daily_workout_reminders"
internal const val REMINDER_NOTIFICATION_ID = 1001

private const val REMINDER_ALARM_REQUEST_CODE = 1
private const val REMINDER_CONTENT_REQUEST_CODE = 2
private const val PREFS_NAME = "daily_reminders"
private const val KEY_LAST_NOTIFIED_DATE = "last_notified_date"
private const val KEY_NOTIFIED_SLOTS = "notified_slots"
private const val KEY_LAST_SCHEDULED_TRIGGER_MILLIS = "last_scheduled_trigger_millis"
private const val KEY_PERMISSION_REQUESTED = "permission_requested"
private const val PINE_ARGB = 0xFF163E34.toInt()
private const val LOG_TAG = "DailyReminder"

internal class SharedPrefsReminderStore(context: Context) : ReminderStateStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun notifiedSlots(): Set<ReminderSlot> {
        val rawSlots = if (prefs.contains(KEY_NOTIFIED_SLOTS)) {
            prefs.getString(KEY_NOTIFIED_SLOTS, "")
        } else {
            null
        }
        val legacyDate = prefs.getString(KEY_LAST_NOTIFIED_DATE, null)
        return decodeLegacyReminderSlots(rawSlots, legacyDate)
    }

    // Runs on Dispatchers.IO inside BroadcastReceiver.goAsync(); flush before pendingResult.finish().
    @SuppressLint("ApplySharedPref")
    override fun recordNotifiedSlot(slot: ReminderSlot) {
        val updated = pruneReminderSlots(notifiedSlots() + slot, slot.date)
        prefs.edit(commit = true) {
            putString(KEY_NOTIFIED_SLOTS, encodeReminderSlots(updated))
            remove(KEY_LAST_NOTIFIED_DATE)
        }
    }

    override fun lastScheduledTriggerMillis(): Long? =
        if (prefs.contains(KEY_LAST_SCHEDULED_TRIGGER_MILLIS)) {
            prefs.getLong(KEY_LAST_SCHEDULED_TRIGGER_MILLIS, 0L)
        } else {
            null
        }

    // Runs on Dispatchers.IO inside BroadcastReceiver.goAsync(); flush before pendingResult.finish().
    @SuppressLint("ApplySharedPref")
    override fun recordScheduledTriggerMillis(triggerMillis: Long?) {
        prefs.edit(commit = true) {
            if (triggerMillis == null) {
                remove(KEY_LAST_SCHEDULED_TRIGGER_MILLIS)
            } else {
                putLong(KEY_LAST_SCHEDULED_TRIGGER_MILLIS, triggerMillis)
            }
        }
    }

    fun wasPermissionRequested(): Boolean = prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)

    fun markPermissionRequested() {
        prefs.edit {
            putBoolean(KEY_PERMISSION_REQUESTED, true)
        }
    }
}

internal class AlarmManagerReminderScheduler(context: Context) : ReminderAlarmScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    private fun pendingIntent(flags: Int): PendingIntent? {
        val intent = Intent(appContext, DailyReminderReceiver::class.java)
            .setAction(ACTION_DAILY_REMINDER)
        return PendingIntent.getBroadcast(
            appContext,
            REMINDER_ALARM_REQUEST_CODE,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun schedule(triggerAt: Instant) {
        val operation = checkNotNull(pendingIntent(PendingIntent.FLAG_UPDATE_CURRENT))
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt.toEpochMilli(),
            operation,
        )
    }

    override fun cancel() {
        val operation = pendingIntent(PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager.cancel(operation)
        operation.cancel()
    }
}

internal class AndroidReminderNotifier(context: Context) : ReminderNotifier {
    private val appContext = context.applicationContext
    private val notificationManager = appContext.getSystemService(NotificationManager::class.java)

    override fun show(content: ReminderContent): Boolean {
        if (!DailyReminders.canPostNotifications(appContext)) {
            return false
        }
        val language = (appContext as? JournalApp)?.settingsStore?.load()?.language ?: AppLanguage.En
        DailyReminders.ensureChannel(appContext, language)
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            appContext,
            REMINDER_CONTENT_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(appContext, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(PINE_ARGB)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentTitle(content.title)
            .setContentText(content.summary)
            .setStyle(Notification.BigTextStyle().bigText(content.expandedText))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(REMINDER_NOTIFICATION_ID, notification)
        return true
    }

    override fun cancel() {
        notificationManager.cancel(REMINDER_NOTIFICATION_ID)
    }
}

internal object DailyReminders {
    private val mutex = Mutex()

    fun ensureChannel(context: Context, language: AppLanguage? = null) {
        val appContext = context.applicationContext
        val resolvedLanguage = language
            ?: (appContext as? JournalApp)?.settingsStore?.load()?.language
            ?: AppLanguage.En
        val strings = appStrings(resolvedLanguage)
        val manager = appContext.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            strings.reminderChannelName,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = strings.reminderChannelDescription
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        val appContext = context.applicationContext
        val granted = appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return false
        return appContext.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }

    fun hasRequestedPermission(context: Context): Boolean =
        SharedPrefsReminderStore(context).wasPermissionRequested()

    fun markPermissionRequested(context: Context) {
        SharedPrefsReminderStore(context).markPermissionRequested()
    }

    fun coordinator(
        context: Context,
        zone: () -> ZoneId = { ZoneId.systemDefault() },
    ): DailyReminderCoordinator {
        val app = context.applicationContext as JournalApp
        return DailyReminderCoordinator(
            loadSessions = { app.database.sessions().sessions() },
            store = SharedPrefsReminderStore(app),
            scheduler = AlarmManagerReminderScheduler(app),
            notifier = AndroidReminderNotifier(app),
            canNotify = { canPostNotifications(app) },
            loadSettings = { app.settingsStore.load() },
            zone = zone,
            mutex = mutex,
        )
    }

    fun syncAsync(context: Context, forceReschedule: Boolean = false) {
        val app = context.applicationContext as JournalApp
        app.applicationScope.launch {
            try {
                coordinator(app).sync(forceReschedule = forceReschedule)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(LOG_TAG, "Failed to sync daily reminder schedule", failure)
            }
        }
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val isTrigger = action == ACTION_DAILY_REMINDER
        val forceReschedule = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        val isReschedule = forceReschedule ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED
        if (!isTrigger && !isReschedule) return

        val overrideZone = if (action == Intent.ACTION_TIMEZONE_CHANGED) {
            intent.getStringExtra(Intent.EXTRA_TIMEZONE)?.let(::parseZoneIdOrNull)
        } else {
            null
        }
        val app = context.applicationContext as? JournalApp ?: return
        val pendingResult = goAsync()
        app.applicationScope.launch {
            try {
                val coordinator = DailyReminders.coordinator(
                    context = app,
                    zone = { overrideZone ?: ZoneId.systemDefault() },
                )
                if (isTrigger) {
                    coordinator.handleTrigger()
                } else {
                    coordinator.sync(forceReschedule = forceReschedule)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e(LOG_TAG, "Failed to handle reminder broadcast: $action", failure)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

private fun parseZoneIdOrNull(id: String): ZoneId? = try {
    ZoneId.of(id)
} catch (_: DateTimeException) {
    null
}
