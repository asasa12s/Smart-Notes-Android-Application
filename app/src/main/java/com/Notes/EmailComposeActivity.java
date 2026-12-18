package com.Notes;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class EmailComposeActivity extends AppCompatActivity {

    private EditText etFrom, etRecipient, etSubject, etBody;
    private ImageView ivBack, ivAttachment, ivSend, ivOverflow;
    private Toolbar toolbar;

    private DatabaseHelper databaseHelper;
    private String currentUserEmail;
    private Uri attachmentUri = null;

    private static final int FILE_PICKER_REQUEST = 400;
    private static final int GALLERY_PICKER_REQUEST = 401;
    private static final int NOTE_PICKER_REQUEST = 402;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_email_compose);

        databaseHelper = new DatabaseHelper(this);

        SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
        currentUserEmail = prefs.getString("user_email", "");
        if (currentUserEmail.isEmpty()) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupToolbar();
        setupListeners();

        // Pre-fill subject and body from intent (if coming from note)
        String noteTitle = getIntent().getStringExtra("note_title");
        String noteContent = getIntent().getStringExtra("note_content");
        if (!TextUtils.isEmpty(noteTitle)) {
            etSubject.setText(noteTitle);
        }
        if (!TextUtils.isEmpty(noteContent)) {
            etBody.setText(noteContent);
        }

        // Do NOT auto-fill the From field – let the user type it
        // etFrom.setText(currentUserEmail);  <-- removed

        String recipient = getIntent().getStringExtra("recipient");
        if (!TextUtils.isEmpty(recipient)) {
            etRecipient.setText(recipient);
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarEmail);
        etFrom = findViewById(R.id.etFrom);
        etRecipient = findViewById(R.id.etRecipient);
        etSubject = findViewById(R.id.etSubject);
        etBody = findViewById(R.id.etBody);
        ivBack = findViewById(R.id.ivBack);
        ivAttachment = findViewById(R.id.ivAttachment);
        ivSend = findViewById(R.id.ivSend);
        ivOverflow = findViewById(R.id.ivOverflow);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
    }

    private void setupListeners() {
        ivBack.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(etSubject.getText()) || !TextUtils.isEmpty(etBody.getText())) {
                new AlertDialog.Builder(this)
                        .setTitle("Discard draft?")
                        .setMessage("You have unsaved changes. Are you sure you want to discard?")
                        .setPositiveButton("Discard", (d, w) -> finish())
                        .setNegativeButton("Keep editing", null)
                        .show();
            } else {
                finish();
            }
        });

        ivSend.setOnClickListener(v -> sendEmail());

        ivAttachment.setOnClickListener(v -> showAttachmentOptions());

        ivOverflow.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v);
            popup.getMenu().add("Clear fields");
            popup.getMenu().add("Discard draft");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getTitle().equals("Clear fields")) {
                    clearFields();
                } else if (item.getTitle().equals("Discard draft")) {
                    finish();
                }
                return true;
            });
            popup.show();
        });
    }

    private void showAttachmentOptions() {
        String[] options = {"📎 Attach from Gallery", "📁 Attach from Files", "📝 Attach from Notes"};
        new AlertDialog.Builder(this)
                .setTitle("Attach file")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            openGalleryPicker();
                            break;
                        case 1:
                            openFilePicker();
                            break;
                        case 2:
                            pickNoteForAttachment();
                            break;
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openGalleryPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, GALLERY_PICKER_REQUEST);
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, FILE_PICKER_REQUEST);
    }

    private void pickNoteForAttachment() {
        Cursor cursor = databaseHelper.getUserNotes(currentUserEmail, "All Notes", "all");
        if (cursor == null || cursor.getCount() == 0) {
            Toast.makeText(this, "No notes found", Toast.LENGTH_SHORT).show();
            if (cursor != null) cursor.close();
            return;
        }

        List<String> titles = new ArrayList<>();
        List<String> contents = new ArrayList<>();
        while (cursor.moveToNext()) {
            titles.add(cursor.getString(cursor.getColumnIndexOrThrow("title")));
            contents.add(cursor.getString(cursor.getColumnIndexOrThrow("content")));
        }
        cursor.close();

        String[] titleArray = titles.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Select a note to attach")
                .setItems(titleArray, (dialog, which) -> {
                    String noteContent = contents.get(which);
                    try {
                        File cacheDir = getCacheDir();
                        File noteFile = new File(cacheDir, "attached_note.txt");
                        java.io.FileOutputStream fos = new java.io.FileOutputStream(noteFile);
                        fos.write(noteContent.getBytes());
                        fos.close();
                        attachmentUri = FileProvider.getUriForFile(this,
                                getPackageName() + ".fileprovider", noteFile);
                        Toast.makeText(this, "Note attached: " + titles.get(which), Toast.LENGTH_SHORT).show();
                        ivAttachment.setColorFilter(0xFF2196F3);
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(this, "Failed to attach note", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            if (requestCode == GALLERY_PICKER_REQUEST || requestCode == FILE_PICKER_REQUEST) {
                Uri uri = data.getData();
                if (uri != null) {
                    attachmentUri = uri;
                    Toast.makeText(this, "File attached", Toast.LENGTH_SHORT).show();
                    ivAttachment.setColorFilter(0xFF2196F3);
                }
            }
        }
    }

    private void clearFields() {
        etFrom.setText("");
        etRecipient.setText("");
        etSubject.setText("");
        etBody.setText("");
        attachmentUri = null;
        ivAttachment.clearColorFilter();
        Toast.makeText(this, "Fields cleared", Toast.LENGTH_SHORT).show();
    }

    private void sendEmail() {
        String from = etFrom.getText().toString().trim();
        String recipient = etRecipient.getText().toString().trim();
        String subject = etSubject.getText().toString().trim();
        String body = etBody.getText().toString().trim();

        if (TextUtils.isEmpty(recipient)) {
            etRecipient.setError("Recipient email required");
            etRecipient.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(subject)) {
            etSubject.setError("Subject required");
            etSubject.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(body)) {
            etBody.setError("Message required");
            etBody.requestFocus();
            return;
        }

        // Optionally prepend the "From" to the body so the recipient sees who sent it
        String finalBody = body;
        if (!TextUtils.isEmpty(from)) {
            finalBody = "From: " + from + "\n\n" + body;
        }

        Intent emailIntent = new Intent(Intent.ACTION_SEND);
        emailIntent.setType("message/rfc822");
        emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{recipient});
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, subject);
        emailIntent.putExtra(Intent.EXTRA_TEXT, finalBody);

        if (attachmentUri != null) {
            emailIntent.putExtra(Intent.EXTRA_STREAM, attachmentUri);
            emailIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }

        try {
            startActivity(Intent.createChooser(emailIntent, "Send email via..."));
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "No email app installed", Toast.LENGTH_LONG).show();
        }
    }
}