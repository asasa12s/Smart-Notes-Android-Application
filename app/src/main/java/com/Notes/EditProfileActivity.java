package com.Notes;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.ByteArrayOutputStream;
import java.util.Calendar;

public class EditProfileActivity extends AppCompatActivity {

    // ===== VIEWS =====
    private ImageView profileImage;
    private ImageView cameraOverlay;
    private TextInputEditText nameInput, phoneInput, emailInput;
    private TextInputEditText currentPasswordInput, newPasswordInput, confirmPasswordInput;
    private TextView passwordMatchText;
    private Spinner daySpinner, monthSpinner, yearSpinner, countrySpinner;
    private TextView countryCodeText;
    private RadioGroup genderRadioGroup;
    private RadioButton radioMale, radioFemale, radioOther;

    private byte[] profileImageBytes;
    private String userEmail;
    private String currentCountryCode = "+86"; // Default changed to China
    private String selectedDay = "1";
    private String selectedMonth = "January";
    private String selectedYear = "2000";
    private String selectedCountry = "China (+86)";

    private DatabaseHelper databaseHelper;

    // ===== FIX: Match EXACTLY with SignupActivity =====
    private String[] countries = {
            "China (+86)",
            "India (+91)",
            "United States (+1)",
            "United Kingdom (+44)",
            "Australia (+61)",
            "Germany (+49)",
            "Canada (+1)",
            "France (+33)"
    };

    private String[] countryCodes = {
            "+86",
            "+91",
            "+1",
            "+44",
            "+61",
            "+49",
            "+1",
            "+33"
    };

    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int GALLERY_REQUEST_CODE = 101;

    // Store country spinner listener to re-attach after setting selection
    private AdapterView.OnItemSelectedListener countrySelectionListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        databaseHelper = new DatabaseHelper(this);
        userEmail = getSharedPreferences("NotesApp", MODE_PRIVATE).getString("user_email", "");

        if (userEmail.isEmpty()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        Toolbar toolbar = findViewById(R.id.toolbarEditProfile);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setTitle("Edit Profile");
        }

        // Init views
        profileImage = findViewById(R.id.profileImage);
        cameraOverlay = findViewById(R.id.cameraOverlay);
        nameInput = findViewById(R.id.nameInput);
        phoneInput = findViewById(R.id.phoneInput);
        emailInput = findViewById(R.id.emailInput);
        countryCodeText = findViewById(R.id.countryCodeText);
        countrySpinner = findViewById(R.id.countrySpinner);
        genderRadioGroup = findViewById(R.id.genderRadioGroup);
        radioMale = findViewById(R.id.radioMale);
        radioFemale = findViewById(R.id.radioFemale);
        radioOther = findViewById(R.id.radioOther);
        daySpinner = findViewById(R.id.daySpinner);
        monthSpinner = findViewById(R.id.monthSpinner);
        yearSpinner = findViewById(R.id.yearSpinner);
        currentPasswordInput = findViewById(R.id.currentPasswordInput);
        newPasswordInput = findViewById(R.id.newPasswordInput);
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        passwordMatchText = findViewById(R.id.passwordMatchText);
        MaterialButton saveButton = findViewById(R.id.saveButton);

        // Setup spinners
        setupSpinners();

        // Click listeners for profile image and camera overlay
        View.OnClickListener imagePickerListener = v -> showImagePickerDialog();
        profileImage.setOnClickListener(imagePickerListener);
        cameraOverlay.setOnClickListener(imagePickerListener);

        // Save button
        saveButton.setOnClickListener(v -> updateProfile());

        // Password match listener
        android.text.TextWatcher passwordWatcher = new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                checkPasswordMatch();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        };
        newPasswordInput.addTextChangedListener(passwordWatcher);
        confirmPasswordInput.addTextChangedListener(passwordWatcher);

        // Load user data
        loadUserData();
    }

    private void setupSpinners() {
        // Country
        ArrayAdapter<String> countryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, countries);
        countryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        countrySpinner.setAdapter(countryAdapter);

        // Define country listener once so we can re-attach it
        countrySelectionListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCountry = countries[position];
                currentCountryCode = countryCodes[position];
                countryCodeText.setText(currentCountryCode);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        countrySpinner.setOnItemSelectedListener(countrySelectionListener);

        // Day
        String[] days = new String[31];
        for (int i = 0; i < 31; i++) {
            days[i] = String.valueOf(i + 1);
        }
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, days);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        daySpinner.setAdapter(dayAdapter);
        daySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDay = parent.getItemAtPosition(position).toString();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Month
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(monthAdapter);
        monthSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = parent.getItemAtPosition(position).toString();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Year
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        String[] years = new String[currentYear - 1900 + 1];
        for (int i = 0; i < years.length; i++) {
            years[i] = String.valueOf(currentYear - i);
        }
        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, years);
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        yearSpinner.setAdapter(yearAdapter);
        yearSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedYear = parent.getItemAtPosition(position).toString();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void checkPasswordMatch() {
        String newPass = newPasswordInput.getText().toString().trim();
        String confirm = confirmPasswordInput.getText().toString().trim();
        if (!TextUtils.isEmpty(newPass) && !TextUtils.isEmpty(confirm)) {
            if (newPass.equals(confirm)) {
                passwordMatchText.setText("✓ Passwords match");
                passwordMatchText.setTextColor(Color.parseColor("#4CAF50"));
            } else {
                passwordMatchText.setText("✗ Passwords do not match");
                passwordMatchText.setTextColor(Color.RED);
            }
        } else {
            passwordMatchText.setText("");
        }
    }

    private void loadUserData() {
        Cursor cursor = databaseHelper.getUserData(userEmail);
        if (cursor != null && cursor.moveToFirst()) {
            try {
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                String phone = cursor.getString(cursor.getColumnIndexOrThrow("phone"));
                String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
                String gender = cursor.getString(cursor.getColumnIndexOrThrow("gender"));
                String country = cursor.getString(cursor.getColumnIndexOrThrow("country"));
                String dob = cursor.getString(cursor.getColumnIndexOrThrow("dob"));
                byte[] image = cursor.getBlob(cursor.getColumnIndexOrThrow("profile_image"));

                nameInput.setText(name);
                emailInput.setText(email);

                // ===== FIX 1: Load country FIRST =====
                if (country != null && !country.isEmpty()) {
                    boolean countryMatched = false;
                    for (int i = 0; i < countries.length; i++) {
                        if (countries[i].equals(country)) {
                            // Temporarily remove listener to prevent it from overriding code
                            countrySpinner.setOnItemSelectedListener(null);
                            countrySpinner.setSelection(i);
                            countrySpinner.setOnItemSelectedListener(countrySelectionListener);
                            selectedCountry = countries[i];
                            countryMatched = true;
                            break;
                        }
                    }
                    // If country not found in list, default to first (China)
                    if (!countryMatched) {
                        countrySpinner.setOnItemSelectedListener(null);
                        countrySpinner.setSelection(0);
                        countrySpinner.setOnItemSelectedListener(countrySelectionListener);
                        selectedCountry = countries[0];
                    }
                }

                // ===== FIX 2: Clean phone number before checking country code =====
                if (phone != null && !phone.isEmpty()) {
                    String cleanPhone = phone.replaceAll("[\\s\\-()]", "");
                    boolean codeMatched = false;
                    for (int i = 0; i < countryCodes.length; i++) {
                        if (cleanPhone.startsWith(countryCodes[i])) {
                            currentCountryCode = countryCodes[i];
                            countryCodeText.setText(currentCountryCode);
                            phoneInput.setText(cleanPhone.substring(countryCodes[i].length()));
                            codeMatched = true;
                            break;
                        }
                    }
                    if (!codeMatched) {
                        // If no country code matches, just show the raw phone
                        phoneInput.setText(cleanPhone);
                        // Set default country code
                        currentCountryCode = countryCodes[0];
                        countryCodeText.setText(currentCountryCode);
                    }
                }

                // ----- GENDER -----
                if (gender != null) {
                    if (gender.equalsIgnoreCase("male")) {
                        radioMale.setChecked(true);
                    } else if (gender.equalsIgnoreCase("female")) {
                        radioFemale.setChecked(true);
                    } else {
                        radioOther.setChecked(true);
                    }
                }

                // ----- DOB -----
                if (dob != null && !dob.isEmpty()) {
                    String[] parts = dob.split("/");
                    if (parts.length == 3) {
                        String day = parts[0].trim();
                        String monthName = parts[1].trim();
                        String year = parts[2].trim();

                        for (int i = 0; i < daySpinner.getAdapter().getCount(); i++) {
                            if (daySpinner.getItemAtPosition(i).toString().equals(day)) {
                                daySpinner.setSelection(i);
                                selectedDay = day;
                                break;
                            }
                        }

                        String[] months = {"January", "February", "March", "April", "May", "June",
                                "July", "August", "September", "October", "November", "December"};
                        for (int i = 0; i < months.length; i++) {
                            if (months[i].equalsIgnoreCase(monthName)) {
                                monthSpinner.setSelection(i);
                                selectedMonth = months[i];
                                break;
                            }
                        }

                        for (int i = 0; i < yearSpinner.getAdapter().getCount(); i++) {
                            if (yearSpinner.getItemAtPosition(i).toString().equals(year)) {
                                yearSpinner.setSelection(i);
                                selectedYear = year;
                                break;
                            }
                        }
                    }
                }

                // ----- PROFILE IMAGE -----
                if (image != null && image.length > 0) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(image, 0, image.length);
                    profileImage.setImageBitmap(bitmap);
                    profileImage.setColorFilter(null);
                    profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    profileImageBytes = image;
                }

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Error loading profile", Toast.LENGTH_SHORT).show();
            }
            cursor.close();
        }
    }

    private void updateProfile() {
        String name = nameInput.getText().toString().trim();
        String phoneRaw = phoneInput.getText().toString().trim();
        String fullPhone = currentCountryCode + phoneRaw;

        int selectedId = genderRadioGroup.getCheckedRadioButtonId();
        String gender = "Male";
        if (selectedId == radioFemale.getId()) {
            gender = "Female";
        } else if (selectedId == radioOther.getId()) {
            gender = "Other";
        }

        String dob = selectedDay + "/" + selectedMonth + "/" + selectedYear;

        if (TextUtils.isEmpty(name)) {
            nameInput.setError("Name required");
            return;
        }
        if (TextUtils.isEmpty(phoneRaw)) {
            phoneInput.setError("Phone required");
            return;
        }
        if (phoneRaw.length() < 4) {
            phoneInput.setError("Enter valid phone number");
            return;
        }

        // Image size check (5MB max for profile picture)
        if (profileImageBytes != null && profileImageBytes.length > 5 * 1024 * 1024) {
            Toast.makeText(this, "Image too large! Max 5MB", Toast.LENGTH_SHORT).show();
            return;
        }

        // Password change
        String currentPass = currentPasswordInput.getText().toString().trim();
        String newPass = newPasswordInput.getText().toString().trim();
        String confirmPass = confirmPasswordInput.getText().toString().trim();

        boolean updatePassword = false;
        if (!TextUtils.isEmpty(currentPass) || !TextUtils.isEmpty(newPass) || !TextUtils.isEmpty(confirmPass)) {
            if (TextUtils.isEmpty(currentPass)) {
                currentPasswordInput.setError("Current password required");
                return;
            }
            if (TextUtils.isEmpty(newPass)) {
                newPasswordInput.setError("New password required");
                return;
            }
            if (TextUtils.isEmpty(confirmPass)) {
                confirmPasswordInput.setError("Confirm password required");
                return;
            }
            if (!newPass.equals(confirmPass)) {
                confirmPasswordInput.setError("Passwords do not match");
                return;
            }
            if (newPass.length() < 6) {
                newPasswordInput.setError("Min 6 characters");
                return;
            }
            if (!databaseHelper.checkLogin(userEmail, currentPass)) {
                currentPasswordInput.setError("Incorrect password");
                return;
            }
            updatePassword = true;
        }

        boolean success = databaseHelper.updateUserProfileWithDob(
                userEmail, name, fullPhone, gender, selectedCountry, dob, profileImageBytes);

        if (success) {
            if (updatePassword) {
                databaseHelper.updateUserPassword(userEmail, newPass);
            }

            SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
            prefs.edit()
                    .putString("user_name", name)
                    .putString("user_gender", gender)
                    .putString("user_dob", dob)
                    .putString("user_phone", fullPhone)
                    .putString("user_country", selectedCountry)
                    .apply();

            // Update UserSession
            UserSession.getInstance().setUserName(name);
            if (profileImageBytes != null) {
                UserSession.getInstance().setProfileImage(profileImageBytes);
            }

            Toast.makeText(this, "Profile updated!", Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, "Update failed", Toast.LENGTH_SHORT).show();
        }
    }

    // ===== IMAGE PICKER =====
    private void showImagePickerDialog() {
        String[] options = {"📷 Take Photo", "🖼️ Choose from Gallery"};
        new AlertDialog.Builder(this)
                .setTitle("Select Profile Picture")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
                                    != PackageManager.PERMISSION_GRANTED) {
                                ActivityCompat.requestPermissions(this,
                                        new String[]{android.Manifest.permission.CAMERA},
                                        CAMERA_REQUEST_CODE);
                            } else {
                                openCamera();
                            }
                        } else {
                            openCamera();
                        }
                    } else {
                        openGallery();
                    }
                })
                .show();
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(intent, CAMERA_REQUEST_CODE);
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, GALLERY_REQUEST_CODE);
    }

    // ===== FIX 3: Improved onActivityResult =====
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Bitmap bitmap = null;

            if (requestCode == CAMERA_REQUEST_CODE) {
                Bundle extras = data.getExtras();
                if (extras != null) {
                    bitmap = (Bitmap) extras.get("data");
                }
                // If extras is null (some devices), fallback to URI
                if (bitmap == null && data.getData() != null) {
                    try {
                        bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), data.getData());
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            } else if (requestCode == GALLERY_REQUEST_CODE) {
                Uri uri = data.getData();
                if (uri != null) {
                    try {
                        bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }

            if (bitmap != null) {
                // Scale down to max 512px to save memory
                int maxSize = 512;
                if (bitmap.getWidth() > maxSize || bitmap.getHeight() > maxSize) {
                    float scale = Math.min((float) maxSize / bitmap.getWidth(),
                            (float) maxSize / bitmap.getHeight());
                    Matrix matrix = new Matrix();
                    matrix.postScale(scale, scale);
                    bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                }

                profileImage.setImageBitmap(bitmap);
                profileImage.setColorFilter(null);
                profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);

                // Compress as JPEG (smaller than PNG) with 80% quality
                ByteArrayOutputStream stream = new ByteArrayOutputStream();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
                profileImageBytes = stream.toByteArray();

                // Limit to 5MB (reasonable for profile pictures)
                if (profileImageBytes.length > 5 * 1024 * 1024) {
                    Toast.makeText(this, "Image too large! Max 5MB", Toast.LENGTH_SHORT).show();
                    profileImageBytes = null;
                    setupDefaultProfileImage();
                } else {
                    Toast.makeText(this, "Image selected!", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void setupDefaultProfileImage() {
        profileImage.setBackgroundResource(R.drawable.profile_border);
        profileImage.setImageResource(R.drawable.ic_default_avatar);
        profileImage.setColorFilter(Color.parseColor("#BDBDBD"));
        profileImage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
        }
    }
}