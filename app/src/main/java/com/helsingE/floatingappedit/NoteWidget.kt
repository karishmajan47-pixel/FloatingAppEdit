package com.helsingE.floatingappedit // MUST MATCH YOUR PACKAGE

// 👇 THESE ARE THE MISSING IMPORTS 👇
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
// 👆 ---------------------- 👆

class NoteWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_note)

        val prefs = context.getSharedPreferences("MyNotes", Context.MODE_PRIVATE)
        val savedNote = prefs.getString("note_text", "")
        views.setTextViewText(R.id.note_text, if (savedNote.isNullOrEmpty()) "Tap to edit note..." else savedNote)

        // Open the Editor Activity
        val intent = Intent(context, NoteEditorActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        views.setOnClickPendingIntent(R.id.note_text, pendingIntent)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
