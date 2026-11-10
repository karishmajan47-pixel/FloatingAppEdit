package com.helsingE.floatingappedit // MUST MATCH YOUR PACKAGE

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast

class NoteWidget : AppWidgetProvider() {

    // 1. This runs when the widget is first added to the screen or updated
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    // 2. THIS IS WHERE ONRECEIVE GOES! It handles the button clicks.
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        
        if (intent.action == "com.helsingE.floatingappedit.NOTE_CLICK") {
            // When clicked, it will show a toast instead of opening the main app!
            Toast.makeText(context, "Notepad tapped! (Editor coming soon)", Toast.LENGTH_SHORT).show()
        }
    }

    // 3. This draws the widget on the screen
    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_note)

        val prefs = context.getSharedPreferences("MyNotes", Context.MODE_PRIVATE)
        val savedNote = prefs.getString("note_text", "Tap to edit note...")
        views.setTextViewText(R.id.note_text, savedNote)

        // Create the intent targeting NoteWidget (NOT MainActivity)
        val intent = Intent(context, NoteWidget::class.java).apply {
            action = "com.helsingE.floatingappedit.NOTE_CLICK"
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        
        // Use getBroadcast (NOT getActivity)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        views.setOnClickPendingIntent(R.id.note_text, pendingIntent)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
