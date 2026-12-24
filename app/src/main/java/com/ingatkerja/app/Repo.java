package com.ingatkerja.app;

import android.content.Context;

import java.util.Iterator;
import java.util.List;

/**
 * Semua perubahan data lewat sini, supaya pengingat dan widget
 * selalu ikut diperbarui.
 */
public final class Repo {
    private Repo() {}

    private interface Edit { void apply(List<Logic.Task> tasks); }

    private static synchronized void mutate(Context c, Edit e) {
        Context app = c.getApplicationContext();
        /* kirim dulu pengingat yang sudah jatuh tempo dengan data lama */
        Scheduler.process(app, false);
        List<Logic.Task> list = Store.load(app);
        e.apply(list);
        long now = System.currentTimeMillis();
        list = Logic.purgeDone(list, now, 30);
        Store.save(app, list);
        Store.setLast(app, now);
        Scheduler.schedule(app);
        WidgetProvider.refreshAll(app);
    }

    public static void upsert(Context c, final Logic.Task task) {
        mutate(c, new Edit() {
            @Override public void apply(List<Logic.Task> tasks) {
                for (int i = 0; i < tasks.size(); i++) {
                    if (tasks.get(i).id.equals(task.id)) { tasks.set(i, task); return; }
                }
                tasks.add(task);
            }
        });
    }

    public static void delete(Context c, final String id) {
        mutate(c, new Edit() {
            @Override public void apply(List<Logic.Task> tasks) {
                Iterator<Logic.Task> it = tasks.iterator();
                while (it.hasNext()) if (it.next().id.equals(id)) it.remove();
            }
        });
    }

    /** Menandai selesai; tugas berulang otomatis maju ke jadwal berikutnya. */
    public static void complete(Context c, final String id) {
        mutate(c, new Edit() {
            @Override public void apply(List<Logic.Task> tasks) {
                long now = System.currentTimeMillis();
                for (int i = 0; i < tasks.size(); i++) {
                    if (tasks.get(i).id.equals(id)) { tasks.set(i, Logic.complete(tasks.get(i), now)); return; }
                }
            }
        });
    }

    public static void replaceAll(Context c, final List<Logic.Task> newTasks, final String morning, final String evening) {
        final Context app = c.getApplicationContext();
        mutate(app, new Edit() {
            @Override public void apply(List<Logic.Task> tasks) {
                tasks.clear();
                tasks.addAll(newTasks);
                Store.setMorning(app, morning);
                Store.setEvening(app, evening);
            }
        });
    }
}
