package com.ingatkerja.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.RingtoneManager;

public final class Notifier {
    public static final String EXTRA_NOTIF_ID = "notif_id";
    private static final String CH_NORMAL = "ik_normal_v1", CH_LOUD = "ik_loud_v1", CH_SUMMARY = "ik_summary_v1";

    private Notifier() {}

    public static void ensureChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel normal = new NotificationChannel(CH_NORMAL, "Pengingat tugas", NotificationManager.IMPORTANCE_HIGH);
        normal.setDescription("Pengingat 1 jam sebelum dan saat tenggat.");
        nm.createNotificationChannel(normal);

        NotificationChannel loud = new NotificationChannel(CH_LOUD, "Pengingat keras", NotificationManager.IMPORTANCE_HIGH);
        loud.setDescription("Berbunyi nyaring saat tenggat untuk tugas penting.");
        AudioAttributes alarm = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        loud.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarm);
        loud.enableVibration(true);
        loud.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 600});
        nm.createNotificationChannel(loud);

        NotificationChannel summary = new NotificationChannel(CH_SUMMARY, "Ringkasan harian", NotificationManager.IMPORTANCE_DEFAULT);
        summary.setDescription("Ringkasan pagi dan cek malam.");
        nm.createNotificationChannel(summary);
    }

    public static void post(Context c, Logic.Event e) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null || !nm.areNotificationsEnabled()) return;
        ensureChannels(c);

        boolean isSummary = "summary".equals(e.type);
        String channel = isSummary ? CH_SUMMARY : (e.loud ? CH_LOUD : CH_NORMAL);
        int id;
        if (isSummary) id = "pagi".equals(e.kind) ? 9001 : 9002;
        else id = ((e.taskId == null ? 0 : e.taskId.hashCode()) & 0x3fffffff) * 2 + ("tepat".equals(e.kind) ? 1 : 0);

        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(e.title)
                .setContentText(e.body)
                .setStyle(new Notification.BigTextStyle().bigText(e.body))
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .setShowWhen(true)
                .setWhen(e.at)
                .setCategory(isSummary ? Notification.CATEGORY_STATUS : Notification.CATEGORY_REMINDER);

        if (!isSummary && e.taskId != null) {
            Intent done = new Intent(c, Receivers.NotifActionReceiver.class);
            done.putExtra(WidgetProvider.EXTRA_ID, e.taskId);
            done.putExtra(EXTRA_NOTIF_ID, id);
            PendingIntent donePi = PendingIntent.getBroadcast(c, id, done, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_stat), "Selesai", donePi).build());
        }
        nm.notify(id, b.build());
    }

    /** Untuk tombol uji di Pengaturan. */
    public static void postTest(Context c, boolean loud) {
        Logic.Event e = new Logic.Event();
        e.at = System.currentTimeMillis();
        e.type = "reminder";
        e.kind = "tepat";
        e.loud = loud;
        e.taskId = null;
        e.title = loud ? "Tes pengingat keras" : "Tes pengingat biasa";
        e.body = loud ? "Kalau kamu mendengar nada ini, pengingat keras berfungsi." : "Kalau notifikasi ini muncul, pengingat berfungsi.";
        post(c, e);
    }
}
