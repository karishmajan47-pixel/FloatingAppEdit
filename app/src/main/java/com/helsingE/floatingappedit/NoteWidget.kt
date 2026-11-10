    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_note)

        val prefs = context.getSharedPreferences("MyNotes", Context.MODE_PRIVATE)
        val savedNote = prefs.getString("note_text", "")
        views.setTextViewText(R.id.note_text, if (savedNote.isNullOrEmpty()) "Tap to edit note..." else savedNote)

        // 👇 THIS NOW OPENS THE EDITOR 👇
        val intent = Intent(context, NoteEditorActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        
        // We use getActivity here, but we point to NoteEditorActivity, NOT MainActivity
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        views.setOnClickPendingIntent(R.id.note_text, pendingIntent)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
