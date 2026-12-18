package com.Notes;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class SuccessActivity extends AppCompatActivity {

    private TextView tvUserName;
    private ImageView ivProfilePicture;
    private Button btnGoToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_success);

        tvUserName = findViewById(R.id.tvUserName);
        ivProfilePicture = findViewById(R.id.ivProfilePicture);
        btnGoToLogin = findViewById(R.id.btnGoToLogin);

        // Get data from SignupActivity
        String userName = getIntent().getStringExtra("USER_NAME");
        byte[] profileImageBytes = getIntent().getByteArrayExtra("PROFILE_IMAGE");

        // Display the user's name
        if (userName != null) {
            tvUserName.setText(userName);
        }

        // Display the profile picture
        if (profileImageBytes != null) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(profileImageBytes, 0, profileImageBytes.length);
            ivProfilePicture.setImageBitmap(bitmap);
        }

        // Button to go to login screen
        btnGoToLogin.setOnClickListener(v -> {
            Intent intent = new Intent(SuccessActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }
}