package com.Notes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView rvChat;
    private EditText etMessage;
    private ImageView ivSend;
    private Toolbar toolbar;

    private DatabaseHelper databaseHelper;
    private String userEmail;
    private ChatAdapter chatAdapter;
    private List<ChatMessage> chatMessages = new ArrayList<>();
    private Handler handler = new Handler();
    private boolean welcomeMessageSent = false;

    private static final String WELCOME_MESSAGE =
            "👋 Welcome to Notes App Support! How can I assist you today?\n\n" +
                    "Type the letter for your issue:\n" +
                    "A. Password Reset\n" +
                    "B. Update Profile\n" +
                    "C. Notes Management\n" +
                    "D. Voice Recorder\n" +
                    "E. General Help";

    public static class ChatMessage {
        public String message;
        public boolean fromUser;
        public long timestamp;

        public ChatMessage(String message, boolean fromUser, long timestamp) {
            this.message = message;
            this.fromUser = fromUser;
            this.timestamp = timestamp;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
        userEmail = prefs.getString("user_email", "");
        if (userEmail.isEmpty()) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        // Clear all previous chat messages for this user
        databaseHelper.deleteAllChatMessages(userEmail);

        toolbar = findViewById(R.id.toolbarChat);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Live Chat");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        rvChat = findViewById(R.id.rvChat);
        etMessage = findViewById(R.id.etMessage);
        ivSend = findViewById(R.id.ivSend);

        chatAdapter = new ChatAdapter(chatMessages);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(chatAdapter);

        // Send welcome message only once
        sendWelcomeMessage();

        ivSend.setOnClickListener(v -> sendMessage());
    }

    private void sendWelcomeMessage() {
        if (!welcomeMessageSent) {
            welcomeMessageSent = true;
            long id = databaseHelper.insertChatMessage(userEmail, WELCOME_MESSAGE, false);
            if (id != -1) {
                chatMessages.add(new ChatMessage(WELCOME_MESSAGE, false, System.currentTimeMillis()));
                chatAdapter.notifyDataSetChanged();
                rvChat.scrollToPosition(chatMessages.size() - 1);
            }
        }
    }

    private void sendMessage() {
        String msg = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(msg)) return;

        long id = databaseHelper.insertChatMessage(userEmail, msg, true);
        if (id != -1) {
            chatMessages.add(new ChatMessage(msg, true, System.currentTimeMillis()));
            chatAdapter.notifyItemInserted(chatMessages.size() - 1);
            rvChat.scrollToPosition(chatMessages.size() - 1);
            etMessage.setText("");

            simulateAgentReply(msg);
        } else {
            Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show();
        }
    }

    private void simulateAgentReply(String userMessage) {
        handler.postDelayed(() -> {
            String reply = getAutoReply(userMessage);
            long id = databaseHelper.insertChatMessage(userEmail, reply, false);
            if (id != -1) {
                chatMessages.add(new ChatMessage(reply, false, System.currentTimeMillis()));
                chatAdapter.notifyItemInserted(chatMessages.size() - 1);
                rvChat.scrollToPosition(chatMessages.size() - 1);
            }
        }, 1000);
    }

    private String getAutoReply(String userMessage) {
        String trimmed = userMessage.trim();
        String lower = trimmed.toLowerCase();

        // ===== LETTER OPTIONS =====
        if (trimmed.length() == 1) {
            char option = trimmed.charAt(0);
            switch (Character.toUpperCase(option)) {
                case 'A':
                    return "🔐 **Password Reset**\n\nTo reset your password:\n1. Go to the Login screen.\n2. Tap 'Forgot Password' (if available).\n3. Follow the instructions sent to your email.\n4. If you don't see it, contact our support team.\n\nAlways use a strong password with letters, numbers, and symbols.";
                case 'B':
                    return "👤 **Update Profile**\n\nTo update your profile:\n1. Open the navigation drawer.\n2. Tap 'Edit Profile'.\n3. Change your name, phone, gender, country, or date of birth.\n4. Tap 'Save Changes'.\n\nYou can also change your profile picture by tapping on the image.";
                case 'C':
                    return "📝 **Notes Management**\n\n• **Create**: Tap the orange + button on the main screen.\n• **Organize**: Use folders (Work, Personal, Ideas, etc.)\n• **Search**: Use the search bar to find notes by title or content.\n• **Delete**: Long-press a note → Move to trash.\n• **Restore**: Go to 'Trash' in the drawer to restore or permanently delete.";
                case 'D':
                    return "🎙️ **Voice Recorder**\n\nTo use the voice recorder:\n1. Open the navigation drawer.\n2. Tap 'Voice Recorder' under Tools.\n3. Press the orange record button to start.\n4. Use pause/resume as needed.\n5. Press stop to save.\n\nYour recordings are saved locally and appear in the list.";
                case 'E':
                    return "📞 **General Help**\n\nCommon topics:\n• Live Chat (you're using it!)\n• Email – from Communications section\n• Phone Call – dial with country code\n• Bluetooth – connect to paired devices\n• Image Editor – crop, filters, brightness\n\nIf you need more, just ask!";
                default:
                    break;
            }
        }

        // ===== SPECIFIC QUERIES =====
        if (lower.contains("email") || lower.contains("send email") || lower.contains("compose email")) {
            return "📧 **Send Email**\n\nTo send an email:\n1. Open the navigation drawer.\n2. Go to 'Communications' → 'Email'.\n3. Enter the recipient's email address.\n4. Add a subject and compose your message.\n5. Tap the send icon (✈️).\n\nYou can also attach files, notes, or images to your email.";
        }

        if (lower.contains("signup") || lower.contains("register") || lower.contains("create account")) {
            return "📝 **Sign Up / Register**\n\nTo create a new account:\n1. Open the app.\n2. On the login screen, tap 'Sign Up'.\n3. Fill in your details:\n   • Full Name (min 3 characters, letters only)\n   • Email Address (valid format)\n   • Phone Number (with country code)\n   • Password (min 8 characters, letters & numbers)\n   • Profile Picture (JPG/PNG, max 100KB)\n4. Tap 'Sign Up'.\n5. Verify your phone with the SMS code.\n6. Login with your new credentials.";
        }

        if (lower.contains("logout") || lower.contains("sign out")) {
            return "🚪 **Logout**\n\nTo logout:\n1. Open the navigation drawer.\n2. Scroll to the bottom.\n3. Tap 'Logout'.\n4. Confirm your choice.\n\nYou will be taken back to the login screen. Your data will remain saved.";
        }

        if (lower.contains("delete note") || lower.contains("remove note")) {
            return "🗑️ **Delete Note**\n\nTo delete a note:\n1. Go to the 'All Notes' section.\n2. Long-press on the note you want to delete.\n3. Select 'Move to Trash'.\n\nTo permanently delete:\n1. Go to 'Trash' in the drawer.\n2. Long-press the note.\n3. Select 'Delete Permanently'.\n\n⚠️ Deleted notes cannot be recovered.";
        }

        if (lower.contains("reset password") || lower.contains("forgot password")) {
            return "🔐 **Reset Password**\n\nTo reset your password:\n1. Go to the Login screen.\n2. Tap 'Forgot Password' (if available).\n3. Enter your registered email or phone.\n4. Follow the instructions sent to your email.\n\nIf you don't see the option, contact our support team.\n\nFor security, use a strong password with letters, numbers, and symbols.";
        }

        if (lower.contains("hello") || lower.contains("hi") || lower.contains("hey")) {
            return "Hello! 👋 How can I help you today? Type A, B, C, D, or E for quick options, or ask me a specific question.";
        }

        if (lower.contains("help") || lower.contains("support")) {
            return WELCOME_MESSAGE;
        }

        if (lower.contains("thank") || lower.contains("thanks")) {
            return "You're welcome! 😊 If you need anything else, just ask. Type A, B, C, D, or E for quick options.";
        }

        // ===== FALLBACK =====
        return "🤔 I'm not sure I understand. Could you rephrase your question?\n\n" +
                "You can type:\n" +
                "• A for Password Reset\n" +
                "• B for Update Profile\n" +
                "• C for Notes Management\n" +
                "• D for Voice Recorder\n" +
                "• E for General Help\n\n" +
                "Or ask me about: Email, Signup, Logout, Delete Note, Reset Password, etc.";
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the chat view
        chatAdapter.notifyDataSetChanged();
    }
}