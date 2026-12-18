package com.Notes;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class AddEditNoteActivity extends AppCompatActivity {

    private EditText etTitle, etContent;
    private Spinner spinnerFolder;
    private Button btnSave, btnCancel, btnVoiceRecord;
    private Toolbar toolbar;

    private DatabaseHelper databaseHelper;
    private String currentUserEmail;
    private String selectedFolder = "All Notes";
    private int noteId = -1;
    private boolean isEditMode = false;
    private ArrayList<String> foldersList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_note);

        // Get user email from session
        SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
        currentUserEmail = prefs.getString("user_email", "");

        if (currentUserEmail.isEmpty()) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        // Initialize views
        toolbar = findViewById(R.id.toolbarAddNote);
        etTitle = findViewById(R.id.etNoteTitle);
        etContent = findViewById(R.id.etNoteContent);
        spinnerFolder = findViewById(R.id.spinnerFolder);
        btnSave = findViewById(R.id.btnSaveNote);
        btnCancel = findViewById(R.id.btnCancel);
        btnVoiceRecord = findViewById(R.id.btnVoiceRecord);

        // Check if editing existing note
        Intent intent = getIntent();
        if (intent != null) {
            noteId = intent.getIntExtra("note_id", -1);
            String title = intent.getStringExtra("title");
            String content = intent.getStringExtra("content");
            String folder = intent.getStringExtra("folder");

            if (noteId != -1 && title != null) {
                isEditMode = true;
                toolbar.setTitle("Edit Note");
                etTitle.setText(title);
                etContent.setText(content);
                selectedFolder = folder != null ? folder : "All Notes";
            } else {
                toolbar.setTitle("Create New Note");
                selectedFolder = intent.getStringExtra("folder");
                if (selectedFolder == null) selectedFolder = "All Notes";
            }
        }

        // Set toolbar
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        // Load folders into spinner
        loadFolders();

        // Save button click
        btnSave.setOnClickListener(v -> saveNote());

        // Cancel button click
        btnCancel.setOnClickListener(v -> finish());

        // Voice Record button click
        btnVoiceRecord.setOnClickListener(v -> {
            Intent intentVoice = new Intent(AddEditNoteActivity.this, VoiceRecorderActivity.class);
            startActivity(intentVoice);
        });
    }

    private void loadFolders() {
        Cursor cursor = null;
        foldersList.clear();
        foldersList.add("All Notes"); // Default

        try {
            cursor = databaseHelper.getUserFolders(currentUserEmail);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String folderName = cursor.getString(1);
                    if (!foldersList.contains(folderName)) {
                        foldersList.add(folderName);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                foldersList
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFolder.setAdapter(adapter);

        // Set selected folder
        int position = foldersList.indexOf(selectedFolder);
        if (position >= 0) {
            spinnerFolder.setSelection(position);
        }
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        String folder = spinnerFolder.getSelectedItem().toString();

        // Validate input
        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Please enter a title");
            etTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(content)) {
            etContent.setError("Please enter content");
            etContent.requestFocus();
            return;
        }

        boolean success;
        boolean isNewNote = (noteId == -1);

        if (isEditMode) {
            // Update existing note
            success = databaseHelper.updateNote(noteId, title, content, folder, currentUserEmail);
        } else {
            // Insert new note
            long result = databaseHelper.insertNote(title, content, folder, currentUserEmail);
            success = (result != -1);
        }

        if (success) {
            if (isNewNote) {
                // Add notification with title, date and time
                addNotification("New note created: " + title);
            }
            Toast.makeText(this, "Note saved successfully!", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Failed to save note", Toast.LENGTH_SHORT).show();
        }
    }

    // ============ NOTIFICATION METHOD ============
    private void addNotification(String notificationText) {
        SharedPreferences prefs = getSharedPreferences("Notifications", MODE_PRIVATE);
        String json = prefs.getString("notifications_list", "[]");
        try {
            JSONArray array = new JSONArray(json);

            // Get current date and time
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            Date date = new Date();
            String currentDate = dateFormat.format(date);
            String currentTime = timeFormat.format(date);

            // Format: "New note created: My Note Title (12:30 PM, 23/06/2026)"
            String fullNotification = notificationText + " (" + currentTime + ", " + currentDate + ")";
            array.put(fullNotification);

            // Keep only last 50 notifications
            if (array.length() > 50) {
                JSONArray newArray = new JSONArray();
                for (int i = array.length() - 50; i < array.length(); i++) {
                    newArray.put(array.get(i));
                }
                array = newArray;
            }
            prefs.edit().putString("notifications_list", array.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }
}