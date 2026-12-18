package com.Notes;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class NoteDetailActivity extends AppCompatActivity {

    private TextView tvTitle, tvContent, tvFolder;
    private Button btnEdit, btnDelete, btnEmail;
    private DatabaseHelper databaseHelper;
    private int noteId;
    private String title, content, folder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_detail);

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvContent = findViewById(R.id.tvDetailContent);
        tvFolder = findViewById(R.id.tvDetailFolder);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);
        btnEmail = findViewById(R.id.btnEmail);

        // Safety check – if button is missing, show error
        if (btnEmail == null) {
            Toast.makeText(this, "ERROR: Email button not found!", Toast.LENGTH_LONG).show();
        } else {
            btnEmail.setVisibility(android.view.View.VISIBLE);
        }

        databaseHelper = new DatabaseHelper(this);

        noteId = getIntent().getIntExtra("note_id", -1);
        title = getIntent().getStringExtra("title");
        content = getIntent().getStringExtra("content");
        folder = getIntent().getStringExtra("folder");

        tvTitle.setText(title);
        tvContent.setText(content);
        tvFolder.setText(folder);

        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(NoteDetailActivity.this, AddEditNoteActivity.class);
            intent.putExtra("note_id", noteId);
            intent.putExtra("title", title);
            intent.putExtra("content", content);
            intent.putExtra("folder", folder);
            startActivity(intent);
            finish();
        });

        // ✅ Open the full email composition form
        btnEmail.setOnClickListener(v -> {
            Intent intent = new Intent(NoteDetailActivity.this, EmailComposeActivity.class);
            intent.putExtra("note_title", title);
            intent.putExtra("note_content", content);
            intent.putExtra("note_folder", folder);
            startActivity(intent);
        });

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(NoteDetailActivity.this)
                    .setTitle("Delete Note")
                    .setMessage("Are you sure you want to delete this note?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        databaseHelper.moveToTrash(noteId);
                        Toast.makeText(NoteDetailActivity.this, "Note moved to trash", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }
}