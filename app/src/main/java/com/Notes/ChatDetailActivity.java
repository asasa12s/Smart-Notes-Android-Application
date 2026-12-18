package com.Notes;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatDetailActivity extends AppCompatActivity {

    public static final String EXTRA_CONTACT_NAME = "contact_name";
    public static final String EXTRA_CONTACT_NUMBER = "contact_number";

    private TextView tvContactName;
    private EditText etMessageInput;
    private ImageButton btnSendMessage;
    private ImageButton btnAttach;
    private ListView lvMessages;
    private Toolbar toolbar;

    private List<ChatMessage> messageList = new ArrayList<>();
    private MessageAdapter messageAdapter;
    private String contactName = "";
    private String contactNumber = "";

    private static final int FILE_PICKER_REQUEST = 1001;
    private static final int CONTACT_PICKER_REQUEST = 300;

    // Content Observer for real-time updates
    private ContentObserver smsObserver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_detail);

        contactName = getIntent().getStringExtra(EXTRA_CONTACT_NAME);
        contactNumber = getIntent().getStringExtra(EXTRA_CONTACT_NUMBER);

        if (contactName == null) contactName = "Unknown";
        if (contactNumber == null) contactNumber = "";

        initViews();
        setupToolbar();
        setupListeners();
        loadRealMessages();
        setupSmsObserver();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarChatDetail);
        tvContactName = findViewById(R.id.tvChatContactName);
        etMessageInput = findViewById(R.id.etChatMessage);
        btnSendMessage = findViewById(R.id.btnSendChatMessage);
        btnAttach = findViewById(R.id.btnAttach);
        lvMessages = findViewById(R.id.lvChatMessages);

        messageAdapter = new MessageAdapter(this, messageList);
        lvMessages.setAdapter(messageAdapter);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }
        tvContactName.setText(contactName);
    }

    private void setupListeners() {
        btnSendMessage.setOnClickListener(v -> sendMessage());
        btnAttach.setOnClickListener(v -> showAttachPopup());
    }

    // Plus button options with Contacts
    private void showAttachPopup() {
        PopupMenu popup = new PopupMenu(this, btnAttach);
        popup.getMenu().add(1, 1, 1, "📎 Attachment");
        popup.getMenu().add(1, 2, 2, "👤 Contacts");
        popup.getMenu().add(1, 3, 3, "📝 Notes");
        popup.getMenu().add(1, 4, 4, "📍 Location");

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    openFilePicker();
                    return true;
                case 2:
                    openContacts();
                    return true;
                case 3:
                    openNotesPicker();
                    return true;
                case 4:
                    openLocation();
                    return true;
                default:
                    return false;
            }
        });

        popup.show();
    }

    // Open file picker
    private void openFilePicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, FILE_PICKER_REQUEST);
        } else {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, FILE_PICKER_REQUEST);
        }
    }

    // Open contacts picker
    private void openContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS},
                    CONTACT_PICKER_REQUEST);
            return;
        }

        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        startActivityForResult(intent, CONTACT_PICKER_REQUEST);
    }

    // Open notes picker
    private void openNotesPicker() {
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        String userEmail = getSharedPreferences("NotesApp", MODE_PRIVATE).getString("user_email", "");

        Cursor cursor = dbHelper.getUserNotes(userEmail, "All Notes", "all");

        if (cursor == null || cursor.getCount() == 0) {
            Toast.makeText(this, "No notes found", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> noteTitles = new ArrayList<>();
        List<String> noteContents = new ArrayList<>();

        while (cursor.moveToNext()) {
            String title = cursor.getString(cursor.getColumnIndexOrThrow("title"));
            String content = cursor.getString(cursor.getColumnIndexOrThrow("content"));
            noteTitles.add(title);
            noteContents.add(content);
        }
        cursor.close();
        dbHelper.close();

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Select a note to send");

        String[] titles = noteTitles.toArray(new String[0]);
        builder.setItems(titles, (dialog, which) -> {
            String selectedNote = noteTitles.get(which) + "\n\n" + noteContents.get(which);
            etMessageInput.setText(selectedNote);
            Toast.makeText(this, "Note loaded! Press send to share.", Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void openLocation() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=current+location"));
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            Toast.makeText(this, "No maps app found", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_PICKER_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri fileUri = data.getData();
            if (fileUri != null) {
                String fileName = getFileName(fileUri);
                etMessageInput.setText("📎 " + fileName + "\n\n(File shared)");
                Toast.makeText(this, "File selected: " + fileName, Toast.LENGTH_SHORT).show();
            }
        }

        // ✅ FIXED: Contacts picker result
        if (requestCode == CONTACT_PICKER_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri contactUri = data.getData();
            if (contactUri != null) {
                String[] projection = new String[]{
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                };

                ContentResolver resolver = getContentResolver();
                Cursor cursor = resolver.query(contactUri, projection, null, null, null);

                if (cursor != null && cursor.moveToFirst()) {
                    String name = cursor.getString(cursor.getColumnIndexOrThrow(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                    String number = cursor.getString(cursor.getColumnIndexOrThrow(
                            ContactsContract.CommonDataKinds.Phone.NUMBER));
                    number = number.replaceAll("[^0-9+]", "");

                    cursor.close();

                    // ✅ FIXED: Use ChatDetailActivity.this (not SmsActivity.this)
                    Intent intent = new Intent(ChatDetailActivity.this, ChatDetailActivity.class);
                    intent.putExtra(ChatDetailActivity.EXTRA_CONTACT_NAME, name);
                    intent.putExtra(ChatDetailActivity.EXTRA_CONTACT_NUMBER, number);
                    startActivity(intent);

                    Toast.makeText(this, "Chat with " + name, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private String getFileName(Uri uri) {
        String fileName = null;
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex);
                    }
                }
            }
        }
        if (fileName == null) {
            fileName = uri.getPath();
            if (fileName != null) {
                int lastSlash = fileName.lastIndexOf('/');
                if (lastSlash != -1) {
                    fileName = fileName.substring(lastSlash + 1);
                }
            }
        }
        return fileName != null ? fileName : "unknown_file";
    }

    private void sendMessage() {
        String message = etMessageInput.getText().toString().trim();

        if (TextUtils.isEmpty(message)) {
            etMessageInput.setError("Type a message");
            return;
        }

        if (TextUtils.isEmpty(contactNumber)) {
            Toast.makeText(this, "No contact number available", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.SEND_SMS},
                    100);
            return;
        }

        try {
            SmsManager smsManager = SmsManager.getDefault();
            ArrayList<String> messageParts = smsManager.divideMessage(message);
            smsManager.sendMultipartTextMessage(contactNumber, null, messageParts, null, null);

            saveMessageToSent(message);

            ChatMessage chatMsg = new ChatMessage(message, System.currentTimeMillis(), "Sent", "Me");
            messageList.add(chatMsg);

            runOnUiThread(() -> {
                messageAdapter.notifyDataSetChanged();
                lvMessages.setSelection(messageList.size() - 1);
            });

            etMessageInput.setText("");
            Toast.makeText(this, "Message sent", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveMessageToSent(String message) {
        try {
            ContentValues values = new ContentValues();
            values.put("address", contactNumber);
            values.put("body", message);
            values.put("date", System.currentTimeMillis());
            values.put("read", 1);
            values.put("type", Telephony.TextBasedSmsColumns.MESSAGE_TYPE_SENT);

            getContentResolver().insert(Uri.parse("content://sms/sent"), values);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadRealMessages() {
        messageList.clear();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                String cleanNumber = contactNumber.replaceAll("[^0-9+]", "");
                String digitsOnly = cleanNumber.replace("+", "");
                String last10Digits = digitsOnly.length() > 10 ? digitsOnly.substring(digitsOnly.length() - 10) : digitsOnly;

                String selection = Telephony.Sms.ADDRESS + " LIKE ? OR " +
                        Telephony.Sms.ADDRESS + " LIKE ?";
                String[] selectionArgs = {
                        "%" + cleanNumber + "%",
                        "%" + last10Digits + "%"
                };

                Cursor cursor = getContentResolver().query(
                        Telephony.Sms.CONTENT_URI,
                        null,
                        selection,
                        selectionArgs,
                        Telephony.Sms.DEFAULT_SORT_ORDER
                );

                if (cursor != null) {
                    try {
                        while (cursor.moveToNext()) {
                            String address = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS));
                            String body = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY));
                            long date = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE));
                            int type = cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE));

                            if (body == null || body.isEmpty()) continue;

                            String typeStr = (type == Telephony.Sms.MESSAGE_TYPE_INBOX) ? "Received" : "Sent";
                            String sender = (type == Telephony.Sms.MESSAGE_TYPE_INBOX) ? contactName : "Me";

                            ChatMessage msg = new ChatMessage(body, date, typeStr, sender);
                            messageList.add(msg);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    cursor.close();
                }
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Cannot read SMS: Permission denied", Toast.LENGTH_SHORT).show();
        }

        java.util.Collections.sort(messageList, (m1, m2) -> Long.compare(m1.time, m2.time));

        runOnUiThread(() -> {
            messageAdapter.notifyDataSetChanged();
            if (messageList.size() > 0) {
                lvMessages.setSelection(messageList.size() - 1);
            }
        });
    }

    // Setup SMS Observer for real-time updates
    private void setupSmsObserver() {
        smsObserver = new ContentObserver(new Handler()) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                super.onChange(selfChange, uri);
                runOnUiThread(() -> loadRealMessages());
            }
        };

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            getContentResolver().registerContentObserver(
                    Uri.parse("content://sms/"),
                    true,
                    smsObserver
            );
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (smsObserver != null) {
            try {
                getContentResolver().unregisterContentObserver(smsObserver);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            loadRealMessages();
        }
    }
}