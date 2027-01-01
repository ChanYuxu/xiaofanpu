package com.xiaofanpu.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.TimeZone;

public final class ReminderScheduler {
    public static final String DEFAULT_REMINDER_TIME = "08:00";
    public static final String EXTRA_REMINDER_TYPE = "reminder_type";
    public static final String REMINDER_TYPE_DAILY = "daily";
    public static final String REMINDER_TYPE_WEEKLY_SHOPPING = "weekly_shopping";

    private static final String PREFS = "xiaofanpu";
    private static final String KEY_REMINDER_TIME = "reminder_time";
    private static final String KEY_ALARM_STYLE = "reminder_alarm_style";
    private static final int DAILY_REQUEST_CODE = 20260617;
    private static final int WEEKLY_SHOPPING_REQUEST_CODE = 20260621;
    private static final TimeZone CHINA_TZ = TimeZone.getTimeZone("Asia/Shanghai");

    private ReminderScheduler() {
    }

    public static String getReminderTime(Context context) {
        String savedTime = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_REMINDER_TIME, DEFAULT_REMINDER_TIME);
        String normalizedTime = normalizeReminderTime(savedTime);
        return normalizedTime == null ? DEFAULT_REMINDER_TIME : normalizedTime;
    }

    public static boolean saveReminderTime(Context context, String time) {
        String normalizedTime = normalizeReminderTime(time);

        if (normalizedTime == null) {
            return false;
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_REMINDER_TIME, normalizedTime)
                .apply();
        return true;
    }

    public static boolean isAlarmStyle(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_ALARM_STYLE, false);
    }

    public static void saveAlarmStyle(Context context, boolean alarmStyle) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ALARM_STYLE, alarmStyle)
                .apply();
    }

    public static boolean isValidReminderTime(String time) {
        return normalizeReminderTime(time) != null;
    }

    public static void scheduleDaily(Context context) {
        scheduleDaily(context, getReminderTime(context));
    }

    public static void scheduleDaily(Context context, String time) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            return;
        }

        String normalizedTime = normalizeReminderTime(time);

        if (normalizedTime == null) {
            normalizedTime = DEFAULT_REMINDER_TIME;
        }

        String[] timeParts = normalizedTime.split(":");
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                DAILY_REQUEST_CODE,
                reminderIntent(context, REMINDER_TYPE_DAILY),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
        Calendar trigger = Calendar.getInstance(CHINA_TZ);
        trigger.set(Calendar.HOUR_OF_DAY, hour);
        trigger.set(Calendar.MINUTE, minute);
        trigger.set(Calendar.SECOND, 0);
        trigger.set(Calendar.MILLISECOND, 0);

        if (trigger.getTimeInMillis() <= System.currentTimeMillis()) {
            trigger.add(Calendar.DAY_OF_YEAR, 1);
        }

        if (isAlarmStyle(context)) {
            scheduleAlarmStyle(
                    alarmManager,
                    trigger.getTimeInMillis(),
                    pendingIntent,
                    AlarmManager.INTERVAL_DAY
            );
        } else {
            scheduleInexactRepeating(
                    alarmManager,
                    trigger.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
            );
        }
    }

    public static void scheduleWeeklyShopping(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) {
            return;
        }

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                WEEKLY_SHOPPING_REQUEST_CODE,
                reminderIntent(context, REMINDER_TYPE_WEEKLY_SHOPPING),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
        long triggerAtMillis = nextSundayNoonMillis();
        long weekInterval = AlarmManager.INTERVAL_DAY * 7;

        if (isAlarmStyle(context)) {
            scheduleAlarmStyle(alarmManager, triggerAtMillis, pendingIntent, weekInterval);
        } else {
            scheduleInexactRepeating(alarmManager, triggerAtMillis, weekInterval, pendingIntent);
        }
    }

    private static Intent reminderIntent(Context context, String type) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction("com.xiaofanpu.app." + type);
        intent.putExtra(EXTRA_REMINDER_TYPE, type);
        return intent;
    }

    private static long nextSundayNoonMillis() {
        Calendar trigger = Calendar.getInstance(CHINA_TZ);
        int currentDay = trigger.get(Calendar.DAY_OF_WEEK);
        int daysUntilSunday = (Calendar.SUNDAY - currentDay + 7) % 7;
        trigger.add(Calendar.DAY_OF_YEAR, daysUntilSunday);
        trigger.set(Calendar.HOUR_OF_DAY, 12);
        trigger.set(Calendar.MINUTE, 0);
        trigger.set(Calendar.SECOND, 0);
        trigger.set(Calendar.MILLISECOND, 0);

        if (trigger.getTimeInMillis() <= System.currentTimeMillis()) {
            trigger.add(Calendar.DAY_OF_YEAR, 7);
        }

        return trigger.getTimeInMillis();
    }

    private static void scheduleAlarmStyle(
            AlarmManager alarmManager,
            long triggerAtMillis,
            PendingIntent pendingIntent,
            long fallbackIntervalMillis
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            scheduleInexactRepeating(alarmManager, triggerAtMillis, fallbackIntervalMillis, pendingIntent);
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= 21) {
                alarmManager.setAlarmClock(
                        new AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent),
                        pendingIntent
                );
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        } catch (SecurityException error) {
            scheduleInexactRepeating(alarmManager, triggerAtMillis, fallbackIntervalMillis, pendingIntent);
        }
    }

    private static void scheduleInexactRepeating(
            AlarmManager alarmManager,
            long triggerAtMillis,
            long intervalMillis,
            PendingIntent pendingIntent
    ) {
        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                intervalMillis,
                pendingIntent
        );
    }

    private static String normalizeReminderTime(String time) {
        if (time == null) {
            return null;
        }

        String trimmed = time.trim();

        if (!trimmed.matches("\\d{1,2}:\\d{2}")) {
            return null;
        }

        String[] timeParts = trimmed.split(":");
        int hour;
        int minute;

        try {
            hour = Integer.parseInt(timeParts[0]);
            minute = Integer.parseInt(timeParts[1]);
        } catch (NumberFormatException error) {
            return null;
        }

        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            return null;
        }

        return (hour < 10 ? "0" : "") + hour + ":" + (minute < 10 ? "0" : "") + minute;
    }
}
