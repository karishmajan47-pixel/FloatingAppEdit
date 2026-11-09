package com.helsing.floatingappedit
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast

class CalculatorWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == "WIDGET_BUTTON_CLICK") {
            val buttonText = intent.getStringExtra("BUTTON_TEXT") ?: return
            Toast.makeText(context, "You clicked: $buttonText", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        try {
            val views = RemoteViews(context.packageName, R.layout.widget_calculator)

            val buttons = mapOf(
                R.id.btn_1 to "1", R.id.btn_2 to "2", R.id.btn_3 to "3",
                R.id.btn_4 to "4", R.id.btn_5 to "5", R.id.btn_6 to "6",
                R.id.btn_7 to "7", R.id.btn_8 to "8", R.id.btn_9 to "9"
            )

            var requestCode = 0 // Use a simple counter to avoid Infinix crashes

            for ((id, text) in buttons) {
                val intent = Intent(context, CalculatorWidget::class.java).apply {
                    action = "WIDGET_BUTTON_CLICK"
                    putExtra("BUTTON_TEXT", text)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                
                // Use the counter for the request code, not the R.id
                val pendingIntent = PendingIntent.getBroadcast(
                    context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(id, pendingIntent)
                requestCode++
            }
            
            appWidgetManager.updateAppWidget(appWidgetId, views)
            
        } catch (e: Exception) {
            // If it crashes again, this will show us the exact error!
            Toast.makeText(context, "Widget Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
