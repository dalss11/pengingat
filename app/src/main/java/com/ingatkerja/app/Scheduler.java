package com.ingatkerja.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

/**
 * Menjadwalkan satu alarm berikutnya: kejadian terdekat (pengingat atau
 * ringkasan), atau paling lama 30 menit lagi supaya widget tetap segar.
 */
public final class Scheduler {
    private static final int REQ = 4201;
    private static final long MAX_GAP_MS = 3 * Logic.HOUR;
    private static final long REFRESH_MS = 30 * Logic.MIN;

    private Scheduler() {}

    /** Kirim notifikasi untuk kejadian sejak pemrosesan terakhir. */
    public static void process(Context c, boolean reschedule) {
        Context app = c.getApplicationContext();
        long now = System.currentTimeMillis();
        long last = Store.getLast(app);
        if (last <= 0 || last > now) {
            Store.setLast(app, now);
        } else {
            long from = (now - last > MAX_GAP_MS) ? now - MAX_GAP_MS : last;
            List<Logic.Task> tasks = Store.load(app);
            List<Logic.Event> events = Logic.eventsBetween(tasks, Store.getMorning(app), Store.getEvening(app), from, now);
            for (Logic.Event e : events) Notifier.post(app, e);
            Store.setLast(app, now);
        }
        WidgetProvider.refreshAll(app);
        if (reschedule) schedule(app);
    }

    public static void schedule(Context c) {
        Context app = c.getApplicationContext();
        long now = System.currentTimeMillis();
        List<Logic.Task> tasks = Store.load(app);
        List<Logic.Event> events = Logic.eventsBetween(tasks, Store.getMorning(app), Store.getEvening(app), now, now + 3 * Logic.DAY);
        long next = now + REFRESH_MS;
        if (!events.isEmpty() && events.get(0).at < next) next = events.get(0).at;

        AlarmManager am = app.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(app, REQ, new Intent(app, Receivers.AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (canExact(app)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        } catch (SecurityException ex) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        }
    }

    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }
}
