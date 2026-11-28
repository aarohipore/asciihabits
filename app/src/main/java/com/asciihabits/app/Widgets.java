package com.asciihabits.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.RemoteViews;

import org.json.JSONArray;

import java.util.Calendar;

/** Shared plumbing for all four widgets. */
final class Widgets {
    static final String ACTION_TICK = "com.asciihabits.app.TICK";

    private Widgets() {}

    /** Redraw every widget the user has placed, of every kind. */
    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Class<?>[] kinds = {HabitWidget.class, ChartWidget.class, StatsWidget.class, HeatmapWidget.class};
        for (Class<?> k : kinds) {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, k));
            if (ids == null) continue;
            for (int id : ids) updateOne(c, m, k, id);
        }
        scheduleMidnight(c);
    }

    static void updateOne(Context c, AppWidgetManager m, Class<?> kind, int id) {
        try {
            RemoteViews v = kind == HabitWidget.class ? HabitWidget.build(c, m, id) : buildImage(c, m, kind, id);
            m.updateAppWidget(id, v);
        } catch (Throwable ignored) {
            // Keep showing the last good picture rather than crashing the launcher.
        }
    }

    private static RemoteViews buildImage(Context c, AppWidgetManager m, Class<?> kind, int id) {
        JSONArray habits = HabitStore.habits(c);
        float[] size = sizePx(c, m, id, 250, kind == StatsWidget.class ? 70 : 120);
        int w = (int) size[0], h = (int) size[1];
        float dp = size[2];
        Bitmap bmp;
        PendingIntent open;
        if (kind == ChartWidget.class) {
            bmp = WidgetArt.chart(habits, w, h, dp);
            open = openApp(c, "prog", "month", 10);
        } else if (kind == StatsWidget.class) {
            bmp = WidgetArt.stats(habits, w, h, dp);
            open = openApp(c, "prog", "month", 11);
        } else {
            bmp = WidgetArt.heatmap(habits, w, h, dp);
            open = openApp(c, "prog", "year", 12);
        }
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_image);
        v.setImageViewBitmap(R.id.img, bmp);
        v.setOnClickPendingIntent(R.id.img, open);
        return v;
    }

    /**
     * The widget's size in pixels, plus the scale to draw with (pixels per dp).
     * Pictures are capped in size so they stay under Android's widget memory limit.
     */
    static float[] sizePx(Context c, AppWidgetManager m, int id, int defWdp, int defHdp) {
        Bundle o = m.getAppWidgetOptions(id);
        int wdp = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
        int hdp = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
        if (wdp <= 0) wdp = defWdp;
        if (hdp <= 0) hdp = defHdp;
        float s = c.getResources().getDisplayMetrics().density;
        double area = (double) wdp * hdp * s * s;
        if (area > 700_000) s = (float) Math.sqrt(700_000.0 / ((double) wdp * hdp));
        return new float[]{Math.max(1, Math.round(wdp * s)), Math.max(1, Math.round(hdp * s)), s};
    }

    /** Opens the app on a tab ("today" or "prog") and, for progress, a range ("month" or "year"). */
    static PendingIntent openApp(Context c, String tab, String range, int code) {
        Intent i = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .setData(Uri.parse("asciihabits://open/" + tab + "/" + range))
                .putExtra(MainActivity.EXTRA_TAB, tab)
                .putExtra(MainActivity.EXTRA_RANGE, range);
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Redraw just after midnight so every widget rolls over to the new day. */
    static void scheduleMidnight(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar next = Calendar.getInstance();
        next.add(Calendar.DAY_OF_YEAR, 1);
        next.set(Calendar.HOUR_OF_DAY, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 30);
        next.set(Calendar.MILLISECOND, 0);
        Intent tick = new Intent(c, HabitWidget.class).setAction(ACTION_TICK);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, tick, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        am.set(AlarmManager.RTC, next.getTimeInMillis(), pi);
    }

    static void buzz(Context c, int ms) {
        try {
            Vibrator vib = c.getSystemService(Vibrator.class);
            if (vib != null && vib.hasVibrator() && ms > 0) {
                vib.vibrate(VibrationEffect.createOneShot(Math.min(ms, 200), VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (Exception ignored) {
        }
    }
}
