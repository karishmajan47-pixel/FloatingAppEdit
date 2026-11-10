package com.helsingE.floatingappedit // MUST MATCH YOUR MAINACTIVITY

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
        
        // Check for our unique action
        if (intent.action == "com.helsingE.floatingappedit.WIDGET_CLICK") {
            val buttonText = intent.getStringExtra("BUTTON_TEXT") ?: return
            var currentEquation = intent.getStringExtra("CURRENT_EQUATION") ?: ""

            // Handle the button press
            when (buttonText) {
                "C" -> currentEquation = ""
                "⌫" -> if (currentEquation.isNotEmpty()) currentEquation = currentEquation.dropLast(1)
                                "=" -> {
                    if (currentEquation.isNotEmpty()) {
                        try {
                            // 1. Replace % with /100 (e.g., "555*2%" becomes "555*2/100")
                            val sanitizedEquation = currentEquation.replace("%", "/100")

                            // 2. Do the math
                            val result = net.objecthunter.exp4j.ExpressionBuilder(sanitizedEquation).build().evaluate()
                            
                            // 3. Remove the .0 if it's a whole number
                            currentEquation = if (result % 1.0 == 0.0) {
                                result.toInt().toString()
                            } else {
                                result.toString()
                            }
                        } catch (e: Exception) {
                            currentEquation = "Error"
                        }
                    }
                }
                else -> currentEquation += buttonText
            }

            // Update the widget screen
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                updateWidget(context, appWidgetManager, appWidgetId, currentEquation, currentEquation)
            }
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, displayText: String, equation: String) {
        val views = RemoteViews(context.packageName, R.layout.widget_calculator)
        
        // Update the display
        views.setTextViewText(R.id.widget_display, if (displayText.isEmpty()) "0" else displayText)

        // Map all button IDs to their text values
        val buttons = mapOf(
            R.id.btn_0 to "0", R.id.btn_1 to "1", R.id.btn_2 to "2", R.id.btn_3 to "3",
            R.id.btn_4 to "4", R.id.btn_5 to "5", R.id.btn_6 to "6", R.id.btn_7 to "7",
            R.id.btn_8 to "8", R.id.btn_9 to "9", R.id.btn_add to "+", R.id.btn_sub to "-",
            R.id.btn_mul to "*", R.id.btn_div to "/", R.id.btn_pct to "%", R.id.btn_dot to ".",
            R.id.btn_eq to "=", R.id.btn_c to "C", R.id.btn_del to "⌫"
        )

        var requestCode = 100 // Start with a random number to avoid conflicts

        for ((id, text) in buttons) {
            // 1. Create an intent targeting THIS widget class (NOT MainActivity)
            val intent = Intent(context, CalculatorWidget::class.java).apply {
                action = "com.helsingE.floatingappedit.WIDGET_CLICK"
                putExtra("BUTTON_TEXT", text)
                putExtra("CURRENT_EQUATION", equation)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            
            // 2. Use getBroadcast (NOT getActivity)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 
                requestCode, // Unique request code for each button
                intent, 
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            // 3. Attach to the specific button view
            views.setOnClickPendingIntent(id, pendingIntent)
            requestCode++
        }
        
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
