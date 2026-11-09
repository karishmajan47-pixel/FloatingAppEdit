package com.helsing.floatingappedit // MUST MATCH YOUR APP

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast

class CalculatorWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_calculator)

            val intent = Intent(context, CalculatorWidget::class.java).apply {
                action = "com.helsing.floatingappedit.WIDGET_CLICK"
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            
            // requestCode is 1. It must be a small number, not R.id.
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            // Attach only to the '1' button
            views.setOnClickPendingIntent(R.id.btn_1, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == "com.helsing.floatingappedit.WIDGET_CLICK") {
            Toast.makeText(context, "SUCCESS! Widget Clicked!", Toast.LENGTH_LONG).show()
        }
    }
}
