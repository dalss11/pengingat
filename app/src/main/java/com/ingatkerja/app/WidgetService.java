package com.ingatkerja.app;

import android.content.Context;
import android.content.Intent;
import android.util.TypedValue;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/** Menyediakan baris-baris daftar tugas untuk widget. */
public class WidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    private static final class Row {
        final boolean header;
        final String key, label;
        final int count;
        final Logic.Task task;
        final String when;
        final boolean overdue;

        Row(String key, String label, int count) {
            header = true; this.key = key; this.label = label; this.count = count;
            task = null; when = ""; overdue = false;
        }
        Row(Logic.Task t, String when, boolean overdue) {
            header = false; key = ""; label = ""; count = 0;
            task = t; this.when = when; this.overdue = overdue;
        }
    }

    private static final class Factory implements RemoteViewsFactory {
        private final Context ctx;
        private final List<Row> rows = new ArrayList<>();

        Factory(Context ctx) { this.ctx = ctx; }

        @Override public void onCreate() {}

        @Override public void onDataSetChanged() {
            long now = System.currentTimeMillis();
            List<Row> fresh = new ArrayList<>();
            for (Logic.Group g : Logic.groupTasks(Store.load(ctx), now)) {
                fresh.add(new Row(g.key, g.label, g.items.size()));
                for (Logic.Task t : g.items) {
                    fresh.add(new Row(t, Logic.relativeTime(t.due, now), t.due < now));
                }
            }
            synchronized (rows) {
                rows.clear();
                rows.addAll(fresh);
            }
        }

        @Override public void onDestroy() { synchronized (rows) { rows.clear(); } }

        @Override public int getCount() { synchronized (rows) { return rows.size(); } }

        @Override public RemoteViews getViewAt(int position) {
            Row r;
            synchronized (rows) {
                if (position < 0 || position >= rows.size()) return new RemoteViews(ctx.getPackageName(), R.layout.widget_header);
                r = rows.get(position);
            }
            if (r.header) {
                RemoteViews h = new RemoteViews(ctx.getPackageName(), R.layout.widget_header);
                h.setTextViewText(R.id.h_label, r.label.toUpperCase() + "  " + r.count);
                WidgetStyle hs = WidgetStyle.of(ctx);
                h.setTextColor(R.id.h_label, "terlambat".equals(r.key) ? hs.danger : hs.muted);
                h.setTextViewTextSize(R.id.h_label, TypedValue.COMPLEX_UNIT_SP, 11f * hs.scale);
                return h;
            }
            RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_item);
            String title = r.task.title;
            if (!Logic.REPEAT_NONE.equals(r.task.repeat)) title = title + "  \u21BB";
            if (Logic.REMIND_LOUD.equals(r.task.remind)) title = title + "  \uD83D\uDD14";
            v.setTextViewText(R.id.item_title, title);
            v.setTextViewText(R.id.item_when, r.when);
            WidgetStyle ws = WidgetStyle.of(ctx);
            v.setTextColor(R.id.item_title, ws.fg);
            v.setTextViewTextSize(R.id.item_title, TypedValue.COMPLEX_UNIT_SP, 14f * ws.scale);
            v.setTextColor(R.id.item_when, r.overdue ? ws.danger : ws.muted);
            v.setTextViewTextSize(R.id.item_when, TypedValue.COMPLEX_UNIT_SP, 12f * ws.scale);
            v.setImageViewResource(R.id.check, r.overdue ? R.drawable.box_overdue : R.drawable.box_empty);

            Intent checkFill = new Intent();
            checkFill.putExtra(WidgetProvider.EXTRA_ID, r.task.id);
            checkFill.putExtra(WidgetProvider.EXTRA_KIND, "check");
            v.setOnClickFillInIntent(R.id.check, checkFill);

            Intent editFill = new Intent();
            editFill.putExtra(WidgetProvider.EXTRA_ID, r.task.id);
            editFill.putExtra(WidgetProvider.EXTRA_KIND, "edit");
            v.setOnClickFillInIntent(R.id.row_main, editFill);
            return v;
        }

        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public long getItemId(int position) {
            synchronized (rows) {
                if (position < 0 || position >= rows.size()) return position;
                Row r = rows.get(position);
                return r.header ? ("h" + r.key).hashCode() : r.task.id.hashCode();
            }
        }
        @Override public boolean hasStableIds() { return true; }
    }
}
