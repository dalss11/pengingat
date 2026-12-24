package com.ingatkerja.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Cadangan berupa teks JSON, formatnya sama dengan prototipe web. */
public final class Backup {
    private Backup() {}

    public static final class Result {
        public boolean ok;
        public String error;
        public List<Logic.Task> tasks = new ArrayList<>();
        public String morning = "07:00", evening = "20:00";
    }

    public static String export(List<Logic.Task> tasks, String morning, String evening, long now) {
        try {
            JSONObject o = new JSONObject();
            o.put("app", "ingat-kerja");
            o.put("version", 1);
            o.put("exportedAt", now);
            JSONObject s = new JSONObject();
            s.put("morning", morning);
            s.put("evening", evening);
            o.put("settings", s);
            o.put("tasks", Store.toJsonArray(tasks));
            return o.toString(2);
        } catch (JSONException e) {
            return "";
        }
    }

    public static Result parse(String text) {
        Result r = new Result();
        JSONObject o;
        try {
            o = new JSONObject(text == null ? "" : text.trim());
        } catch (JSONException e) {
            r.error = "Teks bukan cadangan yang valid (format JSON rusak).";
            return r;
        }
        if (!"ingat-kerja".equals(o.optString("app"))) { r.error = "Ini bukan cadangan Ingat Kerja."; return r; }
        if (o.optInt("version", -1) != 1) { r.error = "Versi cadangan tidak dikenal."; return r; }
        JSONArray arr = o.optJSONArray("tasks");
        if (arr == null) { r.error = "Cadangan tidak berisi daftar tugas."; return r; }
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < arr.length(); i++) {
            Logic.Task t = Store.taskFromJson(arr.optJSONObject(i));
            if (t == null) { r.error = "Tugas nomor " + (i + 1) + " rusak, pemulihan dibatalkan."; return r; }
            if (!seen.add(t.id)) { r.error = "Ada tugas dengan id ganda, pemulihan dibatalkan."; return r; }
            r.tasks.add(t);
        }
        JSONObject s = o.optJSONObject("settings");
        if (s != null) {
            String m = s.optString("morning", ""), e = s.optString("evening", "");
            if (Logic.validHHMM(m)) r.morning = m;
            if (Logic.validHHMM(e)) r.evening = e;
        }
        r.ok = true;
        return r;
    }
}
