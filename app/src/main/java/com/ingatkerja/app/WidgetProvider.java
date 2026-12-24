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
}
