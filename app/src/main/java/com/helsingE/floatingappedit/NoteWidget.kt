    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_note)

        val prefs = context.getSharedPreferences("MyNotes", Context.MODE_PRIVATE)
        val savedNote = prefs.getString("note_text", "Tap to edit note...")
        views.setTextViewText(R.id.note_text, savedNote)

        // 👇 THIS IS THE FIX 👇
        // We use an Intent to NoteWidget, NOT MainActivity
        val intent = Intent(context, NoteWidget::class.java).apply {
            action = "com.helsingE.floatingappedit.NOTE_CLICK"
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        
        // We use getBroadcast, NOT getActivity
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        views.setOnClickPendingIntent(R.id.note_text, pendingIntent)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
