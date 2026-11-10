package com.helsingE.floatingappedit // MATCH YOUR PACKAGE

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class NoteWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_note)

        // Read the saved note from SharedPreferences
        val prefs = context.getSharedPreferences("MyNotes", Context.MODE_PRIVATE)
        val savedNote = prefs.getString("note_text", "Tap to edit note...")

        views.setTextViewText(R.id.note_text, savedNote)

        // When tapped, open the app (or a specific note-taking activity)
        // Make sure you create an Activity in your app to actually type the note!
        val intent = Intent(context, MainActivity::class.java) 
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Attach click to the whole layout
        views.setOnClickPendingIntent(R.id.note_text, pendingIntent)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
