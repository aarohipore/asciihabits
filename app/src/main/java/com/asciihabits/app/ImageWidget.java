package com.asciihabits.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.os.Bundle;

/** Base for the picture widgets (chart, stats, heatmap). Tapping one opens the progress tab. */
public abstract class ImageWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) Widgets.updateOne(context, manager, getClass(), id);
        Widgets.scheduleMidnight(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        // Redraw at the new size after a resize.
        Widgets.updateOne(context, manager, getClass(), id);
    }
}
