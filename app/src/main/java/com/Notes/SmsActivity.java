package com.Notes;

import android.Manifest;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.Telephony;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SmsActivity extends AppCompatActivity {

    private ListView lvChatList;
    private EditText etSearch;
    private TextView btnNewChat;
    private TextView layoutEmpty;
    private Toolbar toolbar;

    private List<ChatConversation> chatList = new ArrayList<>();
    private List<ChatConversation> filteredList = new ArrayList<>();
    private ChatListAdapter chatAdapter;

    private static final int CONTACT_PICKER_REQUEST = 300;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms);

        initViews();
        setupToolbar();
        setupListeners();

        if (!hasSmsPermissions()) {
            requestSmsPermissions();
        } else {
            loadRealChats();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarSms);
        lvChatList = findViewById(R.id.lvChatList);
        etSearch = findViewById(R.id.etSearchChat);
        btnNewChat = findViewById(R.id.btnNewChat);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        // ✅ FIXED: Adapter with click listener (Like your friend)
        chatAdapter = new ChatListAdapter(this, filteredList, chat -> {
            Intent intent = new Intent(SmsActivity.this, ChatDetailActivity.class);
            intent.putExtra(ChatDetailActivity.EXTRA_CONTACT_NAME, chat.contactName);
            intent.putExtra(ChatDetailActivity.EXTRA_CONTACT_NUMBER, chat.contactNumber);
            startActivity(intent);
        });
        lvChatList.setAdapter(chatAdapter);

        // Make list view clickable
        lvChatList.setClickable(true);
        lvChatList.setFocusable(true);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Messages");
        }
    }

    private void setupListeners() {
        // New chat button - opens contact picker
        btnNewChat.setOnClickListener(v -> openContactPicker());

        // ❌ REMOVED: lvChatList.setOnItemClickListener (now handled in adapter)

        // Search functionality
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterChats(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void openContactPicker() {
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

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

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

                    // Open chat detail directly
                    Intent intent = new Intent(SmsActivity.this, ChatDetailActivity.class);
                    intent.putExtra(ChatDetailActivity.EXTRA_CONTACT_NAME, name);
                    intent.putExtra(ChatDetailActivity.EXTRA_CONTACT_NUMBER, number);
                    startActivity(intent);

                    Toast.makeText(this, "Chat with " + name, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private void loadRealChats() {
        chatList.clear();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permission required to read SMS", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                Cursor cursor = getContentResolver().query(
                        Telephony.Sms.CONTENT_URI,
                        null,
                        null,
                        null,
                        Telephony.Sms.DEFAULT_SORT_ORDER
                );

                if (cursor != null) {
                    Map<String, ChatConversation> conversationMap = new HashMap<>();

                    try {
                        while (cursor.moveToNext()) {
                            String address = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS));
                            String body = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY));
                            long date = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE));
                            int type = cursor.getInt(cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE));

                            if (address == null || address.isEmpty() || body == null) continue;

                            String cleanNumber = address.replaceAll("[^0-9]", "");
                            if (cleanNumber.isEmpty()) continue;

                            // Use LAST 10 digits as key (fixes duplicates)
                            String key = cleanNumber.length() > 10 ?
                                    cleanNumber.substring(cleanNumber.length() - 10) :
                                    cleanNumber;

                            // Get contact name
                            String contactName = getContactName(cleanNumber);
                            if (contactName == null || contactName.isEmpty()) {
                                contactName = address;
                            }

                            // Check if this conversation already exists
                            ChatConversation existing = conversationMap.get(key);

                            if (existing != null) {
                                // Update if this message is newer
                                if (date > existing.lastMessageTime) {
                                    existing.lastMessage = body;
                                    existing.lastMessageTime = date;
                                    existing.lastMessageType = (type == Telephony.Sms.MESSAGE_TYPE_SENT) ? "Sent" : "Received";
                                }
                            } else {
                                String typeStr = (type == Telephony.Sms.MESSAGE_TYPE_SENT) ? "Sent" : "Received";
                                ChatConversation conv = new ChatConversation(
                                        contactName,
                                        cleanNumber,
                                        body,
                                        date,
                                        typeStr
                                );
                                conversationMap.put(key, conv);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    cursor.close();

                    chatList.addAll(conversationMap.values());
                    java.util.Collections.sort(chatList, (c1, c2) -> Long.compare(c2.lastMessageTime, c1.lastMessageTime));
                }
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Cannot read SMS: Permission denied", Toast.LENGTH_SHORT).show();
        }

        filteredList.clear();
        filteredList.addAll(chatList);
        chatAdapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private String getContactName(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) return null;

        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber));
            String[] projection = new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME};
            Cursor cursor = getContentResolver().query(uri, projection, null, null, null);

            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        return cursor.getString(0);
                    }
                } finally {
                    cursor.close();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void filterChats(String query) {
        filteredList.clear();

        if (TextUtils.isEmpty(query)) {
            filteredList.addAll(chatList);
        } else {
            String lowerQuery = query.toLowerCase().trim();
            for (ChatConversation chat : chatList) {
                if (chat.contactName.toLowerCase().contains(lowerQuery) ||
                        chat.lastMessage.toLowerCase().contains(lowerQuery)) {
                    filteredList.add(chat);
                }
            }
        }

        chatAdapter.notifyDataSetChanged();
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (filteredList.isEmpty()) {
            lvChatList.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            lvChatList.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }
    }

    private boolean hasSmsPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestSmsPermissions() {
        List<String> perms = new ArrayList<>();
        perms.add(Manifest.permission.SEND_SMS);
        perms.add(Manifest.permission.READ_SMS);
        perms.add(Manifest.permission.RECEIVE_SMS);
        perms.add(Manifest.permission.READ_CONTACTS);

        ActivityCompat.requestPermissions(this,
                perms.toArray(new String[0]),
                200);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 200) {
            boolean allGranted = true;
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                Toast.makeText(this, "Permissions granted", Toast.LENGTH_SHORT).show();
                loadRealChats();
            } else {
                Toast.makeText(this, "Permissions required for SMS", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasSmsPermissions()) {
            loadRealChats();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}