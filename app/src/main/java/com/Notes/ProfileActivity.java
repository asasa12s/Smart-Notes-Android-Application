package com.Notes;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class ProfileActivity extends AppCompatActivity {

    private ImageView ivProfile;
    private TextView tvName, tvGender, tvDob, tvEmail, tvPhone, tvCountry, tvPassword;
    private Toolbar toolbar;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        toolbar = findViewById(R.id.toolbarProfile);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setDisplayShowHomeEnabled(true);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Initialize views
        ivProfile = findViewById(R.id.ivProfilePicture);
        tvName = findViewById(R.id.tvName);
        tvGender = findViewById(R.id.tvGender);
        tvDob = findViewById(R.id.tvDob);
        tvEmail = findViewById(R.id.tvEmail);
        tvPhone = findViewById(R.id.tvPhone);
        tvCountry = findViewById(R.id.tvCountry);
        tvPassword = findViewById(R.id.tvPassword);

        // Load user data from SharedPreferences
        SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
        String name = prefs.getString("user_name", "User");
        String email = prefs.getString("user_email", "");
        String gender = prefs.getString("user_gender", "Not set");
        String dob = prefs.getString("user_dob", "Not set");
        String phone = prefs.getString("user_phone", "Not set");
        String country = prefs.getString("user_country", "Not set");

        // Set data
        tvName.setText(name);
        tvGender.setText(gender);
        tvDob.setText(dob);
        tvEmail.setText(email);
        tvPhone.setText(phone);
        tvCountry.setText(country);
        // Password is always masked – we never store plaintext; show placeholder
        tvPassword.setText("********");

        // Load profile picture from UserSession
        byte[] imageBytes = UserSession.getInstance().getProfileImage();
        if (imageBytes != null && imageBytes.length > 0) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
            ivProfile.setImageBitmap(bitmap);
        } else {
            ivProfile.setImageResource(R.drawable.ic_default_avatar);
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
    }
}