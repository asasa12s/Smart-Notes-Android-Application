package com.Notes;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyManager;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.SeekBar;
import android.widget.SearchView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements BluetoothService.OnDeviceFoundListener {

    // ============ VIEW DECLARATIONS ============
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Toolbar toolbar;
    private ListView listViewNotes;
    private FloatingActionButton fabAddNote;
    private SearchView searchView;
    private TextView tvCurrentFolder;

    private View notesLayout;
    private View bluetoothLayout;
    private View phoneLayout;
    private View imageEditorLayout;

    // ============ DATABASE ============
    private DatabaseHelper databaseHelper;
    private String currentUserEmail;
    private String currentUserName;
    private String currentFolder = "All Notes";
    private String currentView = "all_notes";
    private NoteAdapter noteAdapter;
    private ArrayList<String> foldersList = new ArrayList<>();

    // ============ BLUETOOTH ============
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothService bluetoothService;
    private boolean isBluetoothConnected = false;

    private ListView listViewPairedDevices;
    private ListView listViewAvailableDevices;
    private ArrayAdapter<String> pairedDevicesAdapter;
    private ArrayAdapter<String> availableDevicesAdapter;
    private ArrayList<String> pairedDevicesList = new ArrayList<>();
    private ArrayList<String> availableDevicesList = new ArrayList<>();
    private Button btnBluetoothOn, btnBluetoothOff, btnScanDevices;
    private TextView tvBluetoothStatus, tvDiscoverableStatus, tvAvailableDevices;
    private View layoutBluetoothOff;

    // ============ PERMISSION LAUNCHERS ============
    private ActivityResultLauncher<String[]> permissionLauncher;
    private ActivityResultLauncher<Intent> enableBluetoothLauncher;

    // ============ IMAGE EDITOR ============
    private ImageView imageViewEditor;
    private TextView btnSelectImage, btnGray, btnBright, btnDark,
            btnRed, btnGreen, btnBlue, btnReset, btnCloseEditor,
            btnCropImage, btnSaveImage;
    private SeekBar seekBarBrightness, seekBarContrast;
    private TextView tvBrightnessValue, tvContrastValue;
    private Bitmap originalBitmap;
    private Bitmap currentBitmap;
    private static final int PICK_IMAGE_REQUEST = 999;
    private static final int CROP_IMAGE_REQUEST = 998;
    private static final int CAMERA_IMAGE_REQUEST = 997;
    private Uri cameraImageUri;
    private float brightnessValue = 0;
    private float contrastValue = 1.0f;

    // ============ PHONE CALL ============
    private static final int PHONE_CALL_PERMISSION_REQUEST = 1001;
    private static final int PHONE_STATE_PERMISSION_REQUEST = 300;
    private static final int CONTACT_PICKER_REQUEST = 400;
    private static final int READ_CALL_LOG_REQUEST = 500;
    private String pendingPhoneNumber = null;
    private TelephonyManager telephonyManager;
    private PhoneStateListener phoneStateListener;
    private ListView lvCallHistory;
    private CallLogAdapter callLogAdapter;
    private ArrayList<CallLogItem> callLogList = new ArrayList<>();

    // ============ PHONE ICON LAYOUTS ============
    private View layoutKeypad, layoutCallLogs, layoutContacts;

    // ============ PHONE HEADER VIEWS ============
    private TextView tvCallStatus;
    private ImageView ivFilter, ivSearch, ivOverflow;

    // ============ DELETE BUTTON ============
    private Button btnDeleteCallLog;
    private int selectedPosition = -1;

    // ============ CALL LOGGING VARIABLES ============
    private long callStartTime = 0;
    private String currentCallNumber = "";
    private String currentCallStatus = "";
    private boolean isCallAnswered = false;

    // ============ CALL LOG SYNC IMPROVEMENTS ============
    private ExecutorService executorService = Executors.newSingleThreadExecutor();
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final String PREF_CALL_SYNC = "call_sync";
    private static final String KEY_LAST_SYNC_TIME = "last_sync_time";
    private final Map<String, String> contactNameCache = new HashMap<>();

    // Inner class for call log items
    private static class CallLogItem {
        long id;
        String number;
        String name;
        String status;
        long duration;
        long timestamp;
        boolean isExpanded;
        boolean isSelected;

        CallLogItem(long id, String number, String name, String status, long duration, long timestamp) {
            this.id = id;
            this.number = number;
            this.name = name;
            this.status = status;
            this.duration = duration;
            this.timestamp = timestamp;
            this.isExpanded = false;
            this.isSelected = false;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.AppTheme);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        SharedPreferences prefs = getSharedPreferences("NotesApp", MODE_PRIVATE);
        currentUserEmail = prefs.getString("user_email", "");
        currentUserName = prefs.getString("user_name", "");

        if (currentUserEmail.isEmpty()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_SHORT).show();
        } else {
            bluetoothService = new BluetoothService(this);
            bluetoothService.setOnDeviceFoundListener(this);
        }

        // ============ FIND ALL VIEWS ============
        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        listViewNotes = findViewById(R.id.listViewNotes);
        fabAddNote = findViewById(R.id.fabAddNote);
        searchView = findViewById(R.id.searchView);
        tvCurrentFolder = findViewById(R.id.tvCurrentFolder);

        notesLayout = findViewById(R.id.notesLayout);
        bluetoothLayout = findViewById(R.id.bluetoothLayout);
        phoneLayout = findViewById(R.id.phoneLayout);
        imageEditorLayout = findViewById(R.id.imageEditorLayout);

        btnBluetoothOn = findViewById(R.id.btnBluetoothOn);
        btnBluetoothOff = findViewById(R.id.btnBluetoothOff);
        btnScanDevices = findViewById(R.id.btnScanDevices);
        listViewPairedDevices = findViewById(R.id.listViewPairedDevices);
        listViewAvailableDevices = findViewById(R.id.listViewAvailableDevices);
        tvBluetoothStatus = findViewById(R.id.tvBluetoothStatus);
        tvDiscoverableStatus = findViewById(R.id.tvDiscoverableStatus);
        tvAvailableDevices = findViewById(R.id.tvAvailableDevices);
        layoutBluetoothOff = findViewById(R.id.layoutBluetoothOff);

        imageViewEditor = findViewById(R.id.imageViewEditor);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        btnGray = findViewById(R.id.btnGray);
        btnBright = findViewById(R.id.btnBright);
        btnDark = findViewById(R.id.btnDark);
        btnRed = findViewById(R.id.btnRed);
        btnGreen = findViewById(R.id.btnGreen);
        btnBlue = findViewById(R.id.btnBlue);
        btnReset = findViewById(R.id.btnReset);
        btnCloseEditor = findViewById(R.id.btnCloseEditor);
        btnCropImage = findViewById(R.id.btnCropImage);
        btnSaveImage = findViewById(R.id.btnSaveImage);
        seekBarBrightness = findViewById(R.id.seekBarBrightness);
        seekBarContrast = findViewById(R.id.seekBarContrast);
        tvBrightnessValue = findViewById(R.id.tvBrightnessValue);
        tvContrastValue = findViewById(R.id.tvContrastValue);

        // Phone views
        lvCallHistory = findViewById(R.id.lvCallHistory);
        btnDeleteCallLog = findViewById(R.id.btnDeleteCallLog);
        if (btnDeleteCallLog != null) {
            btnDeleteCallLog.setVisibility(View.GONE);
            btnDeleteCallLog.setOnClickListener(v -> deleteSelectedCallLog());
        }

        // Phone bottom icon containers
        layoutKeypad = findViewById(R.id.layoutKeypad);
        layoutCallLogs = findViewById(R.id.layoutCallLogs);
        layoutContacts = findViewById(R.id.layoutContacts);

        // Phone header views
        tvCallStatus = findViewById(R.id.tvCallStatus);
        ivFilter = findViewById(R.id.ivFilter);
        ivSearch = findViewById(R.id.ivSearch);
        ivOverflow = findViewById(R.id.ivOverflow);

        // Set up custom call log adapter
        callLogAdapter = new CallLogAdapter();
        lvCallHistory.setAdapter(callLogAdapter);

        // Empty view for call history
        TextView emptyView = new TextView(this);
        emptyView.setText("No call logs");
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setTextSize(18);
        emptyView.setTextColor(Color.GRAY);
        ((ViewGroup) lvCallHistory.getParent()).addView(emptyView);
        lvCallHistory.setEmptyView(emptyView);

        // ============ SETUP LAUNCHERS ============
        setupLaunchers();
        requestBluetoothPermissions();

        telephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        setupPhoneStateListener();
        requestAllPermissions();

        // Start listening for call state changes
        startCallMonitoring();

        // ============ INITIALIZE BLUETOOTH TAB ============
        try {
            setupBluetoothTab();
        } catch (Exception e) {
            toast("Bluetooth tab error: " + e.getMessage());
        }

        // ============ INITIALIZE IMAGE EDITOR ============
        try {
            if (btnSelectImage != null) {
                btnSelectImage.setOnClickListener(v -> showImageSourceDialog());
            }
            if (btnGray != null) {
                btnGray.setOnClickListener(v -> applyGrayscale());
            }
            if (btnBright != null) {
                btnBright.setOnClickListener(v -> applyBrightness());
            }
            if (btnDark != null) {
                btnDark.setOnClickListener(v -> applyDarkness());
            }
            if (btnRed != null) {
                btnRed.setOnClickListener(v -> applyRedEffect());
            }
            if (btnGreen != null) {
                btnGreen.setOnClickListener(v -> applyGreenEffect());
            }
            if (btnBlue != null) {
                btnBlue.setOnClickListener(v -> applyBlueEffect());
            }
            if (btnReset != null) {
                btnReset.setOnClickListener(v -> resetImage());
            }
            if (btnCloseEditor != null) {
                btnCloseEditor.setOnClickListener(v -> closeImageEditor());
            }
            if (btnCropImage != null) {
                btnCropImage.setOnClickListener(v -> cropImage());
            }
            if (btnSaveImage != null) {
                btnSaveImage.setOnClickListener(v -> saveImage());
            }

            if (seekBarBrightness != null) {
                seekBarBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        brightnessValue = (progress - 50) / 50.0f;
                        tvBrightnessValue.setText((int)(brightnessValue * 100) + "%");
                        if (fromUser) applyBrightnessSlider();
                    }
                    @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                    @Override public void onStopTrackingTouch(SeekBar seekBar) {}
                });
            }
            if (seekBarContrast != null) {
                seekBarContrast.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        contrastValue = progress / 50.0f;
                        tvContrastValue.setText(String.format("%.1fx", contrastValue));
                        if (fromUser) applyContrastSlider();
                    }
                    @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                    @Override public void onStopTrackingTouch(SeekBar seekBar) {}
                });
            }

            setupImageEditorUI();
        } catch (Exception e) {
            toast("Image editor init error: " + e.getMessage());
        }

        // ============ PHONE LAYOUT ============
        try {
            setupPhoneUI();
        } catch (Exception e) {
            toast("Phone UI error: " + e.getMessage());
        }

        // ============ DRAWER TOGGLE ============
        try {
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this,
                    drawerLayout,
                    toolbar,
                    R.string.open,
                    R.string.close
            );
            drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
        } catch (Exception e) {
            toast("Drawer toggle error: " + e.getMessage());
        }

        // ========== HEADER with Profile Picture ==========
        try {
            View header = navigationView.getHeaderView(0);
            if (header != null) {
                ImageView ivProfile = header.findViewById(R.id.nav_header_image);
                TextView tvName = header.findViewById(R.id.tvUserName);
                TextView tvEmail = header.findViewById(R.id.tvUserEmail);

                byte[] profilePic = UserSession.getInstance().getProfileImage();
                String userName = UserSession.getInstance().getUserName();

                if (userName != null && !userName.isEmpty()) {
                    tvName.setText(userName);
                } else {
                    tvName.setText(currentUserName);
                }
                tvEmail.setText(currentUserEmail);

                if (profilePic != null && profilePic.length > 0) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(profilePic, 0, profilePic.length);
                    ivProfile.setImageBitmap(bitmap);
                } else {
                    ivProfile.setImageResource(R.drawable.ic_default_avatar);
                }
            }
        } catch (Exception e) {
            toast("Header error: " + e.getMessage());
        }

        // Load data
        try { loadFolders(); } catch (Exception e) { toast("loadFolders error"); }
        try { loadNotes(currentFolder); } catch (Exception e) { toast("loadNotes error"); }

        // ============ FAB - ORANGE THEME ============
        if (fabAddNote != null) {
            fabAddNote.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#FF9800")));
            fabAddNote.setOnClickListener(v -> {
                Intent i = new Intent(MainActivity.this, AddEditNoteActivity.class);
                i.putExtra("folder", currentFolder);
                startActivity(i);
            });
        }

        // Note click
        if (listViewNotes != null) {
            listViewNotes.setOnItemClickListener((parent, view, pos, id) -> {
                Cursor c = (Cursor) parent.getItemAtPosition(pos);
                if (c == null) return;
                int nId = c.getInt(c.getColumnIndexOrThrow("id"));
                String t = c.getString(c.getColumnIndexOrThrow("title"));
                String ct = c.getString(c.getColumnIndexOrThrow("content"));
                String f = c.getString(c.getColumnIndexOrThrow("folder"));
                Intent i = new Intent(MainActivity.this, NoteDetailActivity.class);
                i.putExtra("note_id", nId);
                i.putExtra("title", t);
                i.putExtra("content", ct);
                i.putExtra("folder", f);
                startActivity(i);
            });
        }

        // Search
        if (searchView != null) {
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override public boolean onQueryTextSubmit(String q) { searchNotes(q); return false; }
                @Override public boolean onQueryTextChange(String newText) {
                    if (TextUtils.isEmpty(newText)) loadNotes(currentFolder);
                    else searchNotes(newText);
                    return false;
                }
            });
        }

        // ============ STYLE SECTION HEADERS ============
        // Make headers dark grey, bold, larger, and later we'll remove left padding
        Menu menu = navigationView.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (!item.isEnabled()) {
                String title = item.getTitle().toString();
                SpannableString spannable = new SpannableString(title);
                spannable.setSpan(new ForegroundColorSpan(Color.parseColor("#333333")), 0, title.length(), 0);
                spannable.setSpan(new RelativeSizeSpan(1.2f), 0, title.length(), 0);
                spannable.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), 0);
                item.setTitle(spannable);
            }
        }

        // ============ FIX HEADER PADDING – flush left ============
        // Wait for layout to finish, then remove left padding from header TextViews
        navigationView.post(() -> adjustHeaderPadding());

        // ============ NAVIGATION DRAWER LISTENER ============
        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == R.id.nav_all_notes) {
                    currentFolder = "All Notes";
                    currentView = "all_notes";
                    if (tvCurrentFolder != null) tvCurrentFolder.setText("All Notes");
                    loadNotes(currentFolder);
                    hideAllLayouts();
                    if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
                    if (fabAddNote != null) fabAddNote.show();
                    if (searchView != null) searchView.setVisibility(View.VISIBLE);
                }
                else if (id == R.id.nav_show_profile) {
                    Intent profileIntent = new Intent(MainActivity.this, ProfileActivity.class);
                    startActivity(profileIntent);
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_edit_profile) {
                    openEditProfile();
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_trash) {
                    currentView = "trash";
                    if (tvCurrentFolder != null) tvCurrentFolder.setText("Trash");
                    loadTrashNotes();
                    hideAllLayouts();
                    if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
                    if (fabAddNote != null) fabAddNote.show();
                    if (searchView != null) searchView.setVisibility(View.VISIBLE);
                }
                else if (id == R.id.nav_shared) {
                    Toast.makeText(MainActivity.this, "Shared Notes feature coming soon!", Toast.LENGTH_SHORT).show();
                }
                else if (id == R.id.nav_folders) {
                    showFoldersDialog();
                }
                else if (id == R.id.nav_add_folder) {
                    showAddFolderDialog();
                }
                else if (id == R.id.nav_sms) {
                    Intent intent = new Intent(MainActivity.this, SmsActivity.class);
                    startActivity(intent);
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_image_editor) {
                    hideAllLayouts();
                    if (imageEditorLayout != null) imageEditorLayout.setVisibility(View.VISIBLE);
                    if (fabAddNote != null) fabAddNote.hide();
                    if (searchView != null) searchView.setVisibility(View.GONE);
                    resetImageEditor();
                }
                else if (id == R.id.nav_phone_call) {
                    hideAllLayouts();
                    if (phoneLayout != null) phoneLayout.setVisibility(View.VISIBLE);
                    if (fabAddNote != null) fabAddNote.hide();
                    if (searchView != null) searchView.setVisibility(View.GONE);
                    loadCallHistory();
                    syncSystemCallLogs();
                }
                else if (id == R.id.nav_voice_recorder) {
                    Intent intent = new Intent(MainActivity.this, VoiceRecorderActivity.class);
                    startActivity(intent);
                }
                else if (id == R.id.nav_bluetooth) {
                    hideAllLayouts();
                    if (bluetoothLayout != null) bluetoothLayout.setVisibility(View.VISIBLE);
                    if (fabAddNote != null) fabAddNote.hide();
                    if (searchView != null) searchView.setVisibility(View.GONE);
                    refreshBluetoothUI();
                }
                else if (id == R.id.nav_send_email) {
                    Intent emailIntent = new Intent(MainActivity.this, EmailComposeActivity.class);
                    startActivity(emailIntent);
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_ringtone) {
                    Intent intent = new Intent(MainActivity.this, RingtoneSettingActivity.class);
                    startActivity(intent);
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_camera) {
                    Intent cameraIntent = new Intent(MainActivity.this, CameraActivity.class);
                    startActivity(cameraIntent);
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_chat) {
                    Intent chatIntent = new Intent(MainActivity.this, ChatActivity.class);
                    startActivity(chatIntent);
                    drawerLayout.closeDrawers();
                }
                else if (id == R.id.nav_ai) {
                    Intent aiIntent = new Intent(MainActivity.this, AIActivity.class);
                    startActivity(aiIntent);
                    drawerLayout.closeDrawers();
                }
                // nav_call_logs REMOVED
                else if (id == R.id.nav_logout) {
                    logout();
                }
                else {
                    String fn = item.getTitle().toString();
                    currentFolder = fn;
                    currentView = "all_notes";
                    if (tvCurrentFolder != null) tvCurrentFolder.setText(fn);
                    loadNotes(fn);
                    hideAllLayouts();
                    if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
                    if (fabAddNote != null) fabAddNote.show();
                    if (searchView != null) searchView.setVisibility(View.VISIBLE);
                }

                drawerLayout.closeDrawers();
                return true;
            });
        }

        // Long press delete for notes
        if (listViewNotes != null) {
            listViewNotes.setOnItemLongClickListener((parent, view, pos, id) -> {
                Cursor c = (Cursor) parent.getItemAtPosition(pos);
                if (c == null) return true;
                int nId = c.getInt(c.getColumnIndexOrThrow("id"));
                String t = c.getString(c.getColumnIndexOrThrow("title"));
                if (currentView.equals("trash")) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Delete Permanently")
                            .setMessage("Delete '" + t + "' permanently?")
                            .setPositiveButton("Delete", (d, w) -> {
                                databaseHelper.deleteNotePermanently(nId);
                                loadTrashNotes();
                                Toast.makeText(MainActivity.this, "Note deleted permanently", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Cancel", null).show();
                } else {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Move to Trash")
                            .setMessage("Move '" + t + "' to trash?")
                            .setPositiveButton("Move", (d, w) -> {
                                databaseHelper.moveToTrash(nId);
                                loadNotes(currentFolder);
                                Toast.makeText(MainActivity.this, "Note moved to trash", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Cancel", null).show();
                }
                return true;
            });
        }

        // Load call history initially if phone layout is visible
        if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
            loadCallHistory();
            syncSystemCallLogs();
        }
    }

    // ============ ADJUST HEADER PADDING – FLUSH LEFT ============
    private void adjustHeaderPadding() {
        // Get the internal RecyclerView that holds the menu items.
        // NavigationView's first child is usually a FrameLayout, but we'll recursively search.
        findAndClearLeftPadding(navigationView);
    }

    private void findAndClearLeftPadding(ViewGroup parent) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child instanceof ViewGroup) {
                findAndClearLeftPadding((ViewGroup) child);
            }
            // Check if this is a menu item view (TextView without left compound drawable)
            if (child instanceof TextView) {
                TextView tv = (TextView) child;
                // If the text has no compound drawable on the left, it's a header (no icon)
                if (tv.getCompoundDrawables()[0] == null) {
                    // Remove left padding so it's flush left
                    tv.setPadding(0, tv.getPaddingTop(), tv.getPaddingRight(), tv.getPaddingBottom());
                }
            }
        }
    }

    // ============ BLUETOOTH SERVICE CALLBACKS ============
    @Override
    public void onDeviceFound(BluetoothDevice device) {
        runOnUiThread(() -> {
            if (device != null && device.getName() != null && !device.getName().isEmpty()) {
                String deviceInfo = device.getName() + "\n" + device.getAddress();
                boolean exists = false;
                for (String existing : availableDevicesList) {
                    if (existing.contains(device.getAddress())) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) {
                    availableDevicesList.add(deviceInfo);
                    if (availableDevicesAdapter != null) {
                        availableDevicesAdapter.notifyDataSetChanged();
                    }
                    if (tvAvailableDevices != null) {
                        tvAvailableDevices.setVisibility(View.VISIBLE);
                    }
                    if (listViewAvailableDevices != null) {
                        listViewAvailableDevices.setVisibility(View.VISIBLE);
                    }
                    Log.d("Bluetooth", "Device found: " + device.getName());
                }
            }
        });
    }

    @Override
    public void onDiscoveryFinished() {
        runOnUiThread(() -> {
            if (availableDevicesList.isEmpty()) {
                Toast.makeText(MainActivity.this, "No devices found. Make sure the other device is in pairing mode.", Toast.LENGTH_LONG).show();
                availableDevicesList.add("No devices found");
                if (availableDevicesAdapter != null) {
                    availableDevicesAdapter.notifyDataSetChanged();
                }
                if (tvAvailableDevices != null) {
                    tvAvailableDevices.setVisibility(View.VISIBLE);
                }
                if (listViewAvailableDevices != null) {
                    listViewAvailableDevices.setVisibility(View.VISIBLE);
                }
            } else {
                Toast.makeText(MainActivity.this, "Scan complete. Found " + availableDevicesList.size() + " devices.", Toast.LENGTH_SHORT).show();
            }
            if (tvBluetoothStatus != null) {
                tvBluetoothStatus.setText("Scan finished. Tap a device to pair.");
            }
        });
    }

    @Override
    public void onDevicePaired(BluetoothDevice device) {
        runOnUiThread(() -> {
            Toast.makeText(MainActivity.this, "Paired with: " + device.getName(), Toast.LENGTH_SHORT).show();
            refreshBluetoothUI();
        });
    }

    @Override
    public void onBluetoothStateChanged(boolean isEnabled) {
        runOnUiThread(() -> {
            updateBluetoothUI();
            if (isEnabled) {
                refreshBluetoothUI();
            }
        });
    }

    // ============ OPEN EDIT PROFILE ============
    private void openEditProfile() {
        Intent intent = new Intent(this, EditProfileActivity.class);
        startActivity(intent);
    }

    // ============ HIDE ALL LAYOUTS ============
    private void hideAllLayouts() {
        if (notesLayout != null) notesLayout.setVisibility(View.GONE);
        if (bluetoothLayout != null) bluetoothLayout.setVisibility(View.GONE);
        if (phoneLayout != null) phoneLayout.setVisibility(View.GONE);
        if (imageEditorLayout != null) imageEditorLayout.setVisibility(View.GONE);
    }

    // ============ SETUP LAUNCHERS ============
    private void setupLaunchers() {
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                result -> {
                    boolean allGranted = true;
                    for (Boolean granted : result.values()) {
                        if (!granted) {
                            allGranted = false;
                            break;
                        }
                    }
                    if (allGranted) {
                        Toast.makeText(this, "Bluetooth permissions granted", Toast.LENGTH_SHORT).show();
                        if (bluetoothAdapter != null && !bluetoothAdapter.isEnabled()) {
                            Intent turnOnIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                            enableBluetoothLauncher.launch(turnOnIntent);
                        }
                    } else {
                        Toast.makeText(this, "Bluetooth permissions required", Toast.LENGTH_LONG).show();
                    }
                }
        );

        enableBluetoothLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        Toast.makeText(this, "Bluetooth turned on", Toast.LENGTH_SHORT).show();
                        refreshBluetoothUI();
                        updateBluetoothUI();
                    } else {
                        Toast.makeText(this, "Bluetooth enable cancelled", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    // ============ BLUETOOTH TAB METHODS ============
    private void setupBluetoothTab() {
        pairedDevicesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, pairedDevicesList);
        availableDevicesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, availableDevicesList);

        if (listViewPairedDevices != null) {
            listViewPairedDevices.setAdapter(pairedDevicesAdapter);
        }
        if (listViewAvailableDevices != null) {
            listViewAvailableDevices.setAdapter(availableDevicesAdapter);
        }

        if (btnBluetoothOn != null) {
            btnBluetoothOn.setBackgroundColor(Color.parseColor("#4CAF50"));
            btnBluetoothOn.setTextColor(Color.WHITE);
            btnBluetoothOn.setOnClickListener(v -> {
                if (checkBluetoothPermissions()) {
                    turnOnBluetooth();
                }
            });
        }

        if (btnBluetoothOff != null) {
            btnBluetoothOff.setBackgroundColor(Color.parseColor("#F44336"));
            btnBluetoothOff.setTextColor(Color.WHITE);
            btnBluetoothOff.setOnClickListener(v -> {
                if (checkBluetoothPermissions()) {
                    turnOffBluetooth();
                }
            });
        }

        if (btnScanDevices != null) {
            btnScanDevices.setBackgroundColor(Color.parseColor("#FF9800"));
            btnScanDevices.setTextColor(Color.WHITE);
            btnScanDevices.setOnClickListener(v -> {
                if (bluetoothService == null) {
                    Toast.makeText(this, "Bluetooth service not available", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!bluetoothService.isBluetoothEnabled()) {
                    Toast.makeText(this, "Please turn ON Bluetooth first", Toast.LENGTH_SHORT).show();
                    return;
                }
                availableDevicesList.clear();
                if (availableDevicesAdapter != null) {
                    availableDevicesAdapter.notifyDataSetChanged();
                }
                if (tvAvailableDevices != null) {
                    tvAvailableDevices.setVisibility(View.GONE);
                }
                if (listViewAvailableDevices != null) {
                    listViewAvailableDevices.setVisibility(View.GONE);
                }
                bluetoothService.startDiscovery();
            });
        }

        if (listViewPairedDevices != null) {
            listViewPairedDevices.setOnItemClickListener((parent, view, position, id) -> {
                String deviceInfo = pairedDevicesList.get(position);
                if (deviceInfo.equals("No paired devices found") || deviceInfo.equals("Bluetooth is OFF")) {
                    Toast.makeText(this, "No devices to connect", Toast.LENGTH_SHORT).show();
                    return;
                }
                String deviceName = deviceInfo.split("\n")[0];
                connectToPairedDevice(deviceName);
            });
        }

        if (listViewAvailableDevices != null) {
            listViewAvailableDevices.setOnItemClickListener((parent, view, position, id) -> {
                String deviceInfo = availableDevicesList.get(position);
                if (deviceInfo.equals("No devices found")) {
                    Toast.makeText(this, "No devices to pair. Try scanning again.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String[] parts = deviceInfo.split("\n");
                if (parts.length < 2) {
                    Toast.makeText(this, "Invalid device info", Toast.LENGTH_SHORT).show();
                    return;
                }
                String deviceName = parts[0];
                String deviceAddress = parts[1];
                if (bluetoothService == null) {
                    Toast.makeText(this, "Bluetooth service not available", Toast.LENGTH_SHORT).show();
                    return;
                }
                try {
                    if (bluetoothAdapter != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                                    != PackageManager.PERMISSION_GRANTED) {
                                Toast.makeText(this, "Bluetooth connect permission required", Toast.LENGTH_SHORT).show();
                                return;
                            }
                        }
                        Set<BluetoothDevice> bondedDevices = bluetoothAdapter.getBondedDevices();
                        for (BluetoothDevice device : bondedDevices) {
                            if (device.getName() != null && device.getName().equals(deviceName)) {
                                Toast.makeText(this, "Already paired with: " + deviceName, Toast.LENGTH_SHORT).show();
                                return;
                            }
                        }
                    }
                    BluetoothDevice remoteDevice = bluetoothAdapter.getRemoteDevice(deviceAddress);
                    if (remoteDevice != null) {
                        bluetoothService.pairDevice(remoteDevice);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Pairing error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }

        refreshBluetoothUI();
    }

    private boolean checkBluetoothPermissions() {
        if (bluetoothAdapter == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            boolean hasConnect = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
            boolean hasScan = ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED;
            boolean hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
            if (!hasConnect || !hasScan || !hasLocation) {
                String[] perms = {
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.ACCESS_FINE_LOCATION
                };
                permissionLauncher.launch(perms);
                return false;
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                String[] perms = {
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                };
                permissionLauncher.launch(perms);
                return false;
            }
        }
        return true;
    }

    private void turnOnBluetooth() {
        if (bluetoothAdapter == null) return;
        try {
            if (!bluetoothAdapter.isEnabled()) {
                Intent turnOnIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                enableBluetoothLauncher.launch(turnOnIntent);
            } else {
                Toast.makeText(this, "Bluetooth is already on", Toast.LENGTH_SHORT).show();
                refreshBluetoothUI();
                updateBluetoothUI();
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Permission denied for Bluetooth operation", Toast.LENGTH_SHORT).show();
        }
    }

    private void turnOffBluetooth() {
        if (bluetoothAdapter == null) return;
        try {
            if (bluetoothAdapter.isEnabled()) {
                boolean success = bluetoothAdapter.disable();
                if (success) {
                    Toast.makeText(this, "Turning Bluetooth off...", Toast.LENGTH_SHORT).show();
                    refreshBluetoothUI();
                    updateBluetoothUI();
                } else {
                    Toast.makeText(this, "Please turn off Bluetooth from system settings", Toast.LENGTH_LONG).show();
                    Intent settingsIntent = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS);
                    startActivity(settingsIntent);
                }
            } else {
                Toast.makeText(this, "Bluetooth is already off", Toast.LENGTH_SHORT).show();
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Permission denied for Bluetooth operation", Toast.LENGTH_SHORT).show();
        }
    }

    private void refreshBluetoothUI() {
        availableDevicesList.clear();
        if (tvAvailableDevices != null) {
            tvAvailableDevices.setVisibility(View.GONE);
        }
        if (listViewAvailableDevices != null) {
            listViewAvailableDevices.setVisibility(View.GONE);
        }
        if (availableDevicesAdapter != null) {
            availableDevicesAdapter.notifyDataSetChanged();
        }
        showPairedDevices();
        updateBluetoothUI();
    }

    private void updateBluetoothUI() {
        if (isBluetoothOn()) {
            if (layoutBluetoothOff != null) layoutBluetoothOff.setVisibility(View.GONE);
            if (tvBluetoothStatus != null) {
                tvBluetoothStatus.setVisibility(View.VISIBLE);
                tvBluetoothStatus.setText("Make sure the device you want to connect to is in pairing mode.");
            }
            if (tvDiscoverableStatus != null) {
                tvDiscoverableStatus.setVisibility(View.VISIBLE);
                tvDiscoverableStatus.setText("Your phone is currently visible to nearby devices.");
            }
            showPairedDevices();
        } else {
            if (layoutBluetoothOff != null) layoutBluetoothOff.setVisibility(View.VISIBLE);
            if (tvBluetoothStatus != null) tvBluetoothStatus.setVisibility(View.GONE);
            if (tvDiscoverableStatus != null) tvDiscoverableStatus.setVisibility(View.GONE);
            pairedDevicesList.clear();
            pairedDevicesList.add("Bluetooth is OFF");
            if (pairedDevicesAdapter != null) {
                pairedDevicesAdapter.notifyDataSetChanged();
            }
            availableDevicesList.clear();
            if (availableDevicesAdapter != null) {
                availableDevicesAdapter.notifyDataSetChanged();
            }
            if (tvAvailableDevices != null) {
                tvAvailableDevices.setVisibility(View.GONE);
            }
            if (listViewAvailableDevices != null) {
                listViewAvailableDevices.setVisibility(View.GONE);
            }
        }
    }

    private void showPairedDevices() {
        if (!isBluetoothOn()) {
            pairedDevicesList.clear();
            pairedDevicesList.add("Bluetooth is OFF");
            if (pairedDevicesAdapter != null) {
                pairedDevicesAdapter.notifyDataSetChanged();
            }
            return;
        }
        pairedDevicesList.clear();
        if (bluetoothAdapter != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                            != PackageManager.PERMISSION_GRANTED) {
                        pairedDevicesList.add("Permission required");
                        if (pairedDevicesAdapter != null) {
                            pairedDevicesAdapter.notifyDataSetChanged();
                        }
                        return;
                    }
                }
                Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
                if (pairedDevices.isEmpty()) {
                    pairedDevicesList.add("No paired devices found");
                } else {
                    for (BluetoothDevice device : pairedDevices) {
                        String deviceName = device.getName() != null ? device.getName() : "Unknown";
                        pairedDevicesList.add(deviceName + "\n" + device.getAddress());
                    }
                }
            } catch (SecurityException e) {
                pairedDevicesList.add("Permission denied");
            }
        }
        if (pairedDevicesAdapter != null) {
            pairedDevicesAdapter.notifyDataSetChanged();
        }
    }

    private void connectToPairedDevice(String deviceName) {
        if (bluetoothAdapter == null || bluetoothService == null) {
            Toast.makeText(this, "Bluetooth not available", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                        != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Bluetooth connect permission required", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
            for (BluetoothDevice device : pairedDevices) {
                if (device.getName().equals(deviceName)) {
                    bluetoothService.connectToDevice(device);
                    isBluetoothConnected = true;
                    Toast.makeText(this, "Connecting to: " + deviceName, Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            Toast.makeText(this, "Device not found", Toast.LENGTH_SHORT).show();
        } catch (SecurityException e) {
            Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isBluetoothOn() {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled();
    }

    private void requestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            String[] perms = {
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.ACCESS_FINE_LOCATION
            };
            ArrayList<String> missingPerms = new ArrayList<>();
            for (String perm : perms) {
                if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                    missingPerms.add(perm);
                }
            }
            if (!missingPerms.isEmpty()) {
                ActivityCompat.requestPermissions(this, missingPerms.toArray(new String[0]), 100);
            }
        }
    }

    // ============ PERMISSION METHODS ============
    private void requestAllPermissions() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions = new String[]{
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.POST_NOTIFICATIONS,
                    Manifest.permission.CAMERA,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.READ_CONTACTS
            };
        } else {
            permissions = new String[]{
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.READ_PHONE_STATE,
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.CAMERA,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.READ_CONTACTS
            };
        }
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, permissions, 200);
                break;
            }
        }
    }

    // ============ CONTACT NAME LOOKUP (CACHED) ============
    private String getContactName(String phoneNumber) {
        if (TextUtils.isEmpty(phoneNumber)) return phoneNumber;

        if (contactNameCache.containsKey(phoneNumber)) {
            return contactNameCache.get(phoneNumber);
        }

        String name = null;
        try {
            String normalized = phoneNumber.replaceAll("[\\s\\-()]", "");
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(normalized));
            String[] projection = {ContactsContract.PhoneLookup.DISPLAY_NAME};
            Cursor cursor = getContentResolver().query(uri, projection, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int nameIndex = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME);
                if (nameIndex != -1) {
                    name = cursor.getString(nameIndex);
                }
                cursor.close();
            }
        } catch (SecurityException e) {
            // Permission not granted – ignore
        }
        if (TextUtils.isEmpty(name)) name = phoneNumber;
        contactNameCache.put(phoneNumber, name);
        return name;
    }

    // ============ CALL STATUS HELPERS ============
    private void updateCallStatus(String status, int color) {
        runOnUiThread(() -> {
            tvCallStatus.setText(status);
            tvCallStatus.setTextColor(color);
            tvCallStatus.setVisibility(View.VISIBLE);
            if ("Call Ended".equals(status) || "Call Ended (Unanswered)".equals(status)) {
                mainHandler.postDelayed(() -> tvCallStatus.setVisibility(View.GONE), 5000);
            }
        });
    }

    private void hideCallStatus() {
        runOnUiThread(() -> tvCallStatus.setVisibility(View.GONE));
    }

    // ============ PHONE UI SETUP ============
    private void setupPhoneUI() {
        layoutKeypad.setOnClickListener(v -> showDialPad());
        layoutCallLogs.setOnClickListener(v -> {
            loadCallHistory();
            syncSystemCallLogs();
        });
        layoutContacts.setOnClickListener(v -> openContactsPicker());

        ivFilter.setOnClickListener(v -> Toast.makeText(this, "Filter clicked", Toast.LENGTH_SHORT).show());
        ivSearch.setOnClickListener(v -> Toast.makeText(this, "Search clicked", Toast.LENGTH_SHORT).show());
        ivOverflow.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, v);
            popup.getMenu().add("Clear all");
            popup.getMenu().add("Refresh");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getTitle().equals("Clear all")) {
                    Toast.makeText(this, "Clear all clicked", Toast.LENGTH_SHORT).show();
                } else if (item.getTitle().equals("Refresh")) {
                    loadCallHistory();
                    syncSystemCallLogs();
                }
                return true;
            });
            popup.show();
        });

        loadCallHistory();
        syncSystemCallLogs();
    }

    // ============ SYSTEM CALL LOG SYNC ============
    private void syncSystemCallLogs() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CALL_LOG},
                    READ_CALL_LOG_REQUEST);
            return;
        }

        executorService.execute(() -> {
            SharedPreferences prefs = getSharedPreferences(PREF_CALL_SYNC, MODE_PRIVATE);
            long lastSync = prefs.getLong(KEY_LAST_SYNC_TIME, 0L);

            Cursor cursor = null;
            try {
                String[] projection = {CallLog.Calls.NUMBER, CallLog.Calls.TYPE,
                        CallLog.Calls.DURATION, CallLog.Calls.DATE};
                String selection = CallLog.Calls.DATE + " > ?";
                String[] selectionArgs = {String.valueOf(lastSync)};
                String order = CallLog.Calls.DATE + " ASC";

                cursor = getContentResolver().query(
                        CallLog.Calls.CONTENT_URI,
                        projection,
                        selection,
                        selectionArgs,
                        order
                );

                long maxDate = lastSync;
                int inserted = 0;

                if (cursor != null && cursor.moveToFirst()) {
                    do {
                        String number = cursor.getString(0);
                        int type = cursor.getInt(1);
                        long duration = cursor.getLong(2);
                        long dateMillis = cursor.getLong(3);

                        String status;
                        if (type == CallLog.Calls.INCOMING_TYPE) status = "incoming";
                        else if (type == CallLog.Calls.OUTGOING_TYPE) status = "outgoing";
                        else status = "missed";

                        if (!databaseHelper.callExists(currentUserEmail, number, dateMillis)) {
                            databaseHelper.insertCallLog(currentUserEmail, number, "", duration, status, dateMillis);
                            inserted++;
                        }

                        if (dateMillis > maxDate) maxDate = dateMillis;
                    } while (cursor.moveToNext());
                }

                if (maxDate > lastSync) {
                    prefs.edit().putLong(KEY_LAST_SYNC_TIME, maxDate).apply();
                    Log.d("CallSync", "Inserted " + inserted + " new logs");
                }

                mainHandler.post(() -> {
                    if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
                        loadCallHistory();
                    }
                });

            } catch (SecurityException e) {
                Log.e("CallSync", "Permission denied", e);
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (cursor != null) cursor.close();
            }
        });
    }

    // ============ LOAD CALL HISTORY ============
    private void loadCallHistory() {
        callLogList.clear();
        Cursor cursor = databaseHelper.getCallLogs(currentUserEmail);
        if (cursor != null && cursor.moveToFirst()) {
            int idIndex = cursor.getColumnIndex("id");
            int numberIndex = cursor.getColumnIndex("recipient_number");
            int statusIndex = cursor.getColumnIndex("call_status");
            int durationIndex = cursor.getColumnIndex("call_duration");
            int timestampIndex = cursor.getColumnIndex("call_timestamp");

            if (idIndex == -1 || numberIndex == -1 || statusIndex == -1 || durationIndex == -1 || timestampIndex == -1) {
                cursor.close();
                return;
            }

            do {
                long id = cursor.getLong(idIndex);
                String number = cursor.getString(numberIndex);
                String status = cursor.getString(statusIndex);
                long duration = cursor.getLong(durationIndex);
                long timestamp = cursor.getLong(timestampIndex);

                String displayName = getContactName(number);

                String displayStatus = status;
                if ("incoming".equalsIgnoreCase(status)) displayStatus = "Incoming";
                else if ("outgoing".equalsIgnoreCase(status)) displayStatus = "Outgoing";
                else if ("missed".equalsIgnoreCase(status)) displayStatus = "Missed";

                callLogList.add(new CallLogItem(id, number, displayName, displayStatus, duration, timestamp));
            } while (cursor.moveToNext());
            cursor.close();
        }
        clearSelection();
        callLogAdapter.notifyDataSetChanged();
        if (callLogList.isEmpty()) {
            Toast.makeText(this, "No call logs found", Toast.LENGTH_SHORT).show();
        }
    }

    // ============ DELETE SELECTED CALL LOG ============
    private void deleteSelectedCallLog() {
        if (selectedPosition == -1 || selectedPosition >= callLogList.size()) {
            Toast.makeText(this, "No item selected", Toast.LENGTH_SHORT).show();
            return;
        }

        CallLogItem item = callLogList.get(selectedPosition);
        new AlertDialog.Builder(this)
                .setTitle("Delete Call Log")
                .setMessage("Delete call log for " + item.name + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted = databaseHelper.deleteCallLogById(item.id);
                    if (deleted) {
                        callLogList.remove(selectedPosition);
                        clearSelection();
                        callLogAdapter.notifyDataSetChanged();
                        Toast.makeText(this, "Call log deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    clearSelection();
                    callLogAdapter.notifyDataSetChanged();
                })
                .show();
    }

    private void clearSelection() {
        selectedPosition = -1;
        if (btnDeleteCallLog != null) {
            btnDeleteCallLog.setVisibility(View.GONE);
        }
        for (CallLogItem item : callLogList) {
            item.isSelected = false;
        }
    }

    // ============ CUSTOM CALL LOG ADAPTER ============
    private class CallLogAdapter extends ArrayAdapter<CallLogItem> {
        private LayoutInflater inflater;

        CallLogAdapter() {
            super(MainActivity.this, 0, callLogList);
            inflater = LayoutInflater.from(MainActivity.this);
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;
            if (convertView == null) {
                convertView = inflater.inflate(R.layout.item_call_log_new, parent, false);
                holder = new ViewHolder();
                holder.ivIcon = convertView.findViewById(R.id.ivCallIcon);
                holder.tvHD = convertView.findViewById(R.id.tvHD);
                holder.tvName = convertView.findViewById(R.id.tvCallLogName);
                holder.tvTime = convertView.findViewById(R.id.tvCallLogTime);
                holder.tvDetails = convertView.findViewById(R.id.tvCallLogDetails);
                holder.detailsContainer = convertView.findViewById(R.id.detailsContainer);
                convertView.setTag(holder);
            } else {
                holder = (ViewHolder) convertView.getTag();
            }

            CallLogItem item = callLogList.get(position);

            SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());
            String timeStr = timeFormat.format(new Date(item.timestamp));

            holder.tvName.setText(item.name);
            holder.tvTime.setText(timeStr);

            if (item.isSelected) {
                convertView.setBackgroundColor(Color.parseColor("#E3F2FD"));
            } else {
                convertView.setBackgroundColor(Color.TRANSPARENT);
            }

            if ("Missed".equals(item.status)) {
                holder.ivIcon.setImageResource(R.drawable.ic_call_incoming_green);
                holder.ivIcon.setColorFilter(Color.RED);
                holder.tvHD.setVisibility(View.GONE);
            } else if ("Outgoing".equals(item.status)) {
                holder.ivIcon.setImageResource(R.drawable.ic_call_outgoing_green);
                holder.ivIcon.clearColorFilter();
                holder.tvHD.setVisibility(View.VISIBLE);
            } else if ("Incoming".equals(item.status)) {
                holder.ivIcon.setImageResource(R.drawable.ic_call_incoming_green);
                holder.ivIcon.clearColorFilter();
                holder.tvHD.setVisibility(View.GONE);
            }

            String details = "Number: " + item.number + "\nStatus: " + item.status + "\nDuration: " + item.duration + "s\nTime: " +
                    new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date(item.timestamp));
            holder.tvDetails.setText(details);

            convertView.setOnClickListener(v -> {
                item.isExpanded = !item.isExpanded;
                notifyDataSetChanged();
            });

            convertView.setOnLongClickListener(v -> {
                for (CallLogItem otherItem : callLogList) {
                    otherItem.isSelected = false;
                }
                item.isSelected = true;
                selectedPosition = position;
                if (btnDeleteCallLog != null) {
                    btnDeleteCallLog.setVisibility(View.VISIBLE);
                }
                notifyDataSetChanged();
                Toast.makeText(MainActivity.this, "Selected: " + item.name, Toast.LENGTH_SHORT).show();
                return true;
            });

            if (item.isExpanded) {
                holder.detailsContainer.setVisibility(View.VISIBLE);
            } else {
                holder.detailsContainer.setVisibility(View.GONE);
            }

            return convertView;
        }

        class ViewHolder {
            ImageView ivIcon;
            TextView tvHD, tvName, tvTime, tvDetails;
            LinearLayout detailsContainer;
        }
    }

    // ============ OPEN CONTACTS PICKER ============
    private void openContactsPicker() {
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

    // ============ DIAL PAD ============
    private void showDialPad() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_make_call, null);
        builder.setView(view);
        builder.setCancelable(false);

        AlertDialog dialog = builder.create();
        dialog.show();

        EditText numberDisplay = view.findViewById(R.id.dialNumberDisplay);

        LinearLayout layout1 = view.findViewById(R.id.btnDial1);
        LinearLayout layout2 = view.findViewById(R.id.btnDial2);
        LinearLayout layout3 = view.findViewById(R.id.btnDial3);
        LinearLayout layout4 = view.findViewById(R.id.btnDial4);
        LinearLayout layout5 = view.findViewById(R.id.btnDial5);
        LinearLayout layout6 = view.findViewById(R.id.btnDial6);
        LinearLayout layout7 = view.findViewById(R.id.btnDial7);
        LinearLayout layout8 = view.findViewById(R.id.btnDial8);
        LinearLayout layout9 = view.findViewById(R.id.btnDial9);
        LinearLayout layoutStar = view.findViewById(R.id.btnDialStar);
        LinearLayout layout0 = view.findViewById(R.id.btnDial0);
        LinearLayout layoutHash = view.findViewById(R.id.btnDialHash);

        TextView deleteBtn = view.findViewById(R.id.btnDialDelete);
        TextView cancelBtn = view.findViewById(R.id.btnDialCancel);
        Button callBtn = view.findViewById(R.id.btnDialCall);

        layout1.setOnClickListener(v -> numberDisplay.append("1"));
        layout2.setOnClickListener(v -> numberDisplay.append("2"));
        layout3.setOnClickListener(v -> numberDisplay.append("3"));
        layout4.setOnClickListener(v -> numberDisplay.append("4"));
        layout5.setOnClickListener(v -> numberDisplay.append("5"));
        layout6.setOnClickListener(v -> numberDisplay.append("6"));
        layout7.setOnClickListener(v -> numberDisplay.append("7"));
        layout8.setOnClickListener(v -> numberDisplay.append("8"));
        layout9.setOnClickListener(v -> numberDisplay.append("9"));
        layoutStar.setOnClickListener(v -> numberDisplay.append("*"));
        layout0.setOnClickListener(v -> numberDisplay.append("0"));
        layoutHash.setOnClickListener(v -> numberDisplay.append("#"));

        deleteBtn.setOnClickListener(v -> {
            String text = numberDisplay.getText().toString();
            if (!text.isEmpty()) {
                numberDisplay.setText(text.substring(0, text.length() - 1));
            }
        });

        callBtn.setOnClickListener(v -> {
            String number = numberDisplay.getText().toString().trim();
            if (!TextUtils.isEmpty(number)) {
                dialog.dismiss();
                currentCallNumber = number;
                currentCallStatus = "outgoing";
                callStartTime = System.currentTimeMillis();
                isCallAnswered = false;
                initiatePhoneCall(number);
            } else {
                Toast.makeText(MainActivity.this, "Please enter a number", Toast.LENGTH_SHORT).show();
            }
        });

        cancelBtn.setOnClickListener(v -> dialog.dismiss());
    }

    // ============ PHONE STATE LISTENER ============
    private void setupPhoneStateListener() {
        phoneStateListener = new PhoneStateListener() {
            @Override
            public void onCallStateChanged(int state, String phoneNumber) {
                super.onCallStateChanged(state, phoneNumber);

                switch (state) {
                    case TelephonyManager.CALL_STATE_RINGING:
                        currentCallNumber = phoneNumber;
                        currentCallStatus = "incoming";
                        callStartTime = System.currentTimeMillis();
                        isCallAnswered = false;
                        updateCallStatus("Incoming Call...", Color.BLUE);
                        break;

                    case TelephonyManager.CALL_STATE_OFFHOOK:
                        if (callStartTime == 0) {
                            callStartTime = System.currentTimeMillis();
                        }
                        if (!isCallAnswered) {
                            isCallAnswered = true;
                            updateCallStatus("Call in Progress", Color.GREEN);
                        }
                        break;

                    case TelephonyManager.CALL_STATE_IDLE:
                        if ("outgoing".equals(currentCallStatus) && !isCallAnswered) {
                            updateCallStatus("Call Ended (Unanswered)", Color.RED);
                        } else {
                            updateCallStatus("Call Ended", Color.RED);
                        }

                        mainHandler.postDelayed(() -> {
                            logLatestSystemCall();
                            if (TextUtils.isEmpty(currentCallNumber)) {
                                logCallFromListener();
                            }
                            syncSystemCallLogs();
                            if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
                                loadCallHistory();
                            }
                        }, 500);

                        callStartTime = 0;
                        currentCallNumber = "";
                        currentCallStatus = "";
                        isCallAnswered = false;
                        break;
                }
            }
        };
    }

    // ============ LOG LATEST SYSTEM CALL ============
    private void logLatestSystemCall() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        executorService.execute(() -> {
            Cursor cursor = null;
            try {
                cursor = getContentResolver().query(
                        CallLog.Calls.CONTENT_URI,
                        new String[]{CallLog.Calls.NUMBER, CallLog.Calls.TYPE,
                                CallLog.Calls.DURATION, CallLog.Calls.DATE},
                        null, null,
                        CallLog.Calls.DATE + " DESC"
                );
                if (cursor != null && cursor.moveToFirst()) {
                    String number = cursor.getString(0);
                    int type = cursor.getInt(1);
                    long duration = cursor.getLong(2);
                    long timestamp = cursor.getLong(3);
                    String status;
                    if (type == CallLog.Calls.INCOMING_TYPE) status = "incoming";
                    else if (type == CallLog.Calls.OUTGOING_TYPE) status = "outgoing";
                    else status = "missed";
                    if (!TextUtils.isEmpty(number) && !databaseHelper.callExists(currentUserEmail, number, timestamp)) {
                        databaseHelper.insertCallLog(currentUserEmail, number, "", duration, status, timestamp);
                        mainHandler.post(() -> {
                            toast("Call logged");
                            if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
                                loadCallHistory();
                            }
                        });
                        SharedPreferences prefs = getSharedPreferences(PREF_CALL_SYNC, MODE_PRIVATE);
                        long last = prefs.getLong(KEY_LAST_SYNC_TIME, 0L);
                        if (timestamp > last) {
                            prefs.edit().putLong(KEY_LAST_SYNC_TIME, timestamp).apply();
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (cursor != null) cursor.close();
            }
        });
    }

    // ============ LOG CALL FROM LISTENER (FALLBACK) ============
    private void logCallFromListener() {
        String number = currentCallNumber;
        String status = currentCallStatus;
        long duration = (callStartTime > 0) ? (System.currentTimeMillis() - callStartTime) / 1000 : 0;
        if (TextUtils.isEmpty(number)) return;
        if ("incoming".equalsIgnoreCase(status) && duration == 0) {
            status = "missed";
        }
        long timestamp = System.currentTimeMillis();
        boolean inserted = databaseHelper.insertCallLog(currentUserEmail, number, "", duration, status, timestamp);
        if (inserted) {
            mainHandler.post(() -> {
                toast("Call logged (listener)");
                if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
                    loadCallHistory();
                }
            });
        }
        callStartTime = 0;
        currentCallNumber = "";
        currentCallStatus = "";
        isCallAnswered = false;
    }

    // ============ START CALL MONITORING ============
    private void startCallMonitoring() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Phone State permission required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (telephonyManager != null && phoneStateListener != null) {
            telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_CALL_STATE);
        }
    }

    private void stopCallMonitoring() {
        if (telephonyManager != null && phoneStateListener != null) {
            telephonyManager.listen(phoneStateListener, PhoneStateListener.LISTEN_NONE);
        }
    }

    // ============ PHONE CALL METHODS ============
    private void initiatePhoneCall(String phoneNumber) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE},
                    PHONE_CALL_PERMISSION_REQUEST);
            pendingPhoneNumber = phoneNumber;
            return;
        }
        performPhoneCall(phoneNumber);
    }

    private void performPhoneCall(String phoneNumber) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Call permission not granted", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(callIntent);
            updateCallStatus("Calling...", Color.BLUE);
        } catch (SecurityException e) {
            Toast.makeText(this, "Permission denied for phone call", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to make call: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    // ============ IMAGE EDITOR METHODS ============
    private void showImageSourceDialog() {
        String[] options = {"📷 Take Photo from Camera", "🖼️ Choose from Gallery"};

        new AlertDialog.Builder(this)
                .setTitle("Select Image Source")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        openCameraForImage();
                    } else {
                        openGalleryForImage();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openCameraForImage() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, 300);
            return;
        }

        try {
            String timeStamp = String.valueOf(System.currentTimeMillis());
            String imageFileName = "IMG_" + timeStamp + ".jpg";

            File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (storageDir != null && !storageDir.exists()) {
                storageDir.mkdirs();
            }

            File imageFile = new File(storageDir, imageFileName);

            cameraImageUri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", imageFile);

            Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);
            cameraIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            if (cameraIntent.resolveActivity(getPackageManager()) != null) {
                startActivityForResult(cameraIntent, CAMERA_IMAGE_REQUEST);
            } else {
                Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to open camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void openGalleryForImage() {
        if (btnSelectImage != null) {
            btnSelectImage.setVisibility(View.VISIBLE);
        }
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    private void resetImageEditor() {
        originalBitmap = null;
        currentBitmap = null;

        originalBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.ic_launcher_foreground);
        if (originalBitmap != null) {
            currentBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true);
            if (imageViewEditor != null) {
                imageViewEditor.setImageBitmap(currentBitmap);
            }
        }

        if (seekBarBrightness != null) {
            seekBarBrightness.setProgress(50);
        }
        if (seekBarContrast != null) {
            seekBarContrast.setProgress(50);
        }

        brightnessValue = 0;
        contrastValue = 1.0f;

        if (btnSelectImage != null) {
            btnSelectImage.setVisibility(View.VISIBLE);
        }

        if (tvBrightnessValue != null) {
            tvBrightnessValue.setText("0%");
        }
        if (tvContrastValue != null) {
            tvContrastValue.setText("1.0x");
        }
    }

    private void setupImageEditorUI() {
        if (originalBitmap == null) {
            originalBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.ic_launcher_foreground);
            if (originalBitmap != null) {
                currentBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true);
                if (imageViewEditor != null) {
                    imageViewEditor.setImageBitmap(currentBitmap);
                }
            }
        }
    }

    private void closeImageEditor() {
        hideAllLayouts();
        if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
        if (fabAddNote != null) fabAddNote.show();
    }

    private void cropImage() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            CropImageHelper.setBitmap(currentBitmap);
            Intent cropIntent = new Intent(this, CropActivity.class);
            startActivityForResult(cropIntent, CROP_IMAGE_REQUEST);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to start crop: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void loadImageFromUri(Uri imageUri) {
        try {
            // Get image dimensions without loading full bitmap
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            InputStream is = getContentResolver().openInputStream(imageUri);
            BitmapFactory.decodeStream(is, null, options);
            if (is != null) is.close();

            int imageWidth = options.outWidth;
            int imageHeight = options.outHeight;

            // Target max size (1024x1024 is enough for editing)
            int maxSize = 1024;
            int sampleSize = 1;
            while (imageWidth / sampleSize > maxSize || imageHeight / sampleSize > maxSize) {
                sampleSize *= 2;
            }

            // Decode with calculated sample size
            options.inJustDecodeBounds = false;
            options.inSampleSize = sampleSize;
            options.inPreferredConfig = Bitmap.Config.RGB_565; // lower memory

            is = getContentResolver().openInputStream(imageUri);
            originalBitmap = BitmapFactory.decodeStream(is, null, options);
            if (is != null) is.close();

            if (originalBitmap == null) {
                Toast.makeText(this, "Failed to decode image", Toast.LENGTH_SHORT).show();
                return;
            }

            currentBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true);
            if (imageViewEditor != null) {
                imageViewEditor.setImageBitmap(currentBitmap);
            }
            if (btnSelectImage != null) {
                btnSelectImage.setVisibility(View.GONE);
            }
            Toast.makeText(this, "✅ Image loaded successfully!", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "❌ Failed to load image", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            loadImageFromUri(imageUri);

        } else if (requestCode == CAMERA_IMAGE_REQUEST && resultCode == RESULT_OK) {
            if (cameraImageUri != null) {
                loadImageFromUri(cameraImageUri);
            } else {
                Toast.makeText(this, "Failed to capture image", Toast.LENGTH_SHORT).show();
            }

        } else if (requestCode == CROP_IMAGE_REQUEST && resultCode == RESULT_OK) {
            try {
                Bitmap croppedBitmap = CropImageHelper.getBitmap();
                if (croppedBitmap != null) {
                    currentBitmap = croppedBitmap.copy(Bitmap.Config.ARGB_8888, true);
                    if (imageViewEditor != null) {
                        imageViewEditor.setImageBitmap(currentBitmap);
                    }
                    Toast.makeText(this, "✅ Image cropped successfully!", Toast.LENGTH_SHORT).show();
                }
                CropImageHelper.clear();
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "❌ Failed to crop image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveImage() {
        if (currentBitmap == null) {
            Toast.makeText(this, "No image to save!", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            String fileName = "edited_image_" + System.currentTimeMillis() + ".png";
            File storageDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
            if (!storageDir.exists()) {
                storageDir.mkdirs();
            }
            File imageFile = new File(storageDir, fileName);

            FileOutputStream fos = new FileOutputStream(imageFile);
            currentBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES);

                Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    currentBitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
                    if (out != null) {
                        out.close();
                    }
                }
            } else {
                MediaStore.Images.Media.insertImage(getContentResolver(), imageFile.getAbsolutePath(), fileName, null);
            }

            Toast.makeText(this, "✅ Image saved!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "❌ Failed to save image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void applyBrightnessSlider() {
        if (currentBitmap == null) return;

        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);

        int brightness = (int)(brightnessValue * 100);

        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);

                r = Math.min(255, Math.max(0, r + brightness));
                g = Math.min(255, Math.max(0, g + brightness));
                b = Math.min(255, Math.max(0, b + brightness));

                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }

        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
    }

    private void applyContrastSlider() {
        if (currentBitmap == null) return;

        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);

        float contrast = contrastValue;

        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);

                r = Math.min(255, Math.max(0, (int)((r - 128) * contrast + 128)));
                g = Math.min(255, Math.max(0, (int)((g - 128) * contrast + 128)));
                b = Math.min(255, Math.max(0, (int)((b - 128) * contrast + 128)));

                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }

        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
    }

    private void applyGrayscale() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);
                int gray = (int)(0.33 * r + 0.59 * g + 0.11 * b);
                result.setPixel(i, j, Color.argb(a, gray, gray, gray));
            }
        }
        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
        toast("✅ Grayscale applied");
    }

    private void applyBrightness() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        int brightnessVal = 80;
        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);
                r = Math.min(255, r + brightnessVal);
                g = Math.min(255, g + brightnessVal);
                b = Math.min(255, b + brightnessVal);
                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }
        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
        toast("✅ Brightness applied");
    }

    private void applyDarkness() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        int darkVal = 80;
        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);
                r = Math.max(0, r - darkVal);
                g = Math.max(0, g - darkVal);
                b = Math.max(0, b - darkVal);
                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }
        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
        toast("✅ Darkness applied");
    }

    private void applyRedEffect() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);
                r = Math.min(255, r + 100);
                g = Math.max(0, g - 30);
                b = Math.max(0, b - 30);
                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }
        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
        toast("✅ Red filter applied");
    }

    private void applyGreenEffect() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);
                r = Math.max(0, r - 30);
                g = Math.min(255, g + 100);
                b = Math.max(0, b - 30);
                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }
        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
        toast("✅ Green filter applied");
    }

    private void applyBlueEffect() {
        if (currentBitmap == null) {
            Toast.makeText(this, "Please select an image first!", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap result = Bitmap.createBitmap(currentBitmap.getWidth(),
                currentBitmap.getHeight(),
                Bitmap.Config.ARGB_8888);
        for (int i = 0; i < currentBitmap.getWidth(); i++) {
            for (int j = 0; j < currentBitmap.getHeight(); j++) {
                int pixel = currentBitmap.getPixel(i, j);
                int r = Color.red(pixel);
                int g = Color.green(pixel);
                int b = Color.blue(pixel);
                int a = Color.alpha(pixel);
                r = Math.max(0, r - 30);
                g = Math.max(0, g - 30);
                b = Math.min(255, b + 100);
                result.setPixel(i, j, Color.argb(a, r, g, b));
            }
        }
        currentBitmap = result;
        if (imageViewEditor != null) {
            imageViewEditor.setImageBitmap(currentBitmap);
        }
        toast("✅ Blue filter applied");
    }

    private void resetImage() {
        if (originalBitmap != null) {
            currentBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true);
            if (imageViewEditor != null) {
                imageViewEditor.setImageBitmap(currentBitmap);
            }
            if (seekBarBrightness != null) seekBarBrightness.setProgress(50);
            if (seekBarContrast != null) seekBarContrast.setProgress(50);
            brightnessValue = 0;
            contrastValue = 1.0f;
            if (btnSelectImage != null) {
                btnSelectImage.setVisibility(View.GONE);
            }
            Toast.makeText(this, "✅ Reset to original", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "No image to reset", Toast.LENGTH_SHORT).show();
        }
    }

    // ============ ON REQUEST PERMISSIONS RESULT ============
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        // Handle phone call permission
        if (requestCode == PHONE_CALL_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (pendingPhoneNumber != null) {
                    performPhoneCall(pendingPhoneNumber);
                    pendingPhoneNumber = null;
                }
                Toast.makeText(this, "Phone call permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Phone call permission denied", Toast.LENGTH_SHORT).show();
            }
        }

        // Handle phone state permission
        if (requestCode == PHONE_STATE_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Phone State permission granted", Toast.LENGTH_SHORT).show();
                startCallMonitoring();
            } else {
                Toast.makeText(this, "Phone State permission required for call monitoring", Toast.LENGTH_LONG).show();
            }
        }

        // Handle camera permission for image editor (requestCode = 300)
        if (requestCode == 300) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCameraForImage();
            } else {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            }
        }

        // Handle other permissions (READ_CONTACTS, etc.) – you can add more if needed
        if (requestCode == CONTACT_PICKER_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openContactsPicker();
            } else {
                Toast.makeText(this, "Contacts permission required", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ============ NOTIFICATION METHODS ============
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        updateNotificationBadge(menu);
        return true;
    }

    private void updateNotificationBadge(Menu menu) {
        MenuItem item = menu.findItem(R.id.action_notifications);
        if (item == null) return;

        SharedPreferences prefs = getSharedPreferences("Notifications", MODE_PRIVATE);
        String json = prefs.getString("notifications_list", "[]");
        int count = 0;
        try {
            JSONArray array = new JSONArray(json);
            count = array.length();
        } catch (JSONException e) {
            e.printStackTrace();
        }

        item.setIcon(R.drawable.ic_bell_white);

        if (count > 0) {
            item.setTitle(String.valueOf(count));
        } else {
            item.setTitle("");
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_notifications) {
            showNotificationDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showNotificationDialog() {
        SharedPreferences prefs = getSharedPreferences("Notifications", MODE_PRIVATE);
        String json = prefs.getString("notifications_list", "[]");
        ArrayList<String> notificationsList = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                notificationsList.add(array.getString(i));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

        if (notificationsList.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("🔔 Notifications")
                    .setMessage("No notifications yet.\nCreate a note to see one here.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String[] notifications = notificationsList.toArray(new String[0]);

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🔔 Notifications (" + notifications.length + ")");
        builder.setItems(notifications, (dialog, which) -> {
            Toast.makeText(MainActivity.this, notifications[which], Toast.LENGTH_SHORT).show();
        });
        builder.setNeutralButton("Clear all", (dialog, which) -> {
            clearAllNotifications();
            showNotificationDialog();
        });
        builder.setPositiveButton("Close", null);
        builder.setCancelable(true);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void clearAllNotifications() {
        SharedPreferences prefs = getSharedPreferences("Notifications", MODE_PRIVATE);
        prefs.edit().putString("notifications_list", "[]").apply();
        Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show();
        invalidateOptionsMenu();
    }

    // ============ FOLDER AND NOTE METHODS ============
    private void loadFolders() {
        Cursor c = null;
        try {
            c = databaseHelper.getUserFolders(currentUserEmail);
            foldersList.clear();
            if (c != null) {
                while (c.moveToNext()) {
                    foldersList.add(c.getString(1));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (c != null) c.close();
        }

        if (navigationView != null) {
            MenuItem foldersItem = navigationView.getMenu().findItem(R.id.nav_folders);
            if (foldersItem != null) {
                foldersItem.setOnMenuItemClickListener(item -> {
                    showFoldersDialog();
                    drawerLayout.closeDrawers();
                    return true;
                });
            }
        }
    }

    private void showFoldersDialog() {
        if (foldersList.isEmpty()) { toast("No folders found"); return; }
        String[] arr = foldersList.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Select Folder")
                .setItems(arr, (d, which) -> {
                    currentFolder = arr[which];
                    currentView = "all_notes";
                    if (tvCurrentFolder != null) tvCurrentFolder.setText(currentFolder);
                    loadNotes(currentFolder);
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void showAddFolderDialog() {
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Add New Folder");
        final EditText input = new EditText(this);
        input.setHint("Folder name");
        b.setView(input);
        b.setPositiveButton("Create", (d, w) -> {
            String name = input.getText().toString().trim();
            if (!TextUtils.isEmpty(name)) {
                if (databaseHelper.addFolder(name, currentUserEmail)) {
                    toast("Folder created: " + name);
                    loadFolders();
                } else toast("Folder already exists!");
            }
        });
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    private void loadNotes(String folder) {
        Cursor c = null;
        try {
            c = databaseHelper.getUserNotes(currentUserEmail, folder, "all");
            if (c == null || c.getCount() == 0) {
                listViewNotes.setAdapter(null);
                return;
            }
            noteAdapter = new NoteAdapter(this, c);
            listViewNotes.setAdapter(noteAdapter);
        } catch (Exception e) {
            e.printStackTrace();
            toast("Error loading notes: " + e.getMessage());
            listViewNotes.setAdapter(null);
        }
    }

    private void loadTrashNotes() {
        Cursor c = null;
        try {
            c = databaseHelper.getTrashNotes(currentUserEmail);
            if (c == null || c.getCount() == 0) {
                listViewNotes.setAdapter(null);
                return;
            }
            noteAdapter = new NoteAdapter(this, c);
            listViewNotes.setAdapter(noteAdapter);
        } catch (Exception e) {
            e.printStackTrace();
            toast("Error loading trash notes");
            listViewNotes.setAdapter(null);
        }
    }

    private void searchNotes(String query) {
        Cursor c = null;
        try {
            c = databaseHelper.searchNotes(currentUserEmail, query);
            if (c == null || c.getCount() == 0) {
                listViewNotes.setAdapter(null);
                return;
            }
            noteAdapter = new NoteAdapter(this, c);
            listViewNotes.setAdapter(noteAdapter);
        } catch (Exception e) {
            e.printStackTrace();
            toast("Search error");
            listViewNotes.setAdapter(null);
        }
    }

    // ============ LOGOUT ============
    private void logout() {
        getSharedPreferences("NotesApp", MODE_PRIVATE).edit().clear().apply();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
        toast("Logged out");
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        try {
            if (currentView.equals("trash")) {
                loadTrashNotes();
            } else {
                loadNotes(currentFolder);
            }
            View header = navigationView.getHeaderView(0);
            if (header != null) {
                ImageView ivProfile = header.findViewById(R.id.nav_header_image);
                byte[] profilePic = UserSession.getInstance().getProfileImage();
                if (profilePic != null && profilePic.length > 0) {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(profilePic, 0, profilePic.length);
                    ivProfile.setImageBitmap(bitmap);
                }
            }
            invalidateOptionsMenu();

            new Thread(() -> {
                databaseHelper.deleteExpiredSmsVerifications();
                databaseHelper.deleteOldCallLogs(30);
            }).start();

            if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
                loadCallHistory();
                syncSystemCallLogs();
            }
        } catch (Exception e) {
            e.printStackTrace();
            toast("Refresh error");
        }
        if (bluetoothLayout != null && bluetoothLayout.getVisibility() == View.VISIBLE) {
            refreshBluetoothUI();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopCallMonitoring();
        if (bluetoothService != null) {
            bluetoothService.disconnect();
            bluetoothService.cleanup();
        }
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    // ======================= BACK BUTTON CONFIRMATION =======================
    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
            return;
        }

        if (phoneLayout != null && phoneLayout.getVisibility() == View.VISIBLE) {
            hideAllLayouts();
            if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
            if (fabAddNote != null) fabAddNote.show();
            if (searchView != null) searchView.setVisibility(View.VISIBLE);
            if (tvCurrentFolder != null) tvCurrentFolder.setText(currentFolder);
            loadNotes(currentFolder);
            return;
        }

        if (bluetoothLayout != null && bluetoothLayout.getVisibility() == View.VISIBLE) {
            hideAllLayouts();
            if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
            if (fabAddNote != null) fabAddNote.show();
            if (searchView != null) searchView.setVisibility(View.VISIBLE);
            if (tvCurrentFolder != null) tvCurrentFolder.setText(currentFolder);
            loadNotes(currentFolder);
            return;
        }

        if (imageEditorLayout != null && imageEditorLayout.getVisibility() == View.VISIBLE) {
            hideAllLayouts();
            if (notesLayout != null) notesLayout.setVisibility(View.VISIBLE);
            if (fabAddNote != null) fabAddNote.show();
            if (searchView != null) searchView.setVisibility(View.VISIBLE);
            if (tvCurrentFolder != null) tvCurrentFolder.setText(currentFolder);
            loadNotes(currentFolder);
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Exit")
                .setMessage("Are you sure you want to exit?")
                .setPositiveButton("Yes", (dialog, which) -> finish())
                .setNegativeButton("No", null)
                .show();
    }
}