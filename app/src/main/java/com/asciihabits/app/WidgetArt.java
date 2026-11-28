package com.asciihabits.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;

import org.json.JSONArray;

import java.util.Calendar;
import java.util.List;

/**
 * Draws the widgets as pictures, in the app's style: the ASCII field with the
 * orange "liquid" rising to show progress, glass panels, monospace type.
 * Widgets can't animate, so each redraw is one frame of the app's animation
 * (the pattern shifts every time the widget updates).
 */
final class WidgetArt {
    private WidgetArt() {}

    static final int BG = 0xFF0D0E0C, INK = 0xFFEBE8DF, DIM = 0xFF8A877E, ACC = 0xFFFF6A3D;
    private static final String[] MONTHS = {"jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"};

    private static Paint mono(float size, boolean bold, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL));
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    private static int alpha(int color, double a) {
        int al = (int) Math.round(Math.max(0, Math.min(1, a)) * 255);
        return Color.argb(al, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** A fresh picture with rounded corners and the ASCII field at the given fill level (0..1). */
    static Canvas start(Bitmap bmp, float dp, double level) {
        Canvas cv = new Canvas(bmp);
        int w = bmp.getWidth(), h = bmp.getHeight();
        Path clip = new Path();
        clip.addRoundRect(new RectF(0, 0, w, h), 22 * dp, 22 * dp, Path.Direction.CW);
        cv.clipPath(clip);
        cv.drawColor(BG);
        // Draw the ASCII on its own layer, then shrink and stretch it back for a soft blur.
        Bitmap layer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        ascii(new Canvas(layer), w, h, dp, level);
        Bitmap small = Bitmap.createScaledBitmap(layer, Math.max(1, Math.round(w * 0.45f)), Math.max(1, Math.round(h * 0.45f)), true);
        layer.recycle();
        Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        cv.drawBitmap(small, (Rect) null, new RectF(0, 0, w, h), soft);
        small.recycle();
        return cv;
    }

    private static void ascii(Canvas cv, int w, int h, float dp, double level) {
        Paint p = mono(10 * dp, false, INK);
        float cw = p.measureText("M"), ch = 13 * dp;
        float ascent = -p.getFontMetrics().ascent;
        int cols = (int) Math.ceil(w / cw) + 1, rows = (int) Math.ceil(h / ch) + 1;
        // A different moment of the animation on every redraw.
        double t = (System.currentTimeMillis() / 1000L) % 100000 * 0.37;
        double base = h * (1 - level * 0.86) + (level > 0 ? 0 : 40 * dp);
        double[] surf = new double[cols];
        for (int c = 0; c < cols; c++) {
            surf[c] = base + (Math.sin(c * 0.32 + t * 1.7) * 3 + Math.sin(c * 0.11 - t * 0.9) * 5) * dp;
        }
        for (int r = 0; r < rows; r++) {
            float y = r * ch;
            for (int c = 0; c < cols; c++) {
                float x = c * cw;
                double s = surf[c];
                double v = (Math.sin(c * 0.19 + t * 0.35) * Math.cos(r * 0.15 - t * 0.27) + Math.sin((c + r) * 0.07 + t * 0.22) + 2) * 0.1;
                boolean inside = y > s;
                if (inside) v += 0.32 + Math.min((y - s) / (400 * dp), 0.18);
                // Dots only: brightness (not the character) shows the pattern and the level.
                if (v < 0.08) continue;
                p.setColor(alpha(INK, Math.min(0.55, 0.08 + v * 0.5) * 0.5)); // dots at half strength
                cv.drawText("·", x, y + ascent, p);
            }
        }
    }

    private static void panel(Canvas cv, RectF r, float dp) {
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(0xF2121310); // nearly solid, so the ASCII disappears underneath
        cv.drawRoundRect(r, 16 * dp, 16 * dp, fill);
        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp);
        line.setColor(0x1FEBE8DF);
        cv.drawRoundRect(r, 16 * dp, 16 * dp, line);
    }

    private static void empty(Canvas cv, int w, int h, float dp) {
        Paint p = mono(12 * dp, false, DIM);
        String s = "add habits in the app";
        cv.drawText(s, (w - p.measureText(s)) / 2, h / 2f, p);
    }

    private static String pct(Stats.Summary s) {
        return s.tracked ? Math.round(s.rate * 100) + "%" : "–";
    }

    /** Background only, for the checklist widget (its rows are real, tappable views on top). */
    static Bitmap list(int w, int h, float dp, double level) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        start(bmp, dp, level);
        return bmp;
    }

    /** "Share of habits done each day": one column of # per day of this month. */
    static Bitmap chart(JSONArray habits, int w, int h, float dp) {
        Calendar now = Calendar.getInstance();
        List<Calendar> cals = Stats.monthDays(now.get(Calendar.YEAR), now.get(Calendar.MONTH));
        List<Stats.Day> days = Stats.days(habits, cals);
        Stats.Summary sum = Stats.summarize(days);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = start(bmp, dp, sum.rate);
        float pad = 12 * dp;
        RectF box = new RectF(pad * 0.6f, pad * 0.6f, w - pad * 0.6f, h - pad * 0.6f);
        panel(cv, box, dp);
        if (habits.length() == 0) { empty(cv, w, h, dp); return bmp; }

        Paint title = mono(11 * dp, false, DIM);
        Paint head = mono(13 * dp, true, INK);
        float top = box.top + pad + 11 * dp;
        String right = MONTHS[now.get(Calendar.MONTH)] + " · " + pct(sum);
        cv.drawText(right, box.right - pad - head.measureText(right), top, head);
        String label = box.width() > 300 * dp ? "share of habits done each day" : "habits done each day";
        cv.drawText(label, box.left + pad, top, title);

        Paint axis = mono(10 * dp, false, DIM);
        float chartTop = top + 10 * dp, chartBottom = box.bottom - pad - 14 * dp;
        float left = box.left + pad, right2 = box.right - pad;
        int n = days.size();
        float colW = (right2 - left) / n;
        int rows = Math.max(3, Math.min(12, (int) ((chartBottom - chartTop) / (8 * dp))));
        float cellH = (chartBottom - chartTop) / rows;
        Paint bar = mono(Math.min(cellH * 1.15f, colW * 1.5f), false, ACC);
        Paint faint = mono(bar.getTextSize(), false, alpha(INK, 0.2));
        float charW = bar.measureText("#");
        String todayKey = HabitStore.dayKey(0);
        Paint hl = new Paint(Paint.ANTI_ALIAS_FLAG);
        hl.setColor(alpha(INK, 0.08));
        for (int i = 0; i < n; i++) {
            float cx = left + colW * i + colW / 2;
            if (Stats.key(cals.get(i)).equals(todayKey)) {
                cv.drawRoundRect(new RectF(cx - colW / 2 + 0.5f, chartTop - 2 * dp, cx + colW / 2 - 0.5f, chartBottom + 2 * dp), 3 * dp, 3 * dp, hl);
            }
            Stats.Day d = days.get(i);
            if (d == null) continue;
            int filled = (int) Math.round(d.f * rows);
            if (filled == 0) { cv.drawText(".", cx - charW / 2, chartBottom, faint); continue; }
            for (int j = 0; j < filled; j++) cv.drawText("#", cx - charW / 2, chartBottom - j * cellH, bar);
        }
        float ay = box.bottom - pad;
        cv.drawText("1", left, ay, axis);
        String mid = String.valueOf((n + 1) / 2);
        cv.drawText(mid, left + (right2 - left) / 2 - axis.measureText(mid) / 2, ay, axis);
        String last = String.valueOf(n);
        cv.drawText(last, right2 - axis.measureText(last), ay, axis);
        return bmp;
    }

    /** Completion, perfect days and best run for this month, as three cards. */
    static Bitmap stats(JSONArray habits, int w, int h, float dp) {
        Calendar now = Calendar.getInstance();
        Stats.Summary sum = Stats.summarize(Stats.days(habits, Stats.monthDays(now.get(Calendar.YEAR), now.get(Calendar.MONTH))));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = start(bmp, dp, sum.rate);
        float pad = 8 * dp, gap = 6 * dp;
        boolean single = habits.length() == 1;
        String[] vals = {pct(sum), String.valueOf(sum.full), sum.best + "d"};
        String[] labels = {"completion", single ? "days done" : "perfect days", "best run"};
        float cardW = (w - 2 * pad - 2 * gap) / 3f;
        float cardH = h - 2 * pad;
        float big = Math.min(Math.min(26 * dp, cardW * 0.26f), cardH * 0.42f);
        float small = Math.min(10.5f * dp, cardW * 0.11f);
        Paint num = mono(big, true, INK);
        Paint lab = mono(small, false, DIM);
        for (int i = 0; i < 3; i++) {
            RectF r = new RectF(pad + i * (cardW + gap), pad, pad + i * (cardW + gap) + cardW, pad + cardH);
            panel(cv, r, dp);
            float inner = Math.min(12 * dp, cardW * 0.1f);
            float block = big + small * 1.5f;
            float y0 = r.centerY() - block / 2 + big * 0.85f;
            cv.drawText(vals[i], r.left + inner, y0, num);
            cv.drawText(labels[i], r.left + inner, y0 + small * 1.6f, lab);
        }
        return bmp;
    }

    /** Every day of this year as a small square, brighter = more done. */
    static Bitmap heatmap(JSONArray habits, int w, int h, float dp) {
        int year = Calendar.getInstance().get(Calendar.YEAR);
        List<Calendar> cals = Stats.yearDays(year);
        List<Stats.Day> days = Stats.days(habits, cals);
        Stats.Summary sum = Stats.summarize(days);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = start(bmp, dp, sum.rate);
        float pad = 12 * dp;
        RectF box = new RectF(pad * 0.6f, pad * 0.6f, w - pad * 0.6f, h - pad * 0.6f);
        panel(cv, box, dp);
        if (habits.length() == 0) { empty(cv, w, h, dp); return bmp; }

        Paint head = mono(13 * dp, true, INK);
        Paint title = mono(11 * dp, false, DIM);
        float top = box.top + pad + 11 * dp;
        String y = String.valueOf(year);
        cv.drawText(y, box.left + pad, top, head);
        String info = " · " + pct(sum) + " · " + sum.full + (habits.length() == 1 ? " days done" : " perfect days");
        cv.drawText(info, box.left + pad + head.measureText(y), top, title);

        Paint axis = mono(10 * dp, false, DIM);
        float gridTop = top + 9 * dp, gridBottom = box.bottom - pad - 14 * dp;
        float left = box.left + pad, right = box.right - pad;
        int pad0 = (cals.get(0).get(Calendar.DAY_OF_WEEK) + 5) % 7; // monday first
        int weeks = (pad0 + cals.size() + 6) / 7;
        float cell = Math.min((right - left) / weeks, (gridBottom - gridTop) / 7f);
        float gapPx = Math.max(1, cell * 0.18f);
        float gx = left + ((right - left) - cell * weeks) / 2, gy = gridTop + ((gridBottom - gridTop) - cell * 7) / 2;
        String todayKey = HabitStore.dayKey(0);
        Paint sq = new Paint(Paint.ANTI_ALIAS_FLAG);
        double[] lv = {0, 0.3, 0.5, 0.75, 1};
        for (int i = 0; i < cals.size(); i++) {
            int idx = pad0 + i, col = idx / 7, row = idx % 7;
            Stats.Day d = days.get(i);
            int l = Stats.level(d);
            boolean future = Stats.key(cals.get(i)).compareTo(todayKey) > 0;
            int color = l == 0 ? alpha(INK, 0.07) : alpha(ACC, lv[l]);
            if (future) color = alpha(INK, 0.03);
            sq.setColor(color);
            float x = gx + col * cell, yy = gy + row * cell;
            cv.drawRoundRect(new RectF(x, yy, x + cell - gapPx, yy + cell - gapPx), cell * 0.2f, cell * 0.2f, sq);
        }
        float ay = box.bottom - pad;
        int[] marks = {0, 3, 6, 9, 11};
        for (int m : marks) {
            int dayIndex = 0;
            for (int k = 0; k < m; k++) dayIndex += Stats.monthDays(year, k).size();
            float x = gx + ((pad0 + dayIndex) / 7) * cell;
            String s = MONTHS[m];
            x = Math.min(x, right - axis.measureText(s));
            cv.drawText(s, x, ay, axis);
        }
        return bmp;
    }

}
