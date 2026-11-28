package com.asciihabits.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Checklist widget: today's habits over the ASCII field. Tap a row to check it off. */
public class HabitWidget extends AppWidgetProvider {
    static final String ACTION_TOGGLE = "com.asciihabits.app.TOGGLE";
    static final String EXTRA_ID = "id";

    private static final int INK = 0xFFEBE8DF;
    private static final int FAINT = 0x55EBE8DF;
    private static final int ACC = 0xFFFF6A3D;

    private static final int[] ROWS = {R.id.row0, R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5, R.id.row6, R.id.row7};
    private static final int[] BOXES = {R.id.box0, R.id.box1, R.id.box2, R.id.box3, R.id.box4, R.id.box5, R.id.box6, R.id.box7};
    private static final int[] NAMES = {R.id.name0, R.id.name1, R.id.name2, R.id.name3, R.id.name4, R.id.name5, R.id.name6, R.id.name7};
    private static final int[] WEEKS = {R.id.week0, R.id.week1, R.id.week2, R.id.week3, R.id.week4, R.id.week5, R.id.week6, R.id.week7};

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) Widgets.updateOne(context, manager, HabitWidget.class, id);
        Widgets.scheduleMidnight(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        Widgets.updateOne(context, manager, HabitWidget.class, id);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            boolean done = HabitStore.toggleToday(context, intent.getStringExtra(EXTRA_ID));
            Widgets.buzz(context, done ? 14 : 6);
            Widgets.refreshAll(context); // the chart, stats and heatmap change too
        } else if (Widgets.ACTION_TICK.equals(action)) {
            Widgets.refreshAll(context);
        }
    }

    static RemoteViews build(Context c, AppWidgetManager m, int widgetId) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_habits);
        JSONArray list = HabitStore.habits(c);
        String today = HabitStore.dayKey(0);
        int total = list.length();
        int done = 0;
        for (int i = 0; i < total; i++) {
            JSONObject h = list.optJSONObject(i);
            if (h != null && HabitStore.doneOn(h, today)) done++;
        }

        // The ASCII field behind the rows, filled up to today's progress.
        float[] size = Widgets.sizePx(c, m, widgetId, 250, 180);
        v.setImageViewBitmap(R.id.bg, WidgetArt.list((int) size[0], (int) size[1], size[2], total == 0 ? 0 : done / (double) total));

        v.setTextViewText(R.id.score, done + "/" + total);
        v.setTextColor(R.id.score, total > 0 && done == total ? ACC : INK);
        String date = new SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(new Date()).toLowerCase(Locale.getDefault());
        v.setTextViewText(R.id.date, total > 0 && done == total ? date + " · all done" : date);
        v.setTextViewText(R.id.bar, bar(done, total));

        PendingIntent openPi = Widgets.openApp(c, "today", "", 0);
        v.setOnClickPendingIntent(R.id.header, openPi);
        v.setOnClickPendingIntent(R.id.bar, openPi);
        v.setOnClickPendingIntent(R.id.empty, openPi);
        v.setOnClickPendingIntent(R.id.more, openPi);
        v.setViewVisibility(R.id.empty, total == 0 ? View.VISIBLE : View.GONE);

        for (int i = 0; i < ROWS.length; i++) {
            JSONObject h = i < total ? list.optJSONObject(i) : null;
            if (h == null) { v.setViewVisibility(ROWS[i], View.GONE); continue; }
            boolean on = HabitStore.doneOn(h, today);
            v.setViewVisibility(ROWS[i], View.VISIBLE);
            v.setTextViewText(BOXES[i], on ? "[x]" : "[ ]");
            v.setTextColor(BOXES[i], on ? ACC : INK);
            int streak = HabitStore.streak(h);
            String name = h.optString("name", "habit");
            v.setTextViewText(NAMES[i], streak > 1 ? name + "  " + streak + "d" : name);
            v.setTextColor(NAMES[i], on ? ACC : INK);
            v.setTextViewText(WEEKS[i], week(h));

            String id = h.optString("id");
            Intent t = new Intent(c, HabitWidget.class)
                    .setAction(ACTION_TOGGLE)
                    .setData(Uri.parse("asciihabits://toggle/" + Uri.encode(id)))
                    .putExtra(EXTRA_ID, id);
            PendingIntent pi = PendingIntent.getBroadcast(c, 100 + i, t, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            v.setOnClickPendingIntent(ROWS[i], pi);
        }

        int extra = total - ROWS.length;
        v.setViewVisibility(R.id.more, extra > 0 ? View.VISIBLE : View.GONE);
        if (extra > 0) v.setTextViewText(R.id.more, "+" + extra + " more · open the app");
        return v;
    }

    /** [########........] 50% with the filled part in the accent colour. */
    private static CharSequence bar(int done, int total) {
        int width = 18;
        int fill = total == 0 ? 0 : Math.round(width * done / (float) total);
        int pct = total == 0 ? 0 : Math.round(100f * done / total);
        SpannableStringBuilder b = new SpannableStringBuilder("[");
        int start = b.length();
        for (int i = 0; i < fill; i++) b.append('#');
        b.setSpan(new ForegroundColorSpan(ACC), start, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int dots = b.length();
        for (int i = fill; i < width; i++) b.append('.');
        b.setSpan(new ForegroundColorSpan(FAINT), dots, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.append("] ").append(String.valueOf(pct)).append('%');
        return b;
    }

    /** The last 7 days, oldest first: # done, · missed. */
    private static CharSequence week(JSONObject h) {
        SpannableStringBuilder b = new SpannableStringBuilder();
        for (int d = 6; d >= 0; d--) {
            boolean on = HabitStore.doneOn(h, HabitStore.dayKey(d));
            int s = b.length();
            b.append(on ? '#' : '·');
            b.setSpan(new ForegroundColorSpan(on ? ACC : FAINT), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return b;
    }
}
