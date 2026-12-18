package com.Notes;

import android.content.Context;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CursorAdapter;
import android.widget.ImageView;
import android.widget.TextView;

public class NoteAdapter extends CursorAdapter {

    private DatabaseHelper databaseHelper;
    private String currentUserEmail;

    // ============ FIXED CONSTRUCTOR ============
    public NoteAdapter(Context context, Cursor cursor) {
        // Use FLAG_REGISTER_CONTENT_OBSERVER instead of 0
        super(context, cursor, CursorAdapter.FLAG_REGISTER_CONTENT_OBSERVER);
        databaseHelper = new DatabaseHelper(context);
        android.content.SharedPreferences prefs = context.getSharedPreferences("NotesApp", Context.MODE_PRIVATE);
        currentUserEmail = prefs.getString("user_email", "");
    }

    @Override
    public View newView(Context context, Cursor cursor, ViewGroup parent) {
        return LayoutInflater.from(context).inflate(R.layout.list_item_note, parent, false);
    }

    @Override
    public void bindView(View view, Context context, Cursor cursor) {
        try {
            TextView tvTitle = view.findViewById(R.id.tvNoteTitle);
            TextView tvContent = view.findViewById(R.id.tvNoteContent);
            TextView tvDate = view.findViewById(R.id.tvNoteDate);
            TextView tvFolder = view.findViewById(R.id.tvNoteFolder);
            ImageView ivPin = view.findViewById(R.id.ivPin);

            String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String content = cursor.getString(cursor.getColumnIndexOrThrow("content"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            String time = cursor.getString(cursor.getColumnIndexOrThrow("time"));
            String folder = cursor.getString(cursor.getColumnIndexOrThrow("folder"));
            int pinned = cursor.getInt(cursor.getColumnIndexOrThrow("pinned"));
            int noteId = cursor.getInt(cursor.getColumnIndexOrThrow("id"));

            tvTitle.setText(title);
            if (content.length() > 100) {
                tvContent.setText(content.substring(0, 100) + "...");
            } else {
                tvContent.setText(content);
            }
            tvDate.setText(date + " • " + time);
            tvFolder.setText(folder);
            ivPin.setImageResource(pinned == 1 ? android.R.drawable.star_on : android.R.drawable.star_off);

            ivPin.setOnClickListener(v -> {
                boolean newPinState = pinned == 0;
                databaseHelper.updateNotePinned(noteId, newPinState);
                notifyDataSetChanged();
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}