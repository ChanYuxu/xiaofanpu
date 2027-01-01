package com.xiaofanpu.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.provider.Settings;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String NORMAL_CHANNEL_ID = "daily_recipe";
    private static final String ALARM_CHANNEL_ID = "daily_recipe_alarm";

    @Override
    @SuppressWarnings("deprecation")
    public void onReceive(Context context, Intent intent) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(MenuState.PREFS, Context.MODE_PRIVATE);
        boolean alarmStyle = ReminderScheduler.isAlarmStyle(context);
        boolean shoppingReminder = intent != null
                && ReminderScheduler.REMINDER_TYPE_WEEKLY_SHOPPING.equals(
                intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TYPE)
        );
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (manager == null) {
            return;
        }

        ensureChannel(manager, alarmStyle);

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.putExtra("openShopping", shoppingReminder);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                shoppingReminder ? 1 : 0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        android.app.Notification.Builder builder = new android.app.Notification.Builder(
                context,
                alarmStyle ? ALARM_CHANNEL_ID : NORMAL_CHANNEL_ID
        );

        android.app.Notification notification = builder
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(shoppingReminder ? "下周采购提醒" : "今日菜单")
                .setContentText(shoppingReminder
                        ? "对照冰箱余量，看看下周还要买什么。"
                        : MenuState.notification(MenuState.read(prefs.getString(MenuState.TODAY, "{}")),
                                MenuState.read(prefs.getString(MenuState.WEEK, "{}")),
                                java.time.LocalDate.now(java.time.ZoneId.of("Asia/Shanghai")).toString()))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(alarmStyle ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER)
                .setPriority(alarmStyle ? Notification.PRIORITY_HIGH : Notification.PRIORITY_DEFAULT)
                .setDefaults(alarmStyle
                        ? Notification.DEFAULT_SOUND | Notification.DEFAULT_VIBRATE
                        : Notification.DEFAULT_LIGHTS)
                .build();

        manager.notify(shoppingReminder ? 1002 : 1001, notification);

        if (shoppingReminder) {
            ReminderScheduler.scheduleWeeklyShopping(context);
        } else {
            ReminderScheduler.scheduleDaily(context);
        }
    }

    private void ensureChannel(NotificationManager manager, boolean alarmStyle) {
        String channelId = alarmStyle ? ALARM_CHANNEL_ID : NORMAL_CHANNEL_ID;
        NotificationChannel channel = new NotificationChannel(
                channelId,
                alarmStyle ? "小饭谱闹铃" : "小饭谱提醒",
                alarmStyle ? NotificationManager.IMPORTANCE_HIGH : NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.enableVibration(alarmStyle);

        if (alarmStyle) {
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(Settings.System.DEFAULT_ALARM_ALERT_URI, attributes);
        }

        manager.createNotificationChannel(channel);
    }
}
