package com.Notes;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.textview.MaterialTextView;

import org.mindrot.jbcrypt.BCrypt;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout emailLayout, passwordLayout;
    private TextInputEditText emailInput, passwordInput;
    private MaterialTextView errorText, signupLink;
    private MaterialButton loginButton;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        databaseHelper = new DatabaseHelper(this);

        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        errorText = findViewById(R.id.errorText);
        loginButton = findViewById(R.id.loginButton);
        signupLink = findViewById(R.id.signupLink);

        emailLayout.setHint("Email or Phone Number");

        loginButton.setOnClickListener(v -> attemptLogin());
        signupLink.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, SignupActivity.class));
            finish();
        });
    }

    private void attemptLogin() {
        String identifier = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        boolean isValid = true;

        if (TextUtils.isEmpty(identifier)) {
            emailLayout.setError("Email or Phone required");
            isValid = false;
        } else {
            emailLayout.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            passwordLayout.setError("Password is required");
            isValid = false;
        } else {
            passwordLayout.setError(null);
        }

        if (!isValid) return;

        boolean isEmail = identifier.contains("@");
        String userEmail = null;
        String userPhone = null;

        if (isEmail) {
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(identifier).matches()) {
                emailLayout.setError("Enter a valid email address");
                return;
            }
            // 👇 convert to lowercase for consistent storage
            userEmail = identifier.toLowerCase();
        } else {
            if (identifier.length() < 7) {
                emailLayout.setError("Enter a valid phone number");
                return;
            }
            userPhone = identifier;
        }

        String storedHash = null;
        if (userEmail != null) {
            storedHash = databaseHelper.getUserPasswordHash(userEmail);
            if (storedHash == null) {
                userPhone = databaseHelper.getUserPhone(userEmail);
                if (userPhone != null && !userPhone.isEmpty()) {
                    storedHash = databaseHelper.getUserPasswordHashByPhone(userPhone);
                    if (storedHash != null) {
                        userEmail = databaseHelper.getUserEmailByPhone(userPhone);
                        // userEmail is already lowercased? We'll convert it to lower again
                        if (userEmail != null) userEmail = userEmail.toLowerCase();
                    }
                }
            }
        } else if (userPhone != null) {
            storedHash = databaseHelper.getUserPasswordHashByPhone(userPhone);
            if (storedHash != null) {
                userEmail = databaseHelper.getUserEmailByPhone(userPhone);
                if (userEmail != null) userEmail = userEmail.toLowerCase();
            }
        }

        if (storedHash == null) {
            errorText.setVisibility(View.VISIBLE);
            errorText.setText("Account doesn't exist. Please sign up.");
            return;
        }

        boolean passwordMatches = false;
        if (storedHash.startsWith("$2a$") || storedHash.startsWith("$2b$") || storedHash.startsWith("$2y$")) {
            try {
                passwordMatches = BCrypt.checkpw(password, storedHash);
            } catch (IllegalArgumentException e) {
                passwordMatches = password.equals(storedHash);
                if (passwordMatches) {
                    String newHash = BCrypt.hashpw(password, BCrypt.gensalt());
                    databaseHelper.updateUserPassword(userEmail, newHash);
                }
            }
        } else {
            passwordMatches = password.equals(storedHash);
            if (passwordMatches) {
                String newHash = BCrypt.hashpw(password, BCrypt.gensalt());
                databaseHelper.updateUserPassword(userEmail, newHash);
            }
        }

        if (passwordMatches) {
            String name = databaseHelper.getUserName(userEmail);
            byte[] image = databaseHelper.getUserProfileImage(userEmail);

            SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
            // 👇 store email in lowercase
            prefs.edit()
                    .putString("user_email", userEmail.toLowerCase())
                    .putString("user_name", name)
                    .apply();

            UserSession.getInstance().setUserName(name);
            UserSession.getInstance().setProfileImage(image);

            Intent verifyIntent = new Intent(LoginActivity.this, SmsVerificationActivity.class);
            verifyIntent.putExtra("email", userEmail);
            verifyIntent.putExtra("phone", databaseHelper.getUserPhone(userEmail));
            verifyIntent.putExtra("from", "login");
            startActivity(verifyIntent);
            finish();
        } else {
            passwordLayout.setError("Incorrect password");
        }
    }
}