package com.ingatkerja.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Penyimpanan lokal: semua data tersimpan di HP saja. */
public final class Store {
    private static final String PREF = "ingatkerja";
    private static final String K_TASKS = "tasks", K_CORRUPT = "tasks_corrupt";
    private static final String K_MORNING = "morning", K_EVENING = "evening", K_LAST = "last_processed";
    private static final String K_DUCK = "duck_on", K_PHRASE = "duck_phrase_on";
    private static final String K_BATT_DISMISSED = "battery_banner_dismissed";

    private Store() {}

    private static SharedPreferences sp(Context c) {
        Context a = c.getApplicationContext();
        return (a != null ? a : c).getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /* ---------- tugas ---------- */
    public static synchronized List<Logic.Task> load(Context c) {
        SharedPreferences p = sp(c);
        String raw = p.getString(K_TASKS, "[]");
        try {
            return fromJsonArray(new JSONArray(raw));
        } catch (JSONException e) {
            p.edit().putString(K_CORRUPT, raw).commit();
            return new ArrayList<>();
        }
    }

    public static synchronized void save(Context c, List<Logic.Task> tasks) {
        sp(c).edit().putString(K_TASKS, toJsonArray(tasks).toString()).commit();
    }

    /* ---------- pengaturan ---------- */
    public static String getMorning(Context c) {
        String v = sp(c).getString(K_MORNING, "07:00");
        return Logic.validHHMM(v) ? v : "07:00";
    }
    public static String getEvening(Context c) {
        String v = sp(c).getString(K_EVENING, "20:00");
        return Logic.validHHMM(v) ? v : "20:00";
    }
    public static void setMorning(Context c, String v) {
        if (Logic.validHHMM(v)) sp(c).edit().putString(K_MORNING, v).commit();
    }
    public static void setEvening(Context c, String v) {
        if (Logic.validHHMM(v)) sp(c).edit().putString(K_EVENING, v).commit();
    }
    public static boolean duckOn(Context c) { return sp(c).getBoolean(K_DUCK, true); }
    public static boolean phraseOn(Context c) { return sp(c).getBoolean(K_PHRASE, true); }
    public static void setDuckOn(Context c, boolean v) { sp(c).edit().putBoolean(K_DUCK, v).commit(); }
    public static void setPhraseOn(Context c, boolean v) { sp(c).edit().putBoolean(K_PHRASE, v).commit(); }
    /* tampilan dan bebek lanjutan */
    private static int intPref(Context c, String k, int def, int max) {
        int v = sp(c).getInt(k, def);
        return (v < 0 || v > max) ? def : v;
    }
    /** 0 bening, 1 sedang, 2 pekat */
    public static int glassLevel(Context c) { return intPref(c, "glass", 1, 2); }
    public static void setGlassLevel(Context c, int v) { sp(c).edit().putInt("glass", v).commit(); }
    /** 0 kecil, 1 normal, 2 besar, 3 sangat besar */
    public static int textLevel(Context c) { return intPref(c, "text_size", 1, 3); }
    public static void setTextLevel(Context c, int v) { sp(c).edit().putInt("text_size", v).commit(); }
    public static float textScale(Context c) { return new float[]{0.9f, 1.0f, 1.15f, 1.3f}[textLevel(c)]; }
    /** 0 ikut sistem, 1 terang, 2 gelap */
    public static int theme(Context c) { return intPref(c, "theme", 0, 2); }
    public static void setTheme(Context c, int v) { sp(c).edit().putInt("theme", v).commit(); }
    public static boolean motionOn(Context c) { return sp(c).getBoolean("duck_motion", true); }
    public static void setMotionOn(Context c, boolean v) { sp(c).edit().putBoolean("duck_motion", v).commit(); }
    public static Duck.Times duckTimes(Context c) { return Duck.Times.parse(sp(c).getString("duck_times", null)); }
    public static void setDuckTimes(Context c, Duck.Times t) { sp(c).edit().putString("duck_times", t.encode()).commit(); }
    public static int tapCount(Context c) { return sp(c).getInt("tap_count", 0); }
    public static long tapLast(Context c) { return sp(c).getLong("tap_last", 0L); }
    public static void setTap(Context c, int n, long at) { sp(c).edit().putInt("tap_count", n).putLong("tap_last", at).commit(); }
    public static long getLast(Context c) { return sp(c).getLong(K_LAST, 0L); }
    public static void setLast(Context c, long v) { sp(c).edit().putLong(K_LAST, v).commit(); }
    public static boolean batteryBannerDismissed(Context c) { return sp(c).getBoolean(K_BATT_DISMISSED, false); }
    public static void dismissBatteryBanner(Context c) { sp(c).edit().putBoolean(K_BATT_DISMISSED, true).commit(); }

    /* ---------- JSON ---------- */
    public static JSONObject taskToJson(Logic.Task t) {
        JSONObject o = new JSONObject();
        try {
            o.put("id", t.id);
            o.put("title", t.title);
            o.put("due", t.due);
            o.put("remind", t.remind);
            o.put("repeat", t.repeat);
            o.put("notes", t.notes == null ? "" : t.notes);
            o.put("done", t.done);
            if (t.doneAt > 0) o.put("doneAt", t.doneAt);
            if (t.lastDoneAt > 0) o.put("lastDoneAt", t.lastDoneAt);
        } catch (JSONException ignored) {
            /* kunci tidak pernah kosong, jadi tidak mungkin terjadi */
        }
        return o;
    }

    /** Mengembalikan null bila data tugas tidak valid. */
    public static Logic.Task taskFromJson(JSONObject o) {
        if (o == null || !o.has("due")) return null;
        Logic.Task t = new Logic.Task();
        t.id = o.optString("id", "");
        t.title = o.optString("title", "").trim();
        t.due = o.optLong("due", 0L);
        t.remind = o.optString("remind", Logic.REMIND_NORMAL);
        t.repeat = o.optString("repeat", Logic.REPEAT_NONE);
        t.notes = o.optString("notes", "");
        t.done = o.optBoolean("done", false);
        t.doneAt = o.optLong("doneAt", 0L);
        t.lastDoneAt = o.optLong("lastDoneAt", 0L);
        if (t.due <= 0) return null;
        return Logic.validate(t) == null ? t : null;
    }

    public static JSONArray toJsonArray(List<Logic.Task> tasks) {
        JSONArray a = new JSONArray();
        for (Logic.Task t : tasks) a.put(taskToJson(t));
        return a;
    }

    public static List<Logic.Task> fromJsonArray(JSONArray a) {
        List<Logic.Task> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            Logic.Task t = taskFromJson(a.optJSONObject(i));
            if (t != null) out.add(t);
        }
        return out;
    }
}
