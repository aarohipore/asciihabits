package com.asciihabits.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** Habits live here as one JSON string, shared by the app screen and the widget. */
final class HabitStore {
    private static final String PREFS = "habits";
    private static final String KEY = "state";

    private HabitStore() {}

    static synchronized String load(Context c) {
        return prefs(c).getString(KEY, "");
    }

    static synchronized void save(Context c, String json) {
        prefs(c).edit().putString(KEY, json).apply();
    }

    static synchronized JSONArray habits(Context c) {
        try {
            String raw = load(c);
            if (raw.isEmpty()) return new JSONArray();
            JSONArray a = new JSONObject(raw).optJSONArray("habits");
            return a != null ? a : new JSONArray();
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /** Checks or unchecks today for one habit. Returns true if it is now done. */
    static synchronized boolean toggleToday(Context c, String id) {
        try {
            String raw = load(c);
            JSONObject root = raw.isEmpty() ? new JSONObject() : new JSONObject(raw);
            JSONArray list = root.optJSONArray("habits");
            if (list == null || id == null) return false;
            String today = dayKey(0);
            for (int i = 0; i < list.length(); i++) {
                JSONObject h = list.getJSONObject(i);
                if (!id.equals(h.optString("id"))) continue;
                JSONObject done = h.optJSONObject("done");
                if (done == null) { done = new JSONObject(); h.put("done", done); }
                boolean now;
                if (done.has(today)) { done.remove(today); now = false; }
                else { done.put(today, 1); now = true; }
                save(c, root.toString());
                return now;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /** "yyyy-MM-dd" for today minus daysBack, in local time (same format as the page). */
    static String dayKey(int daysBack) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -daysBack);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
    }

    static boolean doneOn(JSONObject habit, String key) {
        JSONObject done = habit.optJSONObject("done");
        return done != null && done.has(key);
    }

    /** Days in a row, counting today if done, otherwise ending yesterday. */
    static int streak(JSONObject habit) {
        int i = doneOn(habit, dayKey(0)) ? 0 : 1;
        int n = 0;
        while (n < 3660 && doneOn(habit, dayKey(i))) { n++; i++; }
        return n;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
