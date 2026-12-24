package com.ingatkerja.app;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Logika inti Ingat Kerja, tanpa ketergantungan Android.
 * Port dari logic.js pada prototipe web; kasus ujinya sama.
 */
public final class Logic {
    private Logic() {}

    public static final long MIN = 60000L, HOUR = 3600000L, DAY = 86400000L;
    public static final String REMIND_NORMAL = "normal", REMIND_LOUD = "loud";
    public static final String REPEAT_NONE = "none", REPEAT_DAILY = "daily", REPEAT_WEEKLY = "weekly";
    public static final String[] GROUP_KEYS = {"terlambat", "hari_ini", "besok", "minggu_ini", "nanti"};
    public static final String[] GROUP_LABELS = {"Terlambat", "Hari ini", "Besok", "Minggu ini", "Nanti"};
    private static final String[] DAYS_SHORT = {"Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};
    private static final String[] DAYS_LONG = {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    /* ---------- model ---------- */
    public static final class Task {
        public String id;
        public String title = "";
        public long due;
        public String remind = REMIND_NORMAL;
        public String repeat = REPEAT_NONE;
        public String notes = "";
        public boolean done;
        public long doneAt;      /* 0 = belum */
        public long lastDoneAt;  /* 0 = belum */

        public Task copy() {
            Task t = new Task();
            t.id = id; t.title = title; t.due = due; t.remind = remind; t.repeat = repeat;
            t.notes = notes; t.done = done; t.doneAt = doneAt; t.lastDoneAt = lastDoneAt;
            return t;
        }
    }

    public static final class Group {
        public final String key, label;
        public final List<Task> items;
        Group(String key, String label, List<Task> items) { this.key = key; this.label = label; this.items = items; }
    }

    public static final class Summary {
        public int active, overdue, today;
    }

    public static final class Event {
        public long at;
        public String type;   /* "reminder" atau "summary" */
        public String kind;   /* sebelum, tepat, pagi, malam */
        public boolean loud;
        public String taskId; /* null untuk ringkasan */
        public String title, body;
    }

    /* ---------- waktu ---------- */
    private static ZoneId zone() { return ZoneId.systemDefault(); }
    private static ZonedDateTime zdt(long ms) { return java.time.Instant.ofEpochMilli(ms).atZone(zone()); }
    private static String pad(int n) { return (n < 10 ? "0" : "") + n; }

    public static String clock(long ms) {
        ZonedDateTime d = zdt(ms);
        return pad(d.getHour()) + ":" + pad(d.getMinute());
    }
    public static long dayNum(long ms) { return zdt(ms).toLocalDate().toEpochDay(); }
    public static long addDays(long ms, int n) { return zdt(ms).plusDays(n).toInstant().toEpochMilli(); }
    public static boolean validHHMM(String s) { return s != null && s.matches("^([01]\\d|2[0-3]):[0-5]\\d$"); }
    public static long setClock(long ms, String hhmm) {
        int h = Integer.parseInt(hhmm.substring(0, 2)), m = Integer.parseInt(hhmm.substring(3, 5));
        return zdt(ms).withHour(h).withMinute(m).withSecond(0).withNano(0).toInstant().toEpochMilli();
    }
    private static int dowMonday0(long ms) { return zdt(ms).getDayOfWeek().getValue() - 1; }
    private static int dowSunday0(long ms) { return zdt(ms).getDayOfWeek().getValue() % 7; }
    public static long nextClock(long now, String hhmm) {
        long t = setClock(now, hhmm);
        return t <= now ? setClock(addDays(now, 1), hhmm) : t;
    }
    public static String dateLabel(long ms, long now) {
        ZonedDateTime d = zdt(ms);
        String y = d.getYear() != zdt(now).getYear() ? " " + d.getYear() : "";
        return DAYS_SHORT[dowSunday0(ms)] + ", " + d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + y;
    }
    public static String longLabel(long ms) {
        ZonedDateTime d = zdt(ms);
        return DAYS_LONG[dowSunday0(ms)] + ", " + d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + " " + d.getYear() + " " + clock(ms);
    }
    /** Tanggal dan jam dari pilihan pengguna; null bila tidak valid. Bulan 1..12. */
    public static Long fromParts(int year, int month, int day, int hour, int minute) {
        try {
            return LocalDateTime.of(year, month, day, hour, minute).atZone(zone()).toInstant().toEpochMilli();
        } catch (DateTimeException e) {
            return null;
        }
    }
    public static long quickDue(String kind, long now, String hhmm) {
        int add = "tomorrow".equals(kind) ? 1 : "week".equals(kind) ? 7 : 0;
        return setClock(addDays(now, add), hhmm == null ? "09:00" : hhmm);
    }
    public static long defaultFormDue(long now) {
        return zdt(now).withMinute(0).withSecond(0).withNano(0).plusHours(1).toInstant().toEpochMilli();
    }

    /* ---------- pengelompokan ---------- */
    public static String groupOf(Task t, long now) {
        if (t.done) return null;
        if (t.due < now) return "terlambat";
        long diff = dayNum(t.due) - dayNum(now);
        if (diff <= 0) return "hari_ini";
        if (diff == 1) return "besok";
        long monday = dayNum(now) - dowMonday0(now);
        long dn = dayNum(t.due);
        if (dn >= monday && dn <= monday + 6) return "minggu_ini";
        return "nanti";
    }
    public static List<Task> sortTasks(List<Task> list) {
        List<Task> out = new ArrayList<>(list);
        Collections.sort(out, new Comparator<Task>() {
            @Override public int compare(Task a, Task b) {
                int c = Long.compare(a.due, b.due);
                return c != 0 ? c : a.title.compareTo(b.title);
            }
        });
        return out;
    }
    public static List<Group> groupTasks(List<Task> tasks, long now) {
        List<List<Task>> buckets = new ArrayList<>();
        for (int i = 0; i < GROUP_KEYS.length; i++) buckets.add(new ArrayList<Task>());
        for (Task t : tasks) {
            String k = groupOf(t, now);
            if (k == null) continue;
            for (int i = 0; i < GROUP_KEYS.length; i++) if (GROUP_KEYS[i].equals(k)) buckets.get(i).add(t);
        }
        List<Group> out = new ArrayList<>();
        for (int i = 0; i < GROUP_KEYS.length; i++) {
            if (!buckets.get(i).isEmpty()) out.add(new Group(GROUP_KEYS[i], GROUP_LABELS[i], sortTasks(buckets.get(i))));
        }
        return out;
    }

    /* ---------- teks tenggat ---------- */
    public static String relativeTime(long due, long now) {
        long diff = due - now;
        if (diff < 0) {
            long a = -diff;
            if (a < MIN) return "baru saja lewat";
            if (a < HOUR) return "terlambat " + (a / MIN) + " menit";
            if (a < DAY) return "terlambat " + (a / HOUR) + " jam";
            return "terlambat " + (a / DAY) + " hari";
        }
        long dd = dayNum(due) - dayNum(now);
        if (dd == 0) {
            if (diff < MIN) return "sekarang";
            if (diff < HOUR) return (diff / MIN) + " menit lagi";
            if (diff < 3 * HOUR) return (diff / HOUR) + " jam lagi";
            return "hari ini " + clock(due);
        }
        if (dd == 1) return "besok " + clock(due);
        if (dd <= 6) return DAYS_SHORT[dowSunday0(due)] + " " + clock(due);
        ZonedDateTime d = zdt(due);
        String y = d.getYear() != zdt(now).getYear() ? " " + d.getYear() : "";
        return d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + y + " " + clock(due);
    }

    /* ---------- selesai dan pengulangan ---------- */
    public static long nextDue(Task t, long now) {
        int step = REPEAT_WEEKLY.equals(t.repeat) ? 7 : 1;
        long base = Math.max(now, t.due);
        long d = t.due;
        int guard = 0;
        do { d = addDays(d, step); guard++; } while (d <= base && guard < 5000);
        return d;
    }
    public static Task complete(Task task, long now) {
        Task t = task.copy();
        if (REPEAT_DAILY.equals(task.repeat) || REPEAT_WEEKLY.equals(task.repeat)) {
            t.due = nextDue(task, now);
            t.lastDoneAt = now;
            t.done = false;
        } else {
            t.done = true;
            t.doneAt = now;
        }
        return t;
    }
    public static List<Task> purgeDone(List<Task> tasks, long now, int days) {
        long limit = now - days * DAY;
        List<Task> out = new ArrayList<>();
        for (Task t : tasks) if (!(t.done && t.doneAt > 0 && t.doneAt < limit)) out.add(t);
        return out;
    }

    /* ---------- ringkasan dan pengingat ---------- */
    public static Summary summary(List<Task> tasks, long now) {
        Summary s = new Summary();
        for (Task t : tasks) {
            String g = groupOf(t, now);
            if (g == null) continue;
            s.active++;
            if ("terlambat".equals(g)) s.overdue++;
            else if ("hari_ini".equals(g)) s.today++;
        }
        return s;
    }
    public static String morningText(Summary s) {
        if (s.today == 0 && s.overdue == 0) return "Tidak ada tugas untuk hari ini.";
        String head = s.today > 0 ? "Hari ini ada " + s.today + " tugas" : "Hari ini tidak ada tugas baru";
        return head + (s.overdue > 0 ? ", " + s.overdue + " terlambat" : "") + ".";
    }
    public static String eveningText(Summary s) {
        int pending = s.today + s.overdue;
        if (pending == 0) return "Semua tugas hari ini sudah selesai.";
        return "Ada " + pending + " belum selesai" + (s.overdue > 0 ? ", " + s.overdue + " terlambat" : "") + ".";
    }
    public static List<Event> reminders(Task t) {
        List<Event> out = new ArrayList<>();
        if (t.done) return out;
        Event a = new Event();
        a.at = t.due - HOUR; a.type = "reminder"; a.kind = "sebelum"; a.loud = false; a.taskId = t.id;
        a.title = t.title; a.body = "Tenggat 1 jam lagi (" + clock(t.due) + ").";
        Event b = new Event();
        b.at = t.due; b.type = "reminder"; b.kind = "tepat"; b.loud = REMIND_LOUD.equals(t.remind); b.taskId = t.id;
        b.title = t.title; b.body = "Tenggat sekarang.";
        out.add(a); out.add(b);
        return out;
    }
    /** Kejadian pada rentang (t0, t1]. */
    public static List<Event> eventsBetween(List<Task> tasks, String morning, String evening, long t0, long t1) {
        List<Event> ev = new ArrayList<>();
        if (!(t1 > t0)) return ev;
        for (Task t : tasks) {
            for (Event r : reminders(t)) if (r.at > t0 && r.at <= t1) ev.add(r);
        }
        long span = Math.min(dayNum(t1) - dayNum(t0) + 1, 60);
        for (int k = -1; k <= span; k++) {
            long day = addDays(t0, k);
            long am = setClock(day, morning), pm = setClock(day, evening);
            if (am > t0 && am <= t1) {
                Event e = new Event();
                e.at = am; e.type = "summary"; e.kind = "pagi"; e.title = "Ringkasan pagi"; e.body = morningText(summary(tasks, am));
                ev.add(e);
            }
            if (pm > t0 && pm <= t1) {
                Event e = new Event();
                e.at = pm; e.type = "summary"; e.kind = "malam"; e.title = "Cek malam"; e.body = eveningText(summary(tasks, pm));
                ev.add(e);
            }
        }
        Collections.sort(ev, new Comparator<Event>() {
            @Override public int compare(Event a, Event b) { return Long.compare(a.at, b.at); }
        });
        return ev;
    }

    /* ---------- validasi ---------- */
    public static String validate(Task t) {
        if (t == null) return "Data tugas rusak.";
        if (t.id == null || t.id.isEmpty()) return "Tugas tanpa id.";
        if (t.title == null || t.title.trim().isEmpty()) return "Tulis judul tugas.";
        if (t.title.length() > 200) return "Judul terlalu panjang (maksimal 200 huruf).";
        if (!REMIND_NORMAL.equals(t.remind) && !REMIND_LOUD.equals(t.remind)) return "Jenis pengingat tidak dikenal.";
        if (!REPEAT_NONE.equals(t.repeat) && !REPEAT_DAILY.equals(t.repeat) && !REPEAT_WEEKLY.equals(t.repeat)) return "Jenis pengulangan tidak dikenal.";
        if (t.notes != null && t.notes.length() > 1000) return "Catatan terlalu panjang (maksimal 1000 huruf).";
        return null;
    }
}
