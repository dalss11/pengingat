package com.ingatkerja.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import android.os.Handler;
import android.os.Looper;

import java.util.List;

/** Widget layar utama: daftar semua tugas, bisa diubah ukurannya. */
public class WidgetProvider extends AppWidgetProvider {
    public static final String EXTRA_ID = "task_id";
    public static final String EXTRA_KIND = "kind";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, build(context, id));
        manager.notifyAppWidgetViewDataChanged(ids, R.id.list);
    }

    @Override
    public void onEnabled(Context context) {
        Notifier.ensureChannels(context);
        Scheduler.schedule(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle newOptions) {
        manager.updateAppWidget(id, build(context, id));
        manager.notifyAppWidgetViewDataChanged(id, R.id.list);
    }

    /** Perbarui semua widget yang terpasang. */
    public static void refreshAll(Context context) {
        Context app = context.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(app);
        int[] ids = manager.getAppWidgetIds(new ComponentName(app, WidgetProvider.class));
        if (ids == null || ids.length == 0) return;
        for (int id : ids) manager.updateAppWidget(id, build(app, id));
        manager.notifyAppWidgetViewDataChanged(ids, R.id.list);
    }

    static RemoteViews build(Context c, int widgetId) {
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_main);

        List<Logic.Task> tasks = Store.load(c);
        Logic.Summary s = Logic.summary(tasks, System.currentTimeMillis());
        rv.setTextViewText(R.id.chip_count, s.active + " tugas");
        if (s.overdue > 0) {
            rv.setTextViewText(R.id.chip_late, s.overdue + " terlambat");
            rv.setViewVisibility(R.id.chip_late, View.VISIBLE);
        } else {
            rv.setViewVisibility(R.id.chip_late, View.GONE);
        }

        Duck.State duck = Duck.pick(tasks, System.currentTimeMillis());
        applyDuck(c, widgetId, rv, duck.pose, duck.phrase);

        Intent svc = new Intent(c, WidgetService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        rv.setRemoteAdapter(R.id.list, svc);
        rv.setEmptyView(R.id.list, R.id.empty);

        Intent action = new Intent(c, ActionActivity.class);
        action.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent template = PendingIntent.getActivity(c, 100, action,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        rv.setPendingIntentTemplate(R.id.list, template);

        Intent add = new Intent(c, EditActivity.class);
        add.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(R.id.add, PendingIntent.getActivity(c, 101, add,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        Intent open = new Intent(c, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        rv.setOnClickPendingIntent(R.id.title_w, PendingIntent.getActivity(c, 102, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return rv;
    }

    /* ---------- bebek ---------- */
    static int duckRes(String pose) {
        switch (pose) {
            case Duck.SENANG: return R.drawable.duck_senang;
            case Duck.CEMAS: return R.drawable.duck_cemas;
            case Duck.NGANTUK: return R.drawable.duck_ngantuk;
            case Duck.KEREN: return R.drawable.duck_keren;
            case Duck.PAGI: return R.drawable.duck_pagi;
            case Duck.KAGET: return R.drawable.duck_kaget;
            case Duck.PAHLAWAN: return R.drawable.duck_pahlawan;
            case Duck.DAFTAR: return R.drawable.duck_daftar;
            case Duck.NGINTIP: return R.drawable.duck_ngintip;
            case Duck.PESTA: return R.drawable.duck_pesta;
            case Duck.MAKAN: return R.drawable.duck_makan;
            case Duck.PULANG: return R.drawable.duck_pulang;
            case Duck.LIBUR: return R.drawable.duck_libur;
            case Duck.JAM: return R.drawable.duck_jam;
            case Duck.MIKIR: return R.drawable.duck_mikir;
            case Duck.FLAP1: return R.drawable.duck_flap1;
            case Duck.FLAP2: return R.drawable.duck_flap2;
            default: return R.drawable.duck_santai;
        }
    }

    /** Lebar widget dalam dp (ukuran saat ini, dari peluncur layar). */
    private static int widthDp(Context c, int widgetId) {
        Bundle o = AppWidgetManager.getInstance(c).getAppWidgetOptions(widgetId);
        int w = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        return w <= 0 ? 250 : w;
    }

    /** Mengatur bebek sesuai lebar widget: besar + kalimat, besar saja, atau kecil di header. */
    static void applyDuck(Context c, int widgetId, RemoteViews rv, String pose, String phrase) {
        boolean duckOn = Store.duckOn(c), phraseOn = Store.phraseOn(c);
        int w = widthDp(c, widgetId);
        boolean wide = w >= 160;
        boolean roomy = w >= 200;
        boolean col = wide && (duckOn || phraseOn);
        rv.setViewVisibility(R.id.duck_col, col ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.duck, (col && duckOn) ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.duck_phrase, (col && phraseOn && roomy) ? View.VISIBLE : View.GONE);
        rv.setViewVisibility(R.id.duck_small, (!wide && duckOn) ? View.VISIBLE : View.GONE);
        rv.setImageViewResource(R.id.duck, duckRes(pose));
        rv.setImageViewResource(R.id.duck_small, duckRes(pose));
        rv.setTextViewText(R.id.duck_phrase, phrase);
    }

    /** Ganti hanya gambar dan kalimat bebek (ringan, daftar tidak ikut digambar ulang). */
    static void setDuckFrame(Context c, String pose, String phrase) {
        Context app = c.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(app);
        int[] ids = manager.getAppWidgetIds(new ComponentName(app, WidgetProvider.class));
        if (ids == null) return;
        for (int id : ids) {
            RemoteViews rv = new RemoteViews(app.getPackageName(), R.layout.widget_main);
            applyDuck(app, id, rv, pose, phrase);
            manager.partiallyUpdateAppWidget(id, rv);
        }
    }

    /**
     * Tepuk sayap sebentar (sekitar 2 detik) setelah tugas dicentang, lalu kembali ke
     * pose sesuai keadaan. Hanya beberapa kali ganti gambar, jadi hemat baterai.
     */
    public static void flap(final Context c) {
        final Context app = c.getApplicationContext();
        if (!Store.duckOn(app)) return;
        final Handler h = new Handler(Looper.getMainLooper());
        final int frames = 6;
        for (int i = 0; i < frames; i++) {
            final int n = i;
            h.postDelayed(new Runnable() {
                @Override public void run() {
                    try { setDuckFrame(app, Duck.flapFrame(n), Duck.FLAP_PHRASE); } catch (RuntimeException ignored) { }
                }
            }, 150L + n * 350L);
        }
        h.postDelayed(new Runnable() {
            @Override public void run() {
                try { refreshAll(app); } catch (RuntimeException ignored) { }
            }
        }, 150L + frames * 350L + 200L);
    }
}
