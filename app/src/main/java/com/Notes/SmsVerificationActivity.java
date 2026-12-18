package com.Notes;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.Random;

public class SmsVerificationActivity extends AppCompatActivity {

    private TextView tvPhoneDisplay, tvError, tvResend;
    private EditText etVerificationCode;
    private MaterialButton btnVerify;

    private DatabaseHelper databaseHelper;
    private String userEmail;
    private String userPhone;
    private long userId;
    private String generatedCode;
    private String fromPage; // "signup" or "login"
    private Snackbar codeSnackbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms_verification);

        // Get data from Intent
        userEmail = getIntent().getStringExtra("email");
        userPhone = getIntent().getStringExtra("phone");
        fromPage = getIntent().getStringExtra("from");

        if (TextUtils.isEmpty(userEmail) || TextUtils.isEmpty(userPhone)) {
            Toast.makeText(this, "Error: Missing user data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        // Get user ID
        userId = databaseHelper.getUserId(userEmail);
        if (userId == -1) {
            Toast.makeText(this, "User not found. Please sign up again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        generateAndSendCode();
    }

    private void initViews() {
        tvPhoneDisplay = findViewById(R.id.tvPhoneDisplay);
        tvError = findViewById(R.id.tvError);
        tvResend = findViewById(R.id.tvResend);
        etVerificationCode = findViewById(R.id.etVerificationCode);
        btnVerify = findViewById(R.id.btnVerify);

        tvPhoneDisplay.setText(userPhone);

        btnVerify.setOnClickListener(v -> verifyCode());

        tvResend.setOnClickListener(v -> {
            if (codeSnackbar != null && codeSnackbar.isShown()) {
                codeSnackbar.dismiss();
            }
            generateAndSendCode();
            Toast.makeText(this, "New code sent!", Toast.LENGTH_SHORT).show();
        });
    }

    private void generateAndSendCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000);
        generatedCode = String.valueOf(code);

        long result = databaseHelper.insertVerificationCode(userId, userPhone, generatedCode);
        if (result == -1) {
            Toast.makeText(this, "Failed to generate code. Please try again.", Toast.LENGTH_SHORT).show();
            return;
        }

        tvError.setVisibility(View.GONE);
        etVerificationCode.setText("");

        // Show code in Snackbar
        String message = "Your verification code: " + generatedCode;
        codeSnackbar = Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_INDEFINITE)
                .setAction("Got it", v -> codeSnackbar.dismiss())
                .setActionTextColor(getResources().getColor(android.R.color.white));
        codeSnackbar.show();
    }

    private void verifyCode() {
        String enteredCode = etVerificationCode.getText().toString().trim();

        if (TextUtils.isEmpty(enteredCode)) {
            tvError.setVisibility(View.VISIBLE);
            tvError.setText("Please enter the verification code.");
            return;
        }

        if (enteredCode.length() != 6) {
            tvError.setVisibility(View.VISIBLE);
            tvError.setText("Code must be 6 digits.");
            return;
        }

        if (codeSnackbar != null && codeSnackbar.isShown()) {
            codeSnackbar.dismiss();
        }

        boolean isValid = databaseHelper.verifySmsCode(userPhone, enteredCode);

        if (isValid) {
            tvError.setVisibility(View.GONE);
            Toast.makeText(this, "Phone verified successfully!", Toast.LENGTH_LONG).show();

            if ("login".equals(fromPage)) {
                // From login – go to MainActivity
                String userName = databaseHelper.getUserName(userEmail);
                byte[] profileImage = databaseHelper.getUserProfileImage(userEmail);

                UserSession.getInstance().setUserName(userName);
                UserSession.getInstance().setProfileImage(profileImage);

                SharedPreferences sharedPreferences = getSharedPreferences("NotesApp", MODE_PRIVATE);
                sharedPreferences.edit()
                        .putString("user_email", userEmail)
                        .putString("user_name", userName)
                        .apply();

                Intent intent = new Intent(SmsVerificationActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            } else {
                // From signup – go to Login
                Intent intent = new Intent(SmsVerificationActivity.this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            }
            finish();
        } else {
            tvError.setVisibility(View.VISIBLE);
            tvError.setText("Invalid or expired code. Please try again.");
            etVerificationCode.setText("");
        }
    }
}