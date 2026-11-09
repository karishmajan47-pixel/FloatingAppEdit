package com.helsing.floatingappedit // <-- CHECK THIS LINE!!!

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.Toast

class CalculatorWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        // We are doing NOTHING here except showing a Toast. 
        // No RemoteViews, no buttons, no pending intents.
        Toast.makeText(context, "Widget Loaded Successfully!", Toast.LENGTH_LONG).show()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        Toast.makeText(context, "Widget Clicked!", Toast.LENGTH_SHORT).show()
    }
}
