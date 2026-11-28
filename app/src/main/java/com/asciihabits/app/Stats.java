package com.asciihabits.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/** The same numbers the app's progress tab shows, worked out in Java for the widgets. */
final class Stats {
    private Stats() {}

    static final class Day {
        final int done, total;
        final double f;
        Day(int done, int total) { this.done = done; this.total = total; this.f = total == 0 ? 0 : done / (double) total; }
    }

    static final class Summary {
        double rate;
        int full, best;
        boolean tracked;
    }

    static String key(Calendar c) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    /** A habit counts from the day it was made, or its earliest checked day if earlier. */
    static String startOf(JSONObject h) {
        String s = h.optString("created", "");
        if (s.isEmpty()) {
            String id = h.optString("id", "");
            try {
                long t = Long.parseLong(id.substring(0, id.length() - 4), 36);
                if (t > 1_000_000_000_000L && t < 4_000_000_000_000L) {
                    s = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(t));
                }
            } catch (Exception ignored) {
            }
            if (s.isEmpty()) s = "0000-00-00";
        }
        JSONObject done = h.optJSONObject("done");
        if (done != null) {
            Iterator<String> it = done.keys();
            while (it.hasNext()) {
                String k = it.next();
                if (k.compareTo(s) < 0) s = k;
            }
        }
        return s;
    }

    /** Stats for each day in order; null for days in the future or before any habit existed. */
    static List<Day> days(JSONArray habits, List<Calendar> cals) {
        int n = habits.length();
        JSONObject[] hs = new JSONObject[n];
        String[] starts = new String[n];
        for (int i = 0; i < n; i++) {
            hs[i] = habits.optJSONObject(i);
            starts[i] = hs[i] == null ? "9999" : startOf(hs[i]);
        }
        String today = HabitStore.dayKey(0);
        List<Day> out = new ArrayList<>();
        for (Calendar c : cals) {
            String k = key(c);
            if (k.compareTo(today) > 0) { out.add(null); continue; }
            int total = 0, done = 0;
            for (int i = 0; i < n; i++) {
                if (hs[i] == null || starts[i].compareTo(k) > 0) continue;
                total++;
                if (HabitStore.doneOn(hs[i], k)) done++;
            }
            out.add(total == 0 ? null : new Day(done, total));
        }
        return out;
    }

    static Summary summarize(List<Day> days) {
        Summary s = new Summary();
        int done = 0, total = 0, run = 0;
        for (Day d : days) {
            if (d == null) { run = 0; continue; }
            done += d.done;
            total += d.total;
            if (d.done == d.total) { s.full++; run++; s.best = Math.max(s.best, run); } else run = 0;
        }
        s.rate = total == 0 ? 0 : done / (double) total;
        s.tracked = total > 0;
        return s;
    }

    static List<Calendar> monthDays(int year, int month) {
        List<Calendar> out = new ArrayList<>();
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(year, month, 1, 12, 0, 0);
        int n = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int d = 1; d <= n; d++) {
            Calendar x = (Calendar) c.clone();
            x.set(Calendar.DAY_OF_MONTH, d);
            out.add(x);
        }
        return out;
    }

    static List<Calendar> yearDays(int year) {
        List<Calendar> out = new ArrayList<>();
        for (int m = 0; m < 12; m++) out.addAll(monthDays(year, m));
        return out;
    }

    /** 0 = nothing, 4 = everything, matching the app's · : + # @ scale. */
    static int level(Day d) {
        if (d == null || d.f == 0) return 0;
        if (d.f < 0.34) return 1;
        if (d.f < 0.67) return 2;
        if (d.f < 1) return 3;
        return 4;
    }
}
