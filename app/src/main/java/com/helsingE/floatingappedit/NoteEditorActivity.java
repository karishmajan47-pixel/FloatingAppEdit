package com.helsingE.floatingappedit;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RemoteViews;

public class NoteEditorActivity extends Activity {

    private int appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);

        // Get the widget ID from the intent
        Intent intent = getIntent();
        Bundle extras = intent.getExtras();
        if (extras != null) {
            appWidgetId = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        final EditText editText = findViewById(R.id.note_edit_text);
        Button saveBtn = findViewById(R.id.save_note_btn);

        // Load existing note text
        SharedPreferences prefs = getSharedPreferences("MyNotes", Context.MODE_PRIVATE);
        String existingNote = prefs.getString("note_text", "");
        editText.setText(existingNote);
        editText.setSelection(editText.getText().length()); // Put cursor at the end

        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Save the text
                String newNote = editText.getText().toString();
                SharedPreferences.Editor editor = getSharedPreferences("MyNotes", Context.MODE_PRIVATE).edit();
                editor.putString("note_text", newNote);
                editor.apply();

                // Update the widget immediately
                AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(getApplicationContext());
                RemoteViews views = new RemoteViews(getPackageName(), R.layout.widget_note);
                views.setTextViewText(R.id.note_text, newNote.isEmpty() ? "Tap to edit note..." : newNote);
                appWidgetManager.updateAppWidget(appWidgetId, views);

                // Close the editor
                finish();
            }
        });
    }
}
