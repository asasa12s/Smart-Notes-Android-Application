package com.Notes;

import android.content.Intent;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.IOException;
import java.util.ArrayList;

public class RingtoneSettingActivity extends AppCompatActivity {

    private static final String TAG = "RingtoneSetting";
    private ListView listViewRingtones;
    private TextView tvNoRingtones;
    private ArrayList<RingtoneItem> ringtoneList = new ArrayList<>();
    private RingtoneAdapter adapter;
    private MediaPlayer mediaPlayer;
    private int currentlyPlayingPosition = -1;
    private Handler autoStopHandler = new Handler();
    private Runnable autoStopRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ringtone_setting);

        listViewRingtones = findViewById(R.id.listViewRingtones);
        tvNoRingtones = findViewById(R.id.tvNoRingtones);

        loadRingtones();

        adapter = new RingtoneAdapter(this, ringtoneList);
        listViewRingtones.setAdapter(adapter);
    }

    private void loadRingtones() {
        ringtoneList.clear();

        RingtoneManager ringtoneManager = new RingtoneManager(this);
        ringtoneManager.setType(RingtoneManager.TYPE_RINGTONE);
        Cursor cursor = ringtoneManager.getCursor();

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX);
                Uri uri = ringtoneManager.getRingtoneUri(cursor.getPosition());
                if (uri != null) {
                    ringtoneList.add(new RingtoneItem(title, uri.toString()));
                    Log.d(TAG, "Loaded ringtone: " + title + " - URI: " + uri.toString());
                }
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (ringtoneList.isEmpty()) {
            addDefaultRingtones();
        }

        if (ringtoneList.isEmpty()) {
            tvNoRingtones.setVisibility(View.VISIBLE);
            listViewRingtones.setVisibility(View.GONE);
        } else {
            tvNoRingtones.setVisibility(View.GONE);
            listViewRingtones.setVisibility(View.VISIBLE);
        }

        Log.d(TAG, "Total ringtones loaded: " + ringtoneList.size());
    }

    private void addDefaultRingtones() {
        RingtoneManager ringtoneManager = new RingtoneManager(this);
        ringtoneManager.setType(RingtoneManager.TYPE_RINGTONE);
        Cursor cursor = ringtoneManager.getCursor();

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX);
                Uri uri = ringtoneManager.getRingtoneUri(cursor.getPosition());
                if (uri != null) {
                    ringtoneList.add(new RingtoneItem(title, uri.toString()));
                }
            } while (cursor.moveToNext());
            cursor.close();
            return;
        }

        String[] defaultRingtones = {
                "Classic Bell", "Digital", "Dream", "Ethereal",
                "Gentle", "Marimba", "Piano", "Strings"
        };

        Uri defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (defaultUri == null) {
            defaultUri = Settings.System.DEFAULT_RINGTONE_URI;
        }

        for (String ringtone : defaultRingtones) {
            ringtoneList.add(new RingtoneItem(ringtone, defaultUri.toString()));
        }
    }

    private void setAsRingtone(RingtoneItem item) {
        try {
            Uri ringtoneUri = Uri.parse(item.uri);
            RingtoneManager.setActualDefaultRingtoneUri(
                    this,
                    RingtoneManager.TYPE_RINGTONE,
                    ringtoneUri
            );
            Toast.makeText(this, "Ringtone set successfully!", Toast.LENGTH_LONG).show();
        } catch (SecurityException e) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!Settings.System.canWrite(this)) {
                    showPermissionDialog();
                    return;
                }
            }
            Toast.makeText(this, "Permission denied to set ringtone", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to set ringtone. Please try again.", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void setAsNotification(RingtoneItem item) {
        try {
            Uri ringtoneUri = Uri.parse(item.uri);
            RingtoneManager.setActualDefaultRingtoneUri(
                    this,
                    RingtoneManager.TYPE_NOTIFICATION,
                    ringtoneUri
            );
            Toast.makeText(this, "Notification sound set successfully!", Toast.LENGTH_LONG).show();
        } catch (SecurityException e) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!Settings.System.canWrite(this)) {
                    showPermissionDialog();
                    return;
                }
            }
            Toast.makeText(this, "Permission denied to set notification", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to set notification. Please try again.", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void showPermissionDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Permission Required")
                .setMessage("To set ringtone, please grant permission in settings.")
                .setPositiveButton("Open Settings", (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ============ FIXED: togglePlayStop ============
    private void togglePlayStop(RingtoneItem item, int position) {
        Log.d(TAG, "togglePlayStop called for position: " + position + ", title: " + item.title);

        // If this position is already playing, stop it
        if (currentlyPlayingPosition == position && isPlaying()) {
            Log.d(TAG, "Stopping ringtone");
            stopRingtone();
            return;
        }

        // If something else is playing, stop it first
        if (isPlaying()) {
            Log.d(TAG, "Stopping current playback");
            stopRingtone();
        }

        // Play the new ringtone
        Log.d(TAG, "Playing ringtone: " + item.title);
        playRingtone(item, position);
    }

    private boolean isPlaying() {
        return mediaPlayer != null && mediaPlayer.isPlaying();
    }

    // ============ playRingtone ============
    private void playRingtone(RingtoneItem item, int position) {
        stopRingtone();

        try {
            Uri ringtoneUri = Uri.parse(item.uri);
            Log.d(TAG, "Playing URI: " + ringtoneUri);

            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(this, ringtoneUri);
            mediaPlayer.prepare();
            mediaPlayer.start();

            currentlyPlayingPosition = position;
            adapter.notifyDataSetChanged();

            Toast.makeText(this, "▶️ Playing: " + item.title, Toast.LENGTH_SHORT).show();

            // Auto-stop after 30 seconds
            if (autoStopRunnable != null) {
                autoStopHandler.removeCallbacks(autoStopRunnable);
            }
            autoStopRunnable = () -> {
                if (isPlaying()) {
                    stopRingtone();
                    runOnUiThread(() -> {
                        Toast.makeText(this, "⏹️ Playback finished", Toast.LENGTH_SHORT).show();
                    });
                }
            };
            autoStopHandler.postDelayed(autoStopRunnable, 30000);

            mediaPlayer.setOnCompletionListener(mp -> {
                runOnUiThread(() -> {
                    Log.d(TAG, "Playback completed");
                    stopRingtone();
                    Toast.makeText(this, "⏹️ Playback finished", Toast.LENGTH_SHORT).show();
                });
            });

            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error: what=" + what + ", extra=" + extra);
                runOnUiThread(() -> {
                    stopRingtone();
                    Toast.makeText(this, "Error playing ringtone", Toast.LENGTH_SHORT).show();
                });
                return true;
            });

            Log.d(TAG, "Playback started successfully");

        } catch (IOException e) {
            Log.e(TAG, "Error playing ringtone", e);
            Toast.makeText(this, "Failed to play ringtone: " + e.getMessage(), Toast.LENGTH_LONG).show();
            currentlyPlayingPosition = -1;
            adapter.notifyDataSetChanged();
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error", e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
            currentlyPlayingPosition = -1;
            adapter.notifyDataSetChanged();
        }
    }

    // ============ stopRingtone ============
    private void stopRingtone() {
        Log.d(TAG, "stopRingtone called");

        // Remove auto-stop handler
        if (autoStopRunnable != null) {
            autoStopHandler.removeCallbacks(autoStopRunnable);
            autoStopRunnable = null;
        }

        // Stop MediaPlayer
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping MediaPlayer", e);
            }
            mediaPlayer = null;
        }

        currentlyPlayingPosition = -1;
        adapter.notifyDataSetChanged();
        Log.d(TAG, "Ringtone stopped");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (autoStopHandler != null) {
            autoStopHandler.removeCallbacksAndMessages(null);
        }
        stopRingtone();
    }

    // ============ RINGTONE ITEM CLASS ============
    private static class RingtoneItem {
        String title;
        String uri;

        RingtoneItem(String title, String uri) {
            this.title = title;
            this.uri = uri;
        }
    }

    // ============ RINGTONE ADAPTER ============
    private class RingtoneAdapter extends android.widget.BaseAdapter {

        private Context context;
        private ArrayList<RingtoneItem> items;

        RingtoneAdapter(Context context, ArrayList<RingtoneItem> items) {
            this.context = context;
            this.items = items;
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;

            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.item_ringtone, parent, false);
                holder = new ViewHolder();
                holder.cardView = convertView.findViewById(R.id.cardView);
                holder.tvTitle = convertView.findViewById(R.id.tvRingtoneTitle);
                holder.tvPlayStatus = convertView.findViewById(R.id.tvPlayStatus);
                holder.btnToggle = convertView.findViewById(R.id.btnToggle);
                convertView.setTag(holder);
            } else {
                holder = (ViewHolder) convertView.getTag();
            }

            RingtoneItem item = items.get(position);

            holder.tvTitle.setText(item.title);

            boolean isPlaying = (currentlyPlayingPosition == position && isPlaying());
            Log.d(TAG, "getView position: " + position + ", isPlaying: " + isPlaying);

            // Update toggle button appearance based on playing state
            if (isPlaying) {
                holder.btnToggle.setText("⏹");
                holder.btnToggle.setBackgroundResource(R.drawable.toggle_pause_button);
                holder.tvPlayStatus.setText("▶️ Playing...");
                holder.tvPlayStatus.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            } else {
                holder.btnToggle.setText("▶");
                holder.btnToggle.setBackgroundResource(R.drawable.toggle_play_button);
                holder.tvPlayStatus.setText("");
            }

            holder.btnToggle.setOnClickListener(v -> {
                Log.d(TAG, "Toggle button clicked for position: " + position);
                togglePlayStop(item, position);
            });

            holder.cardView.setOnClickListener(v -> showSetOptionsDialog(item));

            return convertView;
        }

        private class ViewHolder {
            MaterialCardView cardView;
            TextView tvTitle;
            TextView tvPlayStatus;
            AppCompatButton btnToggle;
        }

        private void showSetOptionsDialog(RingtoneItem item) {
            String[] options = {"🔔 Set as Ringtone", "📢 Set as Notification"};

            new MaterialAlertDialogBuilder(context)
                    .setTitle("Set " + item.title)
                    .setItems(options, (dialog, which) -> {
                        if (which == 0) {
                            setAsRingtone(item);
                        } else {
                            setAsNotification(item);
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }
}