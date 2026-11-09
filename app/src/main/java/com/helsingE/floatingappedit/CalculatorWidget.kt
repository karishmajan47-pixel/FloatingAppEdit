package com.helsingE.floatingappedit // <-- MAKE SURE THIS MATCHES MAINACTIVITY

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.Toast

class CalculatorWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Toast.makeText(context, "Widget Loaded Successfully!", Toast.LENGTH_LONG).show()
    }
}
