package com.Notes;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.MotionEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.mindrot.jbcrypt.BCrypt;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Calendar;
import java.util.regex.Pattern;

public class SignupActivity extends AppCompatActivity {

    private EditText nameInput, emailInput, passwordInput, confirmInput, phoneInput;
    private TextView nameError, emailError, passwordError, confirmError, phoneError, confirmMatchText, tvDob;
    private TextView tvPhotoRequired;
    private ImageView profileImage;
    private Spinner countrySpinner, countryCodeSpinner, monthSpinner, yearSpinner, daySpinner;
    private Button signupButton;
    private TextView loginLink;
    private RadioGroup radioGroupGender;
    private RadioButton radioMale, radioFemale, radioOther;

    private DatabaseHelper databaseHelper;
    private byte[] profileImageBytes = null;
    private String selectedCountryCode = "+86";
    private String selectedGender = "Male";
    private String selectedDay = "1";
    private String selectedMonth = "January";
    private String selectedYear = "2000";
    private boolean isProfileImageUploaded = false;

    private final String[] countries = {
            "China (+86)",
            "India (+91)",
            "United States (+1)",
            "United Kingdom (+44)",
            "Australia (+61)",
            "Germany (+49)",
            "Canada (+1)",
            "France (+33)"
    };
    private final String[] countryCodes = {
            "+86",
            "+91",
            "+1",
            "+44",
            "+61",
            "+49",
            "+1",
            "+33"
    };
    private final String[] months = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

    private static final int CAMERA_REQUEST_CODE = 100;
    private static final int GALLERY_REQUEST_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        databaseHelper = new DatabaseHelper(this);

        // Initialize views
        profileImage = findViewById(R.id.profileImage);
        tvPhotoRequired = findViewById(R.id.tvPhotoRequired);
        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        phoneInput = findViewById(R.id.phoneInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmInput = findViewById(R.id.confirmInput);
        countrySpinner = findViewById(R.id.countrySpinner);
        countryCodeSpinner = findViewById(R.id.countryCodeSpinner);
        signupButton = findViewById(R.id.signupButton);
        loginLink = findViewById(R.id.loginLink);
        tvDob = findViewById(R.id.tvDob);
        daySpinner = findViewById(R.id.daySpinner);
        monthSpinner = findViewById(R.id.monthSpinner);
        yearSpinner = findViewById(R.id.yearSpinner);
        radioGroupGender = findViewById(R.id.radioGroupGender);
        radioMale = findViewById(R.id.radioMale);
        radioFemale = findViewById(R.id.radioFemale);
        radioOther = findViewById(R.id.radioOther);

        nameError = findViewById(R.id.nameError);
        emailError = findViewById(R.id.emailError);
        phoneError = findViewById(R.id.phoneError);
        passwordError = findViewById(R.id.passwordError);
        confirmError = findViewById(R.id.confirmError);
        confirmMatchText = findViewById(R.id.confirmMatchText);

        // Setup spinners
        setupSpinners();

        // Setup default profile image
        setupDefaultProfileImage();

        // Profile image click
        profileImage.setOnClickListener(v -> showImagePickerDialog());

        // Setup Gender Radio Buttons
        setupGenderRadioButtons();

        // Setup Password Eye Icons
        setupPasswordEye();

        // Signup button click
        signupButton.setOnClickListener(v -> attemptSignup());

        // Login link
        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        });

        // Confirm password TextWatcher
        confirmInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                checkPasswordMatch();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        passwordInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                checkPasswordMatch();
                validatePassword();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        // Real‑time validation
        nameInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                validateName();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        emailInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                validateEmail();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        phoneInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                validatePhone();
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void setupDefaultProfileImage() {
        profileImage.setBackgroundResource(R.drawable.profile_border);
        profileImage.setImageResource(R.drawable.ic_default_avatar);
        profileImage.setColorFilter(Color.parseColor("#BDBDBD"));
        profileImage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        profileImage.setTag("default");
    }

    private void setupSpinners() {
        ArrayAdapter<String> countryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, countries);
        countryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        countrySpinner.setAdapter(countryAdapter);

        ArrayAdapter<String> codeAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, countryCodes);
        codeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        countryCodeSpinner.setAdapter(codeAdapter);

        countrySpinner.setSelection(0);
        countryCodeSpinner.setSelection(0);
        selectedCountryCode = countryCodes[0];

        countryCodeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCountryCode = countryCodes[position];
                validatePhone();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        String[] days = new String[31];
        for (int i = 0; i < 31; i++) days[i] = String.valueOf(i + 1);
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, days);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        daySpinner.setAdapter(dayAdapter);

        daySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDay = parent.getItemAtPosition(position).toString();
                updateDobDisplay();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(monthAdapter);

        monthSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMonth = months[position];
                updateDobDisplay();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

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
                updateDobDisplay();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        updateDobDisplay();
    }

    private void updateDobDisplay() {
        tvDob.setText(selectedDay + " " + selectedMonth + " " + selectedYear);
        tvDob.setTextColor(Color.BLACK);
    }

    private void setupGenderRadioButtons() {
        radioGroupGender.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioMale) {
                selectedGender = "Male";
            } else if (checkedId == R.id.radioFemale) {
                selectedGender = "Female";
            } else if (checkedId == R.id.radioOther) {
                selectedGender = "Other";
            }
        });
    }

    private void setupPasswordEye() {
        passwordInput.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (event.getRawX() >= (passwordInput.getRight() - passwordInput.getCompoundDrawables()[2].getBounds().width())) {
                    togglePasswordVisibility(passwordInput);
                    return true;
                }
            }
            return false;
        });

        confirmInput.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (event.getRawX() >= (confirmInput.getRight() - confirmInput.getCompoundDrawables()[2].getBounds().width())) {
                    togglePasswordVisibility(confirmInput);
                    return true;
                }
            }
            return false;
        });
    }

    private void togglePasswordVisibility(EditText editText) {
        if (editText.getTransformationMethod() instanceof PasswordTransformationMethod) {
            editText.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            editText.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_eye_open, 0);
        } else {
            editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
            editText.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_eye, 0);
        }
        editText.setSelection(editText.getText().length());
    }

    // ========== REAL‑TIME VALIDATION METHODS (fixed – no "required" errors on empty) ==========

    private void validateName() {
        String name = nameInput.getText().toString().trim();
        if (TextUtils.isEmpty(name)) {
            nameError.setText(""); // No error on empty – will be checked on submit
            return;
        }
        if (name.length() < 3) {
            nameError.setText("Minimum 3 characters");
        } else if (!Pattern.compile("^[a-zA-Z\\s]+$").matcher(name).matches()) {
            nameError.setText("Only letters and spaces allowed");
        } else {
            nameError.setText("");
        }
    }

    private void validateEmail() {
        String email = emailInput.getText().toString().trim();
        if (TextUtils.isEmpty(email)) {
            emailError.setText(""); // No error on empty – will be checked on submit
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailError.setText("Enter valid email");
        } else if (databaseHelper.isEmailExists(email)) {
            emailError.setText("Email already registered!");
        } else {
            emailError.setText("");
        }
    }

    private void validatePhone() {
        String phoneRaw = phoneInput.getText().toString().trim();
        if (TextUtils.isEmpty(phoneRaw)) {
            phoneError.setText(""); // No error on empty – will be checked on submit
            return;
        }
        int minLen = getMinPhoneLength(selectedCountryCode);
        int maxLen = getMaxPhoneLength(selectedCountryCode);
        String fullPhone = selectedCountryCode + phoneRaw;
        if (phoneRaw.length() < minLen || phoneRaw.length() > maxLen) {
            phoneError.setText("Enter valid phone number (" + minLen + "-" + maxLen + " digits)");
        } else if (databaseHelper.isPhoneExists(fullPhone)) {
            phoneError.setText("Phone already registered!");
        } else {
            phoneError.setText("");
        }
    }

    private void validatePassword() {
        String password = passwordInput.getText().toString().trim();
        if (TextUtils.isEmpty(password)) {
            passwordError.setText(""); // No error on empty – will be checked on submit
            return;
        }
        if (password.length() < 8) {
            passwordError.setText("Min 8 characters");
        } else if (!Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).+$").matcher(password).matches()) {
            passwordError.setText("Must contain letters & numbers");
        } else {
            passwordError.setText("");
        }
    }

    private void checkPasswordMatch() {
        String password = passwordInput.getText().toString().trim();
        String confirm = confirmInput.getText().toString().trim();

        if (!TextUtils.isEmpty(confirm)) {
            if (password.equals(confirm)) {
                confirmMatchText.setText("Passwords match");
                confirmMatchText.setTextColor(Color.parseColor("#4CAF50"));
            } else {
                confirmMatchText.setText("Passwords do not match");
                confirmMatchText.setTextColor(Color.RED);
            }
        } else {
            confirmMatchText.setText("");
        }
    }

    private int getMinPhoneLength(String countryCode) {
        switch (countryCode) {
            case "+91": return 10;
            case "+1": return 10;
            case "+86": return 11;
            case "+44": return 10;
            case "+61": return 9;
            case "+49": return 10;
            default: return 7;
        }
    }

    private int getMaxPhoneLength(String countryCode) {
        switch (countryCode) {
            case "+91": return 10;
            case "+1": return 10;
            case "+86": return 11;
            default: return 15;
        }
    }

    private boolean isValidImageFormat(Uri uri) {
        String mimeType = getContentResolver().getType(uri);
        return mimeType != null && (mimeType.equals("image/jpeg") || mimeType.equals("image/png"));
    }

    private void attemptSignup() {
        clearErrors();

        String name = nameInput.getText().toString().trim();
        // Convert email to lowercase for consistent storage
        String email = emailInput.getText().toString().trim().toLowerCase();
        String password = passwordInput.getText().toString().trim();
        String confirm = confirmInput.getText().toString().trim();
        String phoneRaw = phoneInput.getText().toString().trim();

        boolean isValid = true;

        // 1. Name validation
        if (TextUtils.isEmpty(name)) {
            nameError.setText("Name required");
            isValid = false;
        } else if (name.length() < 3) {
            nameError.setText("Minimum 3 characters");
            isValid = false;
        } else if (!Pattern.compile("^[a-zA-Z\\s]+$").matcher(name).matches()) {
            nameError.setText("Only letters and spaces allowed");
            isValid = false;
        }

        // 2. Email validation
        if (TextUtils.isEmpty(email)) {
            emailError.setText("Email required");
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailError.setText("Enter valid email");
            isValid = false;
        } else if (databaseHelper.isEmailExists(email)) {
            emailError.setText("Email already registered!");
            isValid = false;
        }

        // 3. Phone validation
        if (TextUtils.isEmpty(phoneRaw)) {
            phoneError.setText("Phone required");
            isValid = false;
        } else {
            int minLen = getMinPhoneLength(selectedCountryCode);
            int maxLen = getMaxPhoneLength(selectedCountryCode);
            String fullPhone = selectedCountryCode + phoneRaw;
            if (phoneRaw.length() < minLen || phoneRaw.length() > maxLen) {
                phoneError.setText("Enter valid phone number (" + minLen + "-" + maxLen + " digits)");
                isValid = false;
            } else if (databaseHelper.isPhoneExists(fullPhone)) {
                phoneError.setText("Phone already registered!");
                isValid = false;
            }
        }

        // 4. Password validation
        if (TextUtils.isEmpty(password)) {
            passwordError.setText("Password required");
            isValid = false;
        } else if (password.length() < 8) {
            passwordError.setText("Min 8 characters");
            isValid = false;
        } else if (!Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).+$").matcher(password).matches()) {
            passwordError.setText("Must contain letters & numbers");
            isValid = false;
        }

        // 5. Confirm password
        if (TextUtils.isEmpty(confirm)) {
            confirmError.setText("Confirm password");
            isValid = false;
        } else if (!password.equals(confirm)) {
            confirmError.setText("Passwords don't match");
            isValid = false;
        }

        // 6. Profile picture
        if (!isProfileImageUploaded) {
            tvPhotoRequired.setVisibility(View.VISIBLE);
            tvPhotoRequired.setText("Please upload a profile picture!");
            profileImage.setColorFilter(Color.RED);
            Toast.makeText(this, "Please upload a profile picture!", Toast.LENGTH_LONG).show();
            return;
        } else {
            tvPhotoRequired.setVisibility(View.GONE);
            profileImage.setColorFilter(null);
            // ====== IMAGE SIZE CHECK – 500 MB max ======
            if (profileImageBytes != null && profileImageBytes.length > 500 * 1024 * 1024) {
                Toast.makeText(this, "Image too large! Max 500MB", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        if (!isValid) return;

        String fullPhone = selectedCountryCode + phoneRaw;
        String selectedCountry = countrySpinner.getSelectedItem().toString();

        // ✅ Define dob before using it
        String dob = selectedDay + "/" + selectedMonth + "/" + selectedYear;

        // 7. Hash password
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

        boolean success = databaseHelper.registerUser(
                name,
                email,
                fullPhone,
                selectedGender,
                selectedCountry,
                dob,
                hashedPassword,
                profileImageBytes
        );

        if (success) {
            SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
            prefs.edit()
                    .putString("user_name", name)
                    .putString("user_email", email)
                    .putString("user_gender", selectedGender)
                    .putString("user_dob", selectedDay + "/" + selectedMonth + "/" + selectedYear)
                    .putString("user_phone", fullPhone)
                    .putString("user_country", selectedCountry)
                    .apply();

            UserSession.getInstance().setUserName(name);
            UserSession.getInstance().setProfileImage(profileImageBytes);

            Toast.makeText(this, "Signup successful! Please login.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Registration failed!", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearErrors() {
        nameError.setText("");
        emailError.setText("");
        passwordError.setText("");
        confirmError.setText("");
        phoneError.setText("");
        confirmMatchText.setText("");
        tvPhotoRequired.setVisibility(View.GONE);
        profileImage.setColorFilter(null);
    }

    private void showImagePickerDialog() {
        String[] options = {"📷 Take Photo", "🖼️ Choose from Gallery"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Profile Picture");
        builder.setItems(options, (dialog, which) -> {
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
        });
        builder.show();
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        startActivityForResult(intent, CAMERA_REQUEST_CODE);
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, GALLERY_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            Bundle extras = data.getExtras();
            Bitmap bitmap = (Bitmap) extras.get("data");
            if (bitmap != null) {
                setProfileImage(bitmap);
            }
        } else if (requestCode == GALLERY_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null && !isValidImageFormat(imageUri)) {
                Toast.makeText(this, "Only JPG and PNG images allowed", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                setProfileImage(bitmap);
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void setProfileImage(Bitmap bitmap) {
        profileImage.setImageDrawable(null);
        profileImage.setBackground(null);
        profileImage.setColorFilter(null);

        Bitmap circularBitmap = cropToCircle(bitmap);
        profileImage.setImageBitmap(circularBitmap);
        profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        profileImage.setBackgroundResource(R.drawable.profile_border);

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        circularBitmap.compress(Bitmap.CompressFormat.PNG, 70, stream);
        byte[] bytes = stream.toByteArray();

        // Allow up to 500 MB
        if (bytes.length > 500 * 1024 * 1024) {
            Toast.makeText(this, "Image too large! Max 500MB", Toast.LENGTH_SHORT).show();
            return;
        }

        profileImageBytes = bytes;
        isProfileImageUploaded = true;
        tvPhotoRequired.setVisibility(View.GONE);
        profileImage.setColorFilter(null);

        Toast.makeText(this, "Image selected!", Toast.LENGTH_SHORT).show();
    }

    private Bitmap cropToCircle(Bitmap bitmap) {
        int size = Math.min(bitmap.getWidth(), bitmap.getHeight());
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(output);

        android.graphics.Paint paint = new android.graphics.Paint();
        paint.setAntiAlias(true);

        android.graphics.Rect rect = new android.graphics.Rect(0, 0, size, size);
        android.graphics.RectF rectF = new android.graphics.RectF(rect);

        canvas.drawARGB(0, 0, 0, 0);
        canvas.drawOval(rectF, paint);

        paint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(bitmap, rect, rect, paint);

        return output;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }
}