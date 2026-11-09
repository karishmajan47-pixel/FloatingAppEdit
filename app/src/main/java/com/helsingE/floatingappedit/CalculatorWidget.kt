package com.helsingE.floatingappedit // <-- Notice the Capital E!

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.Toast

class CalculatorWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Toast.makeText(context, "Widget Loaded Successfully!", Toast.LENGTH_LONG).show()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        Toast.makeText(context, "Widget Clicked!", Toast.LENGTH_SHORT).show()
    }
}
