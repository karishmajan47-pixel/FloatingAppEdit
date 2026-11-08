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
            updateWidget(context, appWidgetManager, appWidgetId, "0", "")
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == "WIDGET_BUTTON_CLICK") {
            Toast.makeText(context, "Widget Button Clicked!", Toast.LENGTH_SHORT).show()
            val buttonText = intent.getStringExtra("BUTTON_TEXT") ?: return
            var currentEquation = intent.getStringExtra("CURRENT_EQUATION") ?: ""

            // Handle button logic
            when (buttonText) {
                "C" -> currentEquation = ""
                "⌫" -> if (currentEquation.isNotEmpty()) currentEquation = currentEquation.dropLast(1)
                "=" -> {
                    // TODO: Put your real math logic here!
                    // For testing, let's just show a "Done" message
                    currentEquation = "MathDone" 
                }
                else -> currentEquation += buttonText
            }

            // Update the widget
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                updateWidget(context, appWidgetManager, appWidgetId, currentEquation, currentEquation)
            }
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, displayText: String, equation: String) {
        val views = RemoteViews(context.packageName, R.layout.widget_calculator)
        
        views.setTextViewText(R.id.widget_display, if (displayText.isEmpty()) "0" else displayText)

        val buttons = mapOf(
            R.id.btn_0 to "0", R.id.btn_1 to "1", R.id.btn_2 to "2", R.id.btn_3 to "3",
            R.id.btn_4 to "4", R.id.btn_5 to "5", R.id.btn_6 to "6", R.id.btn_7 to "7",
            R.id.btn_8 to "8", R.id.btn_9 to "9", R.id.btn_add to "+", R.id.btn_sub to "-",
            R.id.btn_mul to "*", R.id.btn_div to "/", R.id.btn_pct to "%", R.id.btn_dot to ".",
            R.id.btn_eq to "=", R.id.btn_c to "C", R.id.btn_del to "⌫"
        )

        for ((id, text) in buttons) {
            // This explicitly targets CalculatorWidget, NOT MainActivity
            val intent = Intent(context, CalculatorWidget::class.java).apply {
                action = "WIDGET_BUTTON_CLICK"
                putExtra("BUTTON_TEXT", text)
                putExtra("CURRENT_EQUATION", equation)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            
            // getBroadcast keeps you on the home screen.
            val pendingIntent = PendingIntent.getBroadcast(
                context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(id, pendingIntent)
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
