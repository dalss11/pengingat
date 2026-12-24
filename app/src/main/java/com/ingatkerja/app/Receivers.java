package com.ingatkerja.app;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Penerima siaran: alarm, boot, dan tombol Selesai di notifikasi. */
public final class Receivers {
    private Receivers() {}

    /** Dipanggil saat alarm berbunyi. */
    public static final class AlarmReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            Scheduler.process(context, true);
        }
    }

    /** Dipanggil setelah HP menyala, aplikasi diperbarui, atau jam/zona waktu berubah. */
    public static final class BootReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            Notifier.ensureChannels(context);
            Scheduler.process(context, true);
        }
    }

    /** Tombol "Selesai" pada notifikasi. */
    public static final class NotifActionReceiver extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            String id = intent.getStringExtra(WidgetProvider.EXTRA_ID);
            int nid = intent.getIntExtra(Notifier.EXTRA_NOTIF_ID, -1);
            if (id != null) Repo.complete(context, id);
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null && nid != -1) nm.cancel(nid);
        }
    }
}
