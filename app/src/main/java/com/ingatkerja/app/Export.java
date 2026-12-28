package com.ingatkerja.app;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/** Mengubah tugas menjadi teks biasa agar mudah disalin dan ditempel. */
public final class Export {
    private Export() {}

    private static final String[] HARI = {"Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"};
    private static final String[] BULAN = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    /** Contoh: "Rab, 30 Des 2026 14:00" */
    public static String when(long ms) {
        ZonedDateTime d = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault());
        return HARI[d.getDayOfWeek().getValue() - 1] + ", " + d.getDayOfMonth() + " " + BULAN[d.getMonthValue() - 1]
                + " " + d.getYear() + " " + Logic.clock(ms);
    }

    public static String titleOnly(Logic.Task t) { return t.title; }

    public static String full(Logic.Task t, long now) {
        StringBuilder b = new StringBuilder();
        b.append(t.title).append('\n');
        b.append("Tenggat: ").append(when(t.due)).append(" (").append(Logic.relativeTime(t.due, now)).append(")\n");
        if (Logic.REPEAT_DAILY.equals(t.repeat)) b.append("Ulangi: Setiap hari\n");
        else if (Logic.REPEAT_WEEKLY.equals(t.repeat)) b.append("Ulangi: Setiap minggu\n");
        b.append("Pengingat: ").append(Logic.REMIND_LOUD.equals(t.remind) ? "Keras" : "Biasa");
        if (t.notes != null && !t.notes.trim().isEmpty()) b.append("\nCatatan: ").append(t.notes.trim());
        return b.toString();
    }

    /** Seluruh tugas yang belum selesai, per kelompok. */
    public static String list(List<Logic.Task> tasks, long now) {
        List<Logic.Group> groups = Logic.groupTasks(tasks, now);
        if (groups.isEmpty()) return "Tidak ada tugas.";
        StringBuilder b = new StringBuilder();
        for (Logic.Group g : groups) {
            if (b.length() > 0) b.append('\n');
            b.append(g.label.toUpperCase()).append(" (").append(g.items.size()).append(")\n");
            for (Logic.Task t : g.items) {
                b.append("- ").append(t.title).append(" | ").append(when(t.due));
                if (t.notes != null && !t.notes.trim().isEmpty()) b.append(" | ").append(t.notes.trim().replace('\n', ' '));
                b.append('\n');
            }
        }
        return b.toString().trim();
    }
}
