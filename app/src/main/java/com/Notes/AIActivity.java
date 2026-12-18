package com.Notes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AIActivity extends AppCompatActivity {

    private RecyclerView rvMessages;
    private EditText etMessage;
    private LinearLayout btnSend;
    private LinearLayout llLoading;
    private LinearLayout inputContainer;
    private Toolbar toolbar;

    private AIAdapter adapter;
    private List<AIChatMessage> messageList = new ArrayList<>();

    private DatabaseHelper databaseHelper;
    private String userEmail;

    private ExecutorService executorService = Executors.newSingleThreadExecutor();
    private Handler mainHandler = new Handler(Looper.getMainLooper());

    private static final String CHAT_TYPE = "ai";

    // ============ YOUR ORIGINAL API KEY (Zhipu AI) ============
    private static final String API_KEY = "";
    private static final String API_URL = "https://open.bigmodel.cn/api/paas/v4/chat/completions";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build();

    public static class AIChatMessage {
        public String message;
        public boolean fromUser;
        public long timestamp;

        public AIChatMessage(String message, boolean fromUser, long timestamp) {
            this.message = message;
            this.fromUser = fromUser;
            this.timestamp = timestamp;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai);

        toolbar = findViewById(R.id.toolbarAI);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("AI Assistant");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        rvMessages = findViewById(R.id.rvChatAI);
        etMessage = findViewById(R.id.etMessageAI);
        btnSend = findViewById(R.id.btnSendAI);
        llLoading = findViewById(R.id.llLoadingAI);
        inputContainer = findViewById(R.id.inputContainerAI);

        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AIAdapter(messageList);
        rvMessages.setAdapter(adapter);

        SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
        userEmail = prefs.getString("user_email", "");

        if (userEmail == null || userEmail.isEmpty()) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        // Clear previous messages so it always starts fresh
        databaseHelper.deleteAllAiMessages(userEmail);

        // Load chat history (will be empty after delete)
        loadChatHistory();

        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });

        btnSend.setOnClickListener(v -> sendMessage());
    }

    private void loadChatHistory() {
        messageList.clear();
        android.database.Cursor cursor = databaseHelper.getAiMessages(userEmail);
        boolean hasMessages = false;

        if (cursor != null && cursor.moveToFirst()) {
            hasMessages = true;
            int msgIndex = cursor.getColumnIndex("message");
            int fromUserIndex = cursor.getColumnIndex("is_from_user");
            int timeIndex = cursor.getColumnIndex("timestamp");
            do {
                String msg = cursor.getString(msgIndex);
                boolean fromUser = cursor.getInt(fromUserIndex) == 1;
                long timestamp = cursor.getLong(timeIndex);
                messageList.add(new AIChatMessage(msg, fromUser, timestamp));
            } while (cursor.moveToNext());
            cursor.close();
        }

        // Only add welcome if there are no messages (fresh start)
        if (!hasMessages) {
            addWelcomeMessage();
        }

        adapter.notifyDataSetChanged();
        scrollToBottom();
    }

    private void addWelcomeMessage() {
        String welcome = "👋 Hello! I'm your AI support assistant. How can I help you today?";
        saveMessage(welcome, false);
        addMessageToUI(welcome, false);
    }

    private void sendMessage() {
        String message = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(message)) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        etMessage.setText("");
        saveMessage(message, true);
        addMessageToUI(message, true);
        showLoading(true);

        callAI(message);
    }

    private void callAI(String userMessage) {
        executorService.execute(() -> {
            try {
                Log.d("AIActivity", "🚀 Calling ZHIPU AI API...");

                JSONObject json = new JSONObject();
                json.put("model", "glm-4-flash");

                JSONArray messagesArray = new JSONArray();

                JSONObject systemMsg = new JSONObject();
                systemMsg.put("role", "system");
                systemMsg.put("content", "You are a helpful AI assistant. ALWAYS respond in English. Be friendly, concise, and helpful.");
                messagesArray.put(systemMsg);

                String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                String userMessageWithDate = "Today is " + currentDate + ". " + userMessage;

                JSONObject userMsg = new JSONObject();
                userMsg.put("role", "user");
                userMsg.put("content", userMessageWithDate);
                messagesArray.put(userMsg);

                json.put("messages", messagesArray);
                json.put("max_tokens", 500);
                json.put("temperature", 0.7);

                RequestBody body = RequestBody.create(json.toString(), JSON);

                Request request = new Request.Builder()
                        .url(API_URL)
                        .post(body)
                        .addHeader("Authorization", "Bearer " + API_KEY)
                        .addHeader("Content-Type", "application/json")
                        .build();

                Response response = client.newCall(request).execute();

                int responseCode = response.code();
                String responseBody = response.body() != null ? response.body().string() : "No response body";
                Log.d("AIActivity", "📥 Response code: " + responseCode);

                if (response.isSuccessful()) {
                    String aiReply = parseAIResponse(responseBody);
                    if (aiReply != null && !aiReply.isEmpty()) {
                        runOnUiThread(() -> {
                            showLoading(false);
                            saveMessage(aiReply, false);
                            addMessageToUI(aiReply, false);
                            Toast.makeText(AIActivity.this, "✅ AI responded!", Toast.LENGTH_SHORT).show();
                        });
                        return;
                    }
                }

                // If we reach here, something went wrong
                runOnUiThread(() -> {
                    showLoading(false);
                    String errorMsg = "⚠️ AI service error (code: " + responseCode + ")";
                    // Try to extract error message from response body
                    try {
                        JSONObject errorJson = new JSONObject(responseBody);
                        if (errorJson.has("error")) {
                            JSONObject err = errorJson.getJSONObject("error");
                            errorMsg += " - " + err.optString("message", "Unknown error");
                        }
                    } catch (Exception e) {
                        // ignore
                    }
                    final String finalErrorMsg = errorMsg;
                    saveMessage(finalErrorMsg, false);
                    addMessageToUI(finalErrorMsg, false);
                });

            } catch (Exception e) {
                Log.e("AIActivity", "❌ Exception: " + e.getMessage(), e);
                runOnUiThread(() -> {
                    showLoading(false);
                    String msg = "⚠️ Error: " + e.getMessage();
                    saveMessage(msg, false);
                    addMessageToUI(msg, false);
                });
            }
        });
    }

    private String parseAIResponse(String jsonResponse) {
        try {
            JSONObject obj = new JSONObject(jsonResponse);

            if (obj.has("choices")) {
                JSONArray choices = obj.getJSONArray("choices");
                if (choices != null && choices.length() > 0) {
                    JSONObject choice = choices.getJSONObject(0);
                    if (choice.has("message")) {
                        JSONObject message = choice.getJSONObject("message");
                        if (message.has("content")) {
                            return message.getString("content").trim();
                        }
                    }
                }
            }

            if (obj.has("error")) {
                JSONObject error = obj.getJSONObject("error");
                String errorMsg = error.optString("message", "Unknown API error");
                Log.e("AIActivity", "API returned error: " + errorMsg);
                return null;
            }

            return null;
        } catch (Exception e) {
            Log.e("AIActivity", "Parse error: " + e.getMessage(), e);
            return null;
        }
    }

    private void saveMessage(String message, boolean isFromUser) {
        long id = databaseHelper.insertAiMessage(userEmail, message, isFromUser);
        if (id == -1) {
            Log.e("AIActivity", "Failed to save message");
        }
    }

    private void addMessageToUI(String message, boolean isFromUser) {
        messageList.add(new AIChatMessage(message, isFromUser, System.currentTimeMillis()));
        adapter.notifyItemInserted(messageList.size() - 1);
        scrollToBottom();
    }

    private void showLoading(boolean show) {
        llLoading.setVisibility(show ? View.VISIBLE : View.GONE);
        btnSend.setEnabled(!show);
        etMessage.setEnabled(!show);
        if (show) {
            scrollToBottom();
        }
    }

    private void scrollToBottom() {
        if (!messageList.isEmpty()) {
            rvMessages.smoothScrollToPosition(messageList.size() - 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload chat history to reflect any changes (but it will not add a duplicate welcome)
        loadChatHistory();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}