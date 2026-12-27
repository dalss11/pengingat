package com.ingatkerja.app;

import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/** Memilih pose dan kalimat bebek dari keadaan tugas. Tanpa Android, jadi bisa diuji. */
public final class Duck {
    private Duck() {}

    public static final String SANTAI = "santai", SENANG = "senang", CEMAS = "cemas", NGANTUK = "ngantuk",
            KEREN = "keren", PAGI = "pagi", KAGET = "kaget", PAHLAWAN = "pahlawan", DAFTAR = "daftar",
            NGINTIP = "ngintip", PESTA = "pesta", MAKAN = "makan", PULANG = "pulang", LIBUR = "libur",
            JAM = "jam", MIKIR = "mikir", FLAP1 = "flap1", FLAP2 = "flap2";

    public static final class State {
        public final String pose, phrase;
        State(String pose, String phrase) { this.pose = pose; this.phrase = phrase; }
    }

    /** Jumlah tugas yang diselesaikan hari ini (termasuk tugas berulang yang sudah maju). */
    public static int doneToday(List<Logic.Task> tasks, long now) {
        long today = Logic.dayNum(now);
        int n = 0;
        for (Logic.Task t : tasks) {
            if (t.done && t.doneAt > 0 && Logic.dayNum(t.doneAt) == today) n++;
            else if (!t.done && t.lastDoneAt > 0 && Logic.dayNum(t.lastDoneAt) == today) n++;
        }
        return n;
    }

    public static State pick(List<Logic.Task> tasks, long now) {
        ZonedDateTime z = java.time.Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault());
        int minutes = z.getHour() * 60 + z.getMinute();
        DayOfWeek dow = z.getDayOfWeek();
        boolean weekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;

        Logic.Summary s = Logic.summary(tasks, now);
        int doneToday = doneToday(tasks, now);
        int tomorrow = 0;
        long nearest = Long.MAX_VALUE; /* tenggat terdekat yang belum lewat */
        for (Logic.Task t : tasks) {
            String g = Logic.groupOf(t, now);
            if (g == null) continue;
            if ("besok".equals(g)) tomorrow++;
            if (t.due > now && t.due < nearest) nearest = t.due;
        }
        int v = (int) ((now / (20 * Logic.MIN)) % 2); /* ganti kalimat tiap 20 menit */
        boolean night = minutes >= 22 * 60 || minutes < 5 * 60;

        if (nearest != Long.MAX_VALUE && nearest - now <= Logic.HOUR) {
            return new State(KAGET, v == 0 ? "Tenggat " + Logic.clock(nearest) + ", sebentar lagi!" : "Ayo, tinggal sebentar lagi!");
        }
        if (s.overdue > 0) {
            return new State(CEMAS, v == 0 ? "Ada " + s.overdue + " yang terlambat, yuk dicicil." : "Pelan-pelan, satu per satu ya.");
        }
        if (night) {
            return new State(NGANTUK, v == 0 ? "Sudah malam, istirahat ya." : "Zzz... besok dilanjut.");
        }
        if (s.active == 0) {
            if (doneToday >= 3) return new State(PESTA, v == 0 ? "Hebat! Semua beres, kwek!" : "Pesta dulu, kamu sudah kerja keras!");
            if (doneToday >= 1) return new State(SENANG, v == 0 ? "Semua beres, kwek!" : "Aman, tidak ada tugas tertunda.");
            return new State(NGINTIP, v == 0 ? "Belum ada tugas. Ketuk + ya." : "Kwek? Kosong nih.");
        }
        if (nearest != Long.MAX_VALUE && nearest - now <= 4 * Logic.HOUR && Logic.dayNum(nearest) == Logic.dayNum(now)) {
            return new State(JAM, "Tenggat jam " + Logic.clock(nearest) + ", ingat ya.");
        }
        if (doneToday >= 5) {
            return new State(KEREN, "Keren! " + doneToday + " tugas sudah beres.");
        }
        if (s.today >= 5) {
            return new State(PAHLAWAN, "Hari padat, " + s.today + " tugas. Semangat!");
        }
        String left = s.today > 0 ? " " + s.today + " tugas hari ini." : "";
        if (minutes >= 11 * 60 + 30 && minutes < 13 * 60) {
            return new State(MAKAN, "Jangan lupa makan siang ya." + left);
        }
        if (!weekend && minutes >= 17 * 60 && minutes < 19 * 60) {
            return new State(PULANG, s.today > 0 ? "Sudah sore, " + s.today + " belum beres." : "Waktunya pulang, kwek!");
        }
        if (weekend) {
            return new State(LIBUR, "Akhir pekan, santai dulu." + left);
        }
        if (minutes >= 5 * 60 && minutes < 10 * 60) {
            return new State(PAGI, s.today > 0 ? "Pagi! Hari ini " + s.today + " tugas." : "Pagi! Hari ini santai.");
        }
        if (s.today > 0) {
            return new State(DAFTAR, "Hari ini ada " + s.today + " tugas.");
        }
        if (tomorrow > 0) {
            return new State(MIKIR, "Besok ada " + tomorrow + " tugas, siap-siap.");
        }
        return new State(SANTAI, v == 0 ? "Santai dulu, belum ada yang mendesak." : "Tidak ada yang mendesak, kwek.");
    }

    /** Dua gambar yang bergantian sebentar saat tugas dicentang. */
    public static String flapFrame(int i) { return (i % 2 == 0) ? FLAP1 : FLAP2; }
    public static final String FLAP_PHRASE = "Mantap, satu beres!";
}
