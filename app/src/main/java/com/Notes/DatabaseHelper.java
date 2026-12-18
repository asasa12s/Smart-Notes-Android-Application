package com.Notes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "NotesApp.db";
    private static final int DATABASE_VERSION = 11;

    // Users Table
    private static final String TABLE_USERS = "users";
    private static final String COL_USER_ID = "id";
    private static final String COL_USER_NAME = "name";
    private static final String COL_USER_EMAIL = "email";
    private static final String COL_USER_PASSWORD = "password";
    private static final String COL_USER_PHONE = "phone";
    private static final String COL_USER_GENDER = "gender";
    private static final String COL_USER_COUNTRY = "country";
    private static final String COL_USER_DOB = "dob";
    private static final String COL_USER_PROFILE_IMAGE = "profile_image";
    private static final String COL_USER_VERIFICATION_STATUS = "verification_status";
    private static final String COL_USER_REGISTRATION_TIMESTAMP = "registration_timestamp";

    // Notes Table
    private static final String TABLE_NOTES = "notes";
    private static final String COL_NOTE_ID = "id";
    private static final String COL_NOTE_TITLE = "title";
    private static final String COL_NOTE_CONTENT = "content";
    private static final String COL_NOTE_USER_EMAIL = "user_email";
    private static final String COL_NOTE_DATE = "date";
    private static final String COL_NOTE_TIME = "time";
    private static final String COL_NOTE_PINNED = "pinned";
    private static final String COL_NOTE_STATUS = "status";
    private static final String COL_NOTE_FOLDER = "folder";
    private static final String COL_NOTE_CREATED_AT = "created_at";
    private static final String COL_NOTE_UPDATED_AT = "updated_at";
    private static final String COL_NOTE_IS_TRASH = "is_trash";

    // Folders Table
    private static final String TABLE_FOLDERS = "folders";
    private static final String COL_FOLDER_ID = "id";
    private static final String COL_FOLDER_NAME = "folder_name";
    private static final String COL_FOLDER_USER_EMAIL = "user_email";

    // SMS Verification Log Table
    private static final String TABLE_SMS_VERIFICATION = "sms_verification_log";
    private static final String COL_SMS_ID = "id";
    private static final String COL_SMS_USER_ID = "user_id";
    private static final String COL_SMS_PHONE = "phone_number";
    private static final String COL_SMS_CODE = "verification_code";
    private static final String COL_SMS_EXPIRY = "code_expiry";
    private static final String COL_SMS_STATUS = "verification_status";
    private static final String COL_SMS_TIMESTAMP = "request_timestamp";

    // Phone Call Records Table (mandatory)
    private static final String TABLE_CALL_LOG = "phone_call_records";
    private static final String COL_CALL_ID = "id";
    private static final String COL_CALL_USER_ID = "user_id";
    private static final String COL_CALL_RECIPIENT = "recipient_number";
    private static final String COL_CALL_COUNTRY = "call_country_code";
    private static final String COL_CALL_TIMESTAMP = "call_timestamp";
    private static final String COL_CALL_DURATION = "call_duration";
    private static final String COL_CALL_STATUS = "call_status";

    // Extra table for call logs used by MainActivity
    private static final String TABLE_CALL_LOGS = "call_logs";
    private static final String COL_LOG_ID = "id";
    private static final String COL_LOG_USER_EMAIL = "user_email";
    private static final String COL_LOG_RECIPIENT = "recipient_number";
    private static final String COL_LOG_CONTACT_NAME = "contact_name";
    private static final String COL_LOG_DURATION = "call_duration";
    private static final String COL_LOG_STATUS = "call_status";
    private static final String COL_LOG_TIMESTAMP = "call_timestamp";

    // Chat Messages Table (Live Chat)
    private static final String TABLE_CHAT_MESSAGES = "chat_messages";
    private static final String COL_CHAT_ID = "id";
    private static final String COL_CHAT_USER_EMAIL = "user_email";
    private static final String COL_CHAT_MESSAGE = "message";
    private static final String COL_CHAT_IS_FROM_USER = "is_from_user";
    private static final String COL_CHAT_TIMESTAMP = "timestamp";
    private static final String COL_CHAT_IS_READ = "is_read";

    // AI Chat Messages Table
    private static final String TABLE_AI_CHAT = "ai_chat_messages";
    private static final String COL_AI_CHAT_ID = "id";
    private static final String COL_AI_CHAT_USER_EMAIL = "user_email";
    private static final String COL_AI_CHAT_MESSAGE = "message";
    private static final String COL_AI_CHAT_IS_FROM_USER = "is_from_user";
    private static final String COL_AI_CHAT_TIMESTAMP = "timestamp";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            db.execSQL("PRAGMA foreign_keys = ON;");
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Users Table
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " (" +
                COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_USER_NAME + " TEXT, " +
                COL_USER_EMAIL + " TEXT UNIQUE, " +
                COL_USER_PASSWORD + " TEXT, " +
                COL_USER_PHONE + " TEXT, " +
                COL_USER_GENDER + " TEXT, " +
                COL_USER_COUNTRY + " TEXT, " +
                COL_USER_DOB + " TEXT, " +
                COL_USER_PROFILE_IMAGE + " BLOB, " +
                COL_USER_VERIFICATION_STATUS + " INTEGER DEFAULT 0, " +
                COL_USER_REGISTRATION_TIMESTAMP + " INTEGER" +
                ")";
        db.execSQL(createUsersTable);

        // Notes Table
        String createNotesTable = "CREATE TABLE " + TABLE_NOTES + " (" +
                COL_NOTE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_NOTE_TITLE + " TEXT, " +
                COL_NOTE_CONTENT + " TEXT, " +
                COL_NOTE_USER_EMAIL + " TEXT, " +
                COL_NOTE_DATE + " TEXT, " +
                COL_NOTE_TIME + " TEXT, " +
                COL_NOTE_PINNED + " INTEGER DEFAULT 0, " +
                COL_NOTE_STATUS + " TEXT DEFAULT 'all', " +
                COL_NOTE_FOLDER + " TEXT DEFAULT 'All Notes', " +
                COL_NOTE_CREATED_AT + " INTEGER, " +
                COL_NOTE_UPDATED_AT + " INTEGER, " +
                COL_NOTE_IS_TRASH + " INTEGER DEFAULT 0)";
        db.execSQL(createNotesTable);

        // Folders Table
        String createFoldersTable = "CREATE TABLE " + TABLE_FOLDERS + " (" +
                COL_FOLDER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_FOLDER_NAME + " TEXT, " +
                COL_FOLDER_USER_EMAIL + " TEXT)";
        db.execSQL(createFoldersTable);

        // SMS Verification Log Table
        String createSmsVerificationTable = "CREATE TABLE " + TABLE_SMS_VERIFICATION + " (" +
                COL_SMS_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_SMS_USER_ID + " INTEGER, " +
                COL_SMS_PHONE + " TEXT, " +
                COL_SMS_CODE + " TEXT, " +
                COL_SMS_EXPIRY + " INTEGER, " +
                COL_SMS_STATUS + " TEXT, " +
                COL_SMS_TIMESTAMP + " INTEGER, " +
                "FOREIGN KEY(" + COL_SMS_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ")" +
                ")";
        db.execSQL(createSmsVerificationTable);

        // Phone Call Records Table
        String createCallLogTable = "CREATE TABLE " + TABLE_CALL_LOG + " (" +
                COL_CALL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CALL_USER_ID + " INTEGER, " +
                COL_CALL_RECIPIENT + " TEXT, " +
                COL_CALL_COUNTRY + " TEXT, " +
                COL_CALL_TIMESTAMP + " INTEGER, " +
                COL_CALL_DURATION + " INTEGER, " +
                COL_CALL_STATUS + " TEXT, " +
                "FOREIGN KEY(" + COL_CALL_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ")" +
                ")";
        db.execSQL(createCallLogTable);

        // Extra call_logs table
        String createCallLogsTable = "CREATE TABLE " + TABLE_CALL_LOGS + " (" +
                COL_LOG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_LOG_USER_EMAIL + " TEXT, " +
                COL_LOG_RECIPIENT + " TEXT, " +
                COL_LOG_CONTACT_NAME + " TEXT, " +
                COL_LOG_DURATION + " INTEGER, " +
                COL_LOG_STATUS + " TEXT, " +
                COL_LOG_TIMESTAMP + " INTEGER" +
                ")";
        db.execSQL(createCallLogsTable);

        // Chat Messages Table (Live Chat)
        String createChatTable = "CREATE TABLE " + TABLE_CHAT_MESSAGES + " (" +
                COL_CHAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_CHAT_USER_EMAIL + " TEXT, " +
                COL_CHAT_MESSAGE + " TEXT, " +
                COL_CHAT_IS_FROM_USER + " INTEGER DEFAULT 1, " +
                COL_CHAT_TIMESTAMP + " INTEGER, " +
                COL_CHAT_IS_READ + " INTEGER DEFAULT 0" +
                ")";
        db.execSQL(createChatTable);

        // AI Chat Messages Table
        String createAiChatTable = "CREATE TABLE " + TABLE_AI_CHAT + " (" +
                COL_AI_CHAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_AI_CHAT_USER_EMAIL + " TEXT, " +
                COL_AI_CHAT_MESSAGE + " TEXT, " +
                COL_AI_CHAT_IS_FROM_USER + " INTEGER DEFAULT 1, " +
                COL_AI_CHAT_TIMESTAMP + " INTEGER" +
                ")";
        db.execSQL(createAiChatTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 7) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_DOB + " TEXT");
            } catch (Exception e) { e.printStackTrace(); }
        }
        if (oldVersion < 6) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_GENDER + " TEXT");
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_COUNTRY + " TEXT");
            } catch (Exception e) { e.printStackTrace(); }
        }
        if (oldVersion < 5) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_PHONE + " TEXT");
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_PROFILE_IMAGE + " BLOB");
            } catch (Exception e) { e.printStackTrace(); }
        }
        if (oldVersion < 7) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_CREATED_AT + " INTEGER");
                db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_UPDATED_AT + " INTEGER");
                db.execSQL("ALTER TABLE " + TABLE_NOTES + " ADD COLUMN " + COL_NOTE_IS_TRASH + " INTEGER DEFAULT 0");
            } catch (Exception e) { e.printStackTrace(); }
        }

        if (oldVersion < 8) {
            try {
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_VERIFICATION_STATUS + " INTEGER DEFAULT 0");
                db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_REGISTRATION_TIMESTAMP + " INTEGER");
            } catch (Exception e) { e.printStackTrace(); }

            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_SMS_VERIFICATION + " (" +
                    COL_SMS_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_SMS_USER_ID + " INTEGER, " +
                    COL_SMS_PHONE + " TEXT, " +
                    COL_SMS_CODE + " TEXT, " +
                    COL_SMS_EXPIRY + " INTEGER, " +
                    COL_SMS_STATUS + " TEXT, " +
                    COL_SMS_TIMESTAMP + " INTEGER, " +
                    "FOREIGN KEY(" + COL_SMS_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ")" +
                    ")");

            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CALL_LOG + " (" +
                    COL_CALL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_CALL_USER_ID + " INTEGER, " +
                    COL_CALL_RECIPIENT + " TEXT, " +
                    COL_CALL_COUNTRY + " TEXT, " +
                    COL_CALL_TIMESTAMP + " INTEGER, " +
                    COL_CALL_DURATION + " INTEGER, " +
                    COL_CALL_STATUS + " TEXT, " +
                    "FOREIGN KEY(" + COL_CALL_USER_ID + ") REFERENCES " + TABLE_USERS + "(" + COL_USER_ID + ")" +
                    ")");
        }

        if (oldVersion < 9) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CALL_LOGS + " (" +
                    COL_LOG_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_LOG_USER_EMAIL + " TEXT, " +
                    COL_LOG_RECIPIENT + " TEXT, " +
                    COL_LOG_CONTACT_NAME + " TEXT, " +
                    COL_LOG_DURATION + " INTEGER, " +
                    COL_LOG_STATUS + " TEXT, " +
                    COL_LOG_TIMESTAMP + " INTEGER" +
                    ")");
        }

        if (oldVersion < 10) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHAT_MESSAGES + " (" +
                    COL_CHAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_CHAT_USER_EMAIL + " TEXT, " +
                    COL_CHAT_MESSAGE + " TEXT, " +
                    COL_CHAT_IS_FROM_USER + " INTEGER DEFAULT 1, " +
                    COL_CHAT_TIMESTAMP + " INTEGER, " +
                    COL_CHAT_IS_READ + " INTEGER DEFAULT 0" +
                    ")");
        }

        if (oldVersion < 11) {
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_AI_CHAT + " (" +
                    COL_AI_CHAT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_AI_CHAT_USER_EMAIL + " TEXT, " +
                    COL_AI_CHAT_MESSAGE + " TEXT, " +
                    COL_AI_CHAT_IS_FROM_USER + " INTEGER DEFAULT 1, " +
                    COL_AI_CHAT_TIMESTAMP + " INTEGER" +
                    ")");
        }
    }

    // ============ USER OPERATIONS ============
    public boolean registerUser(String name, String email, String phone, String gender, String country, String dob, String password, byte[] profileImage) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COL_USER_NAME, name);
            values.put(COL_USER_EMAIL, email); // already lowercased in SignupActivity
            values.put(COL_USER_PHONE, phone);
            values.put(COL_USER_GENDER, gender);
            values.put(COL_USER_COUNTRY, country);
            values.put(COL_USER_DOB, dob);
            values.put(COL_USER_PASSWORD, password);
            values.put(COL_USER_PROFILE_IMAGE, profileImage);
            values.put(COL_USER_VERIFICATION_STATUS, 0);
            values.put(COL_USER_REGISTRATION_TIMESTAMP, System.currentTimeMillis());

            long result = db.insert(TABLE_USERS, null, values);
            if (result != -1) {
                createDefaultFolders(email, db);
                db.setTransactionSuccessful();
                return true;
            } else {
                return false;
            }
        } finally {
            db.endTransaction();
        }
    }

    public boolean registerUser(String name, String email, String password) {
        return registerUser(name, email, "", "", "", null, password, null);
    }

    private void createDefaultFolders(String email, SQLiteDatabase db) {
        String[] defaultFolders = {"All Notes", "Work", "Personal", "Ideas"};
        for (String folder : defaultFolders) {
            ContentValues values = new ContentValues();
            values.put(COL_FOLDER_NAME, folder);
            values.put(COL_FOLDER_USER_EMAIL, email);
            db.insert(TABLE_FOLDERS, null, values);
        }
    }

    // ---- All email queries now use COLLATE NOCASE ----
    public boolean isEmailExists(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public boolean isPhoneExists(String phone) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_PHONE + "=? AND " + COL_USER_PHONE + " != ''",
                new String[]{phone}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public boolean checkLogin(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_EMAIL + " COLLATE NOCASE = ? AND " + COL_USER_PASSWORD + "=?",
                new String[]{email, password}, null, null, null);
        boolean isValid = cursor.getCount() > 0;
        cursor.close();
        return isValid;
    }

    public String getUserName(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_NAME},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        String name = "";
        if (cursor.moveToFirst()) {
            name = cursor.getString(0);
        }
        cursor.close();
        return name;
    }

    public String getUserPhone(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_PHONE},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        String phone = "";
        if (cursor.moveToFirst()) {
            phone = cursor.getString(0);
        }
        cursor.close();
        return phone;
    }

    public String getUserGender(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_GENDER},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        String gender = "";
        if (cursor.moveToFirst()) {
            gender = cursor.getString(0);
        }
        cursor.close();
        return gender;
    }

    public String getUserCountry(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_COUNTRY},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        String country = "";
        if (cursor.moveToFirst()) {
            country = cursor.getString(0);
        }
        cursor.close();
        return country;
    }

    public String getUserDob(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_DOB},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        String dob = "";
        if (cursor.moveToFirst()) {
            dob = cursor.getString(0);
        }
        cursor.close();
        return dob;
    }

    public byte[] getUserProfileImage(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_PROFILE_IMAGE},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        byte[] image = null;
        if (cursor.moveToFirst()) {
            image = cursor.getBlob(0);
        }
        cursor.close();
        return image;
    }

    public String getUserPasswordHash(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS,
                new String[]{COL_USER_PASSWORD},
                COL_USER_EMAIL + " COLLATE NOCASE = ?",
                new String[]{email},
                null, null, null);
        String hash = null;
        if (cursor.moveToFirst()) {
            hash = cursor.getString(0);
        }
        cursor.close();
        return hash;
    }

    public String getUserPasswordHashByPhone(String phone) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS,
                new String[]{COL_USER_PASSWORD},
                COL_USER_PHONE + "=?",
                new String[]{phone},
                null, null, null);
        String hash = null;
        if (cursor.moveToFirst()) {
            hash = cursor.getString(0);
        }
        cursor.close();
        return hash;
    }

    public String getUserEmailByPhone(String phone) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS,
                new String[]{COL_USER_EMAIL},
                COL_USER_PHONE + "=?",
                new String[]{phone},
                null, null, null);
        String email = null;
        if (cursor.moveToFirst()) {
            email = cursor.getString(0);
        }
        cursor.close();
        return email; // Will be lowercased in LoginActivity before storing
    }

    public boolean updateUserProfile(String email, String name, String phone, String gender, String country, byte[] profileImage) {
        return updateUserProfileWithDob(email, name, phone, gender, country, null, profileImage);
    }

    public boolean updateUserProfileWithDob(String email, String name, String phone, String gender, String country, String dob, byte[] profileImage) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        if (name != null) values.put(COL_USER_NAME, name);
        if (phone != null) values.put(COL_USER_PHONE, phone);
        if (gender != null) values.put(COL_USER_GENDER, gender);
        if (country != null) values.put(COL_USER_COUNTRY, country);
        if (dob != null) values.put(COL_USER_DOB, dob);
        if (profileImage != null) values.put(COL_USER_PROFILE_IMAGE, profileImage);
        int result = db.update(TABLE_USERS, values, COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email});
        return result > 0;
    }

    public boolean updateUserPassword(String email, String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_PASSWORD, newPassword);
        int result = db.update(TABLE_USERS, values, COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email});
        return result > 0;
    }

    public Cursor getUserData(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_USERS,
                new String[]{
                        COL_USER_ID,
                        COL_USER_NAME,
                        COL_USER_EMAIL,
                        COL_USER_PHONE,
                        COL_USER_GENDER,
                        COL_USER_COUNTRY,
                        COL_USER_DOB,
                        COL_USER_PROFILE_IMAGE
                },
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email},
                null, null, null);
    }

    // ============ SMS VERIFICATION METHODS ============
    public long insertVerificationCode(long userId, String phone, String code) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_SMS_USER_ID, userId);
        values.put(COL_SMS_PHONE, phone);
        values.put(COL_SMS_CODE, code);
        values.put(COL_SMS_EXPIRY, System.currentTimeMillis() + 300000);
        values.put(COL_SMS_STATUS, "pending");
        values.put(COL_SMS_TIMESTAMP, System.currentTimeMillis());
        return db.insert(TABLE_SMS_VERIFICATION, null, values);
    }

    public boolean verifySmsCode(String phone, String enteredCode) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = COL_SMS_PHONE + "=? AND " + COL_SMS_CODE + "=? AND "
                + COL_SMS_EXPIRY + ">? AND " + COL_SMS_STATUS + "=?";
        String[] args = {phone, enteredCode, String.valueOf(System.currentTimeMillis()), "pending"};
        Cursor cursor = db.query(TABLE_SMS_VERIFICATION, null, selection, args, null, null, null);
        boolean isValid = cursor.getCount() > 0;
        cursor.close();

        if (isValid) {
            ContentValues values = new ContentValues();
            values.put(COL_SMS_STATUS, "verified");
            db.update(TABLE_SMS_VERIFICATION, values, COL_SMS_PHONE + "=?", new String[]{phone});
            updateUserVerificationStatusByPhone(phone, true);
        }
        return isValid;
    }

    public void updateUserVerificationStatusByPhone(String phone, boolean verified) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_VERIFICATION_STATUS, verified ? 1 : 0);
        db.update(TABLE_USERS, values, COL_USER_PHONE + "=?", new String[]{phone});
    }

    public void updateUserVerificationStatus(String email, boolean verified) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_USER_VERIFICATION_STATUS, verified ? 1 : 0);
        db.update(TABLE_USERS, values, COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email});
    }

    public long getUserId(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, new String[]{COL_USER_ID},
                COL_USER_EMAIL + " COLLATE NOCASE = ?", new String[]{email}, null, null, null);
        long id = -1;
        if (cursor.moveToFirst()) {
            id = cursor.getLong(0);
        }
        cursor.close();
        return id;
    }

    // ============ PHONE CALL LOG METHODS ============
    public boolean insertCallLog(String userEmail, String number, String contactName, long duration, String status, long timestamp) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_LOG_USER_EMAIL, userEmail);
        values.put(COL_LOG_RECIPIENT, number);
        values.put(COL_LOG_CONTACT_NAME, contactName);
        values.put(COL_LOG_DURATION, duration);
        values.put(COL_LOG_STATUS, status);
        values.put(COL_LOG_TIMESTAMP, timestamp);
        return db.insert(TABLE_CALL_LOGS, null, values) != -1;
    }

    public Cursor getCallLogs(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_CALL_LOGS,
                new String[]{
                        COL_LOG_ID + " AS id",
                        COL_LOG_RECIPIENT + " AS recipient_number",
                        COL_LOG_STATUS + " AS call_status",
                        COL_LOG_DURATION + " AS call_duration",
                        COL_LOG_TIMESTAMP + " AS call_timestamp"
                },
                COL_LOG_USER_EMAIL + "=?", // no need for NOCASE because email is lowercased in session
                new String[]{userEmail},
                null, null,
                COL_LOG_TIMESTAMP + " DESC");
    }

    public boolean callExists(String userEmail, String number, long timestamp) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_CALL_LOGS,
                new String[]{COL_LOG_ID},
                COL_LOG_USER_EMAIL + "=? AND " + COL_LOG_RECIPIENT + "=? AND " + COL_LOG_TIMESTAMP + "=?",
                new String[]{userEmail, number, String.valueOf(timestamp)},
                null, null, null);
        boolean exists = cursor != null && cursor.getCount() > 0;
        if (cursor != null) cursor.close();
        return exists;
    }

    public boolean deleteCallLogById(long logId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_CALL_LOGS, COL_LOG_ID + " = ?", new String[]{String.valueOf(logId)}) > 0;
    }

    // ============ LEGACY PHONE CALL TABLE ============
    public boolean insertLegacyCallLog(String userEmail, String number, String countryCode, long duration, String status) {
        SQLiteDatabase db = this.getWritableDatabase();
        long userId = getUserId(userEmail);
        if (userId == -1) return false;
        ContentValues values = new ContentValues();
        values.put(COL_CALL_USER_ID, userId);
        values.put(COL_CALL_RECIPIENT, number);
        values.put(COL_CALL_COUNTRY, countryCode);
        values.put(COL_CALL_TIMESTAMP, System.currentTimeMillis());
        values.put(COL_CALL_DURATION, duration);
        values.put(COL_CALL_STATUS, status);
        return db.insert(TABLE_CALL_LOG, null, values) != -1;
    }

    public Cursor getPhoneCallRecords(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        long userId = getUserId(userEmail);
        if (userId == -1) return null;
        return db.query(TABLE_CALL_LOG,
                new String[]{
                        COL_CALL_RECIPIENT + " AS recipient_number",
                        COL_CALL_STATUS + " AS call_status",
                        COL_CALL_DURATION + " AS call_duration",
                        COL_CALL_TIMESTAMP + " AS call_timestamp"
                },
                COL_CALL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)},
                null, null,
                COL_CALL_TIMESTAMP + " DESC");
    }

    // ============ NOTES OPERATIONS ============
    public long insertNote(String title, String content, String folder, String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_TITLE, title);
        values.put(COL_NOTE_CONTENT, content);
        values.put(COL_NOTE_USER_EMAIL, userEmail);
        values.put(COL_NOTE_FOLDER, folder);
        values.put(COL_NOTE_STATUS, "all");
        values.put(COL_NOTE_PINNED, 0);
        values.put(COL_NOTE_IS_TRASH, 0);

        long currentTime = System.currentTimeMillis();
        values.put(COL_NOTE_CREATED_AT, currentTime);
        values.put(COL_NOTE_UPDATED_AT, currentTime);

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        Date date = new Date(currentTime);
        values.put(COL_NOTE_DATE, dateFormat.format(date));
        values.put(COL_NOTE_TIME, timeFormat.format(date));

        return db.insert(TABLE_NOTES, null, values);
    }

    public boolean addNote(String title, String content, String userEmail, String folder) {
        return insertNote(title, content, folder, userEmail) != -1;
    }

    public boolean updateNote(int noteId, String title, String content, String folder, String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_TITLE, title);
        values.put(COL_NOTE_CONTENT, content);
        values.put(COL_NOTE_FOLDER, folder);
        values.put(COL_NOTE_UPDATED_AT, System.currentTimeMillis());

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        Date date = new Date();
        values.put(COL_NOTE_DATE, dateFormat.format(date));
        values.put(COL_NOTE_TIME, timeFormat.format(date));

        return db.update(TABLE_NOTES, values,
                COL_NOTE_ID + "=? AND " + COL_NOTE_USER_EMAIL + "=?",
                new String[]{String.valueOf(noteId), userEmail}) > 0;
    }

    public boolean updateNote(int noteId, String title, String content, String folder) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_TITLE, title);
        values.put(COL_NOTE_CONTENT, content);
        values.put(COL_NOTE_FOLDER, folder);

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        Date date = new Date();
        values.put(COL_NOTE_DATE, dateFormat.format(date));
        values.put(COL_NOTE_TIME, timeFormat.format(date));

        return db.update(TABLE_NOTES, values, COL_NOTE_ID + "=?", new String[]{String.valueOf(noteId)}) > 0;
    }

    public boolean updateNotePinned(int noteId, boolean pinned) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_PINNED, pinned ? 1 : 0);
        return db.update(TABLE_NOTES, values, COL_NOTE_ID + "=?", new String[]{String.valueOf(noteId)}) > 0;
    }

    public boolean moveToTrash(int noteId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_STATUS, "trash");
        values.put(COL_NOTE_IS_TRASH, 1);
        return db.update(TABLE_NOTES, values, COL_NOTE_ID + "=?", new String[]{String.valueOf(noteId)}) > 0;
    }

    public boolean deleteNotePermanently(int noteId) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_NOTES, COL_NOTE_ID + "=?", new String[]{String.valueOf(noteId)}) > 0;
    }

    public boolean updateNoteFolder(int noteId, String folder) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_FOLDER, folder);
        return db.update(TABLE_NOTES, values, COL_NOTE_ID + "=?", new String[]{String.valueOf(noteId)}) > 0;
    }

    public Cursor getUserNotes(String userEmail, String folder, String status) {
        SQLiteDatabase db = this.getReadableDatabase();
        if ("trash".equals(status)) {
            String selection = COL_NOTE_USER_EMAIL + "=? AND " + COL_NOTE_STATUS + "=?";
            String[] selectionArgs = {userEmail, "trash"};
            return db.query(TABLE_NOTES,
                    new String[]{COL_NOTE_ID, COL_NOTE_TITLE, COL_NOTE_CONTENT, COL_NOTE_DATE, COL_NOTE_TIME, COL_NOTE_PINNED, COL_NOTE_FOLDER},
                    selection, selectionArgs,
                    null, null, COL_NOTE_PINNED + " DESC, " + COL_NOTE_ID + " DESC");
        }
        if ("All Notes".equals(folder)) {
            String selection = COL_NOTE_USER_EMAIL + "=? AND " + COL_NOTE_STATUS + "=?";
            String[] selectionArgs = {userEmail, "all"};
            return db.query(TABLE_NOTES,
                    new String[]{COL_NOTE_ID, COL_NOTE_TITLE, COL_NOTE_CONTENT, COL_NOTE_DATE, COL_NOTE_TIME, COL_NOTE_PINNED, COL_NOTE_FOLDER},
                    selection, selectionArgs,
                    null, null, COL_NOTE_PINNED + " DESC, " + COL_NOTE_ID + " DESC");
        } else {
            String selection = COL_NOTE_USER_EMAIL + "=? AND " + COL_NOTE_FOLDER + "=? AND " + COL_NOTE_STATUS + "=?";
            String[] selectionArgs = {userEmail, folder, "all"};
            return db.query(TABLE_NOTES,
                    new String[]{COL_NOTE_ID, COL_NOTE_TITLE, COL_NOTE_CONTENT, COL_NOTE_DATE, COL_NOTE_TIME, COL_NOTE_PINNED, COL_NOTE_FOLDER},
                    selection, selectionArgs,
                    null, null, COL_NOTE_PINNED + " DESC, " + COL_NOTE_ID + " DESC");
        }
    }

    public Cursor searchNotes(String userEmail, String query) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = COL_NOTE_USER_EMAIL + "=? AND (" + COL_NOTE_TITLE + " LIKE ? OR " + COL_NOTE_CONTENT + " LIKE ?) AND " + COL_NOTE_STATUS + "=?";
        String[] selectionArgs = {userEmail, "%" + query + "%", "%" + query + "%", "all"};
        return db.query(TABLE_NOTES,
                new String[]{COL_NOTE_ID, COL_NOTE_TITLE, COL_NOTE_CONTENT, COL_NOTE_DATE, COL_NOTE_TIME, COL_NOTE_PINNED, COL_NOTE_FOLDER},
                selection, selectionArgs,
                null, null, COL_NOTE_PINNED + " DESC, " + COL_NOTE_ID + " DESC");
    }

    public Cursor getTrashNotes(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = COL_NOTE_USER_EMAIL + "=? AND " + COL_NOTE_STATUS + "=?";
        String[] selectionArgs = {userEmail, "trash"};
        return db.query(TABLE_NOTES,
                new String[]{COL_NOTE_ID, COL_NOTE_TITLE, COL_NOTE_CONTENT, COL_NOTE_DATE, COL_NOTE_TIME, COL_NOTE_FOLDER},
                selection, selectionArgs,
                null, null, COL_NOTE_ID + " DESC");
    }

    // ============ FOLDER OPERATIONS ============
    public Cursor getUserFolders(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_FOLDERS,
                new String[]{COL_FOLDER_ID, COL_FOLDER_NAME},
                COL_FOLDER_USER_EMAIL + "=?", new String[]{userEmail},
                null, null, COL_FOLDER_NAME + " ASC");
    }

    public boolean addFolder(String folderName, String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_FOLDER_NAME, folderName);
        values.put(COL_FOLDER_USER_EMAIL, userEmail);
        return db.insert(TABLE_FOLDERS, null, values) != -1;
    }

    public boolean deleteFolder(String folderName, String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_NOTE_FOLDER, "All Notes");
        db.update(TABLE_NOTES, values, COL_NOTE_FOLDER + "=? AND " + COL_NOTE_USER_EMAIL + "=?",
                new String[]{folderName, userEmail});
        return db.delete(TABLE_FOLDERS, COL_FOLDER_NAME + "=? AND " + COL_FOLDER_USER_EMAIL + "=?",
                new String[]{folderName, userEmail}) > 0;
    }

    // ======================= CHAT METHODS =======================
    public long insertChatMessage(String userEmail, String message, boolean isFromUser) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CHAT_USER_EMAIL, userEmail);
        values.put(COL_CHAT_MESSAGE, message);
        values.put(COL_CHAT_IS_FROM_USER, isFromUser ? 1 : 0);
        values.put(COL_CHAT_TIMESTAMP, System.currentTimeMillis());
        values.put(COL_CHAT_IS_READ, isFromUser ? 1 : 0);
        return db.insert(TABLE_CHAT_MESSAGES, null, values);
    }

    public Cursor getChatMessages(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_CHAT_MESSAGES,
                new String[]{COL_CHAT_ID, COL_CHAT_MESSAGE, COL_CHAT_IS_FROM_USER, COL_CHAT_TIMESTAMP},
                COL_CHAT_USER_EMAIL + "=?", // lowercased
                new String[]{userEmail},
                null, null,
                COL_CHAT_TIMESTAMP + " ASC");
    }

    public void markMessagesAsRead(String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_CHAT_IS_READ, 1);
        db.update(TABLE_CHAT_MESSAGES, values,
                COL_CHAT_USER_EMAIL + "=? AND " + COL_CHAT_IS_FROM_USER + "=0 AND " + COL_CHAT_IS_READ + "=0",
                new String[]{userEmail});
    }

    public void deleteAllChatMessages(String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_CHAT_MESSAGES, COL_CHAT_USER_EMAIL + " = ?", new String[]{userEmail});
    }

    // ======================= AI CHAT METHODS =======================
    public long insertAiMessage(String userEmail, String message, boolean fromUser) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_AI_CHAT_USER_EMAIL, userEmail);
        values.put(COL_AI_CHAT_MESSAGE, message);
        values.put(COL_AI_CHAT_IS_FROM_USER, fromUser ? 1 : 0);
        values.put(COL_AI_CHAT_TIMESTAMP, System.currentTimeMillis());
        return db.insert(TABLE_AI_CHAT, null, values);
    }

    public Cursor getAiMessages(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_AI_CHAT,
                new String[]{COL_AI_CHAT_ID, COL_AI_CHAT_MESSAGE, COL_AI_CHAT_IS_FROM_USER, COL_AI_CHAT_TIMESTAMP},
                COL_AI_CHAT_USER_EMAIL + "=?", // lowercased
                new String[]{userEmail},
                null, null,
                COL_AI_CHAT_TIMESTAMP + " ASC");
    }

    public void deleteAllAiMessages(String userEmail) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_AI_CHAT, COL_AI_CHAT_USER_EMAIL + " = ?", new String[]{userEmail});
    }

    // ======================= DELETE METHODS =======================
    public int deleteExpiredSmsVerifications() {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_SMS_VERIFICATION,
                COL_SMS_EXPIRY + " < ?",
                new String[]{String.valueOf(System.currentTimeMillis())});
    }

    public int deleteOldCallLogs(long days) {
        long cutoff = System.currentTimeMillis() - (days * 24 * 60 * 60 * 1000L);
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_CALL_LOG,
                COL_CALL_TIMESTAMP + " < ?",
                new String[]{String.valueOf(cutoff)});
    }
}