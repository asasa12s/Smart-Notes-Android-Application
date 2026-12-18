package com.Notes;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Timer;
import java.util.TimerTask;

public class VoiceRecorderActivity extends AppCompatActivity {

    // UI Components
    private TextView tvTimer, tvStatus, tvRecordingCount;
    private MaterialButton btnRecord, btnPauseResume, btnStop;
    private LinearLayout waveformContainer, controlButtons;
    private RecyclerView rvRecordings;

    // Recording
    private MediaRecorder mediaRecorder;
    private MediaPlayer mediaPlayer;
    private String currentRecordingPath = null;
    private boolean isRecording = false;
    private boolean isPaused = false;
    private int elapsedSeconds = 0;
    private Timer timer;
    private Handler handler = new Handler();

    // Playback
    private MediaPlayer currentPlayingPlayer = null;
    private int currentPlayingPosition = -1;
    private Runnable playbackUpdater;
    private List<RecordingItem> recordingsList = new ArrayList<>();

    // Permissions
    private static final int REQUEST_PERMISSION_CODE = 100;
    private boolean permissionsGranted = false;

    // Waveform bars
    private List<View> waveformBars = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_voice_recorder);

        initViews();
        setupWaveform();
        setupClickListeners();
        checkAndRequestPermissions();
        loadRecordings();
    }

    private void initViews() {
        tvTimer = findViewById(R.id.tvTimer);
        tvStatus = findViewById(R.id.tvStatus);
        tvRecordingCount = findViewById(R.id.tvRecordingCount);
        btnRecord = findViewById(R.id.btnRecord);
        btnPauseResume = findViewById(R.id.btnPauseResume);
        btnStop = findViewById(R.id.btnStop);
        controlButtons = findViewById(R.id.controlButtons);
        waveformContainer = findViewById(R.id.waveformContainer);
        rvRecordings = findViewById(R.id.rvRecordings);

        rvRecordings.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupWaveform() {
        int[] barHeights = {20, 40, 60, 80, 100, 120, 100, 80, 60, 40, 20};
        for (int height : barHeights) {
            View bar = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(8, height);
            params.setMargins(4, 0, 4, 0);
            bar.setLayoutParams(params);
            bar.setBackgroundColor(0xFFFF3B30);
            bar.setAlpha(0.3f);
            waveformContainer.addView(bar);
            waveformBars.add(bar);
        }
    }

    private void animateWaveform(boolean isActive) {
        for (int i = 0; i < waveformBars.size(); i++) {
            View bar = waveformBars.get(i);
            if (isActive) {
                Animation anim = AnimationUtils.loadAnimation(this, R.anim.waveform_animation);
                anim.setDuration(500);
                anim.setStartOffset(i * 50);
                bar.startAnimation(anim);
                bar.setAlpha(1.0f);
            } else {
                bar.clearAnimation();
                bar.setAlpha(0.3f);
            }
        }
    }

    private void setupClickListeners() {
        btnRecord.setOnClickListener(v -> {
            if (!checkPermissions()) {
                Toast.makeText(this, "Microphone permission required", Toast.LENGTH_SHORT).show();
                return;
            }
            startRecording();
        });

        btnPauseResume.setOnClickListener(v -> {
            if (isPaused) {
                resumeRecording();
            } else if (isRecording) {
                pauseRecording();
            }
        });

        btnStop.setOnClickListener(v -> stopRecording());
    }

    private boolean checkPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void checkAndRequestPermissions() {
        List<String> missingPermissions = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            missingPermissions.add(Manifest.permission.RECORD_AUDIO);
        }

        if (missingPermissions.isEmpty()) {
            permissionsGranted = true;
            tvStatus.setText("Ready to record");
        } else {
            permissionsGranted = false;
            tvStatus.setText("Requesting permission...");
            ActivityCompat.requestPermissions(this,
                    missingPermissions.toArray(new String[0]),
                    REQUEST_PERMISSION_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                permissionsGranted = true;
                tvStatus.setText("Ready to record");
                Toast.makeText(this, "Microphone permission granted!", Toast.LENGTH_SHORT).show();
            } else {
                permissionsGranted = false;
                tvStatus.setText("Permission denied");
                Toast.makeText(this, "Please grant microphone permission in Settings", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Microphone permission not granted!", Toast.LENGTH_SHORT).show();
            checkAndRequestPermissions();
            return;
        }

        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String fileName = "Voice " + timeStamp;

            File recordingsDir = new File(getFilesDir(), "VoiceRecorder");
            if (!recordingsDir.exists()) {
                recordingsDir.mkdirs();
            }
            File audioFile = new File(recordingsDir, fileName + ".mp3");
            currentRecordingPath = audioFile.getAbsolutePath();

            mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            mediaRecorder.setOutputFile(currentRecordingPath);
            mediaRecorder.prepare();
            mediaRecorder.start();

            isRecording = true;
            isPaused = false;
            elapsedSeconds = 0;
            startTimer();

            btnRecord.setVisibility(View.GONE);
            controlButtons.setVisibility(View.VISIBLE);
            tvStatus.setText("Recording...");
            animateWaveform(true);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to start recording: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void pauseRecording() {
        if (mediaRecorder != null && isRecording) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder.pause();
            }
            isPaused = true;
            btnPauseResume.setText("▶");
            tvStatus.setText("Paused");
            animateWaveform(false);
            if (timer != null) timer.cancel();
        }
    }

    private void resumeRecording() {
        if (mediaRecorder != null && isPaused) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                mediaRecorder.resume();
            }
            isPaused = false;
            btnPauseResume.setText("⏸");
            tvStatus.setText("Recording...");
            animateWaveform(true);
            startTimer();
        }
    }

    private void stopRecording() {
        if (mediaRecorder != null) {
            try {
                mediaRecorder.stop();
                mediaRecorder.release();
                mediaRecorder = null;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        isRecording = false;
        isPaused = false;
        if (timer != null) timer.cancel();

        btnRecord.setVisibility(View.VISIBLE);
        controlButtons.setVisibility(View.GONE);
        tvStatus.setText("Recording saved");
        animateWaveform(false);

        Toast.makeText(this, "Recording saved", Toast.LENGTH_LONG).show();
        resetTimer();
        loadRecordings();
    }

    private void startTimer() {
        if (timer != null) timer.cancel();
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                runOnUiThread(() -> {
                    if (!isPaused && isRecording) {
                        elapsedSeconds++;
                        updateTimerDisplay();
                    }
                });
            }
        }, 1000, 1000);
    }

    private void updateTimerDisplay() {
        int hours = elapsedSeconds / 3600;
        int minutes = (elapsedSeconds % 3600) / 60;
        int seconds = elapsedSeconds % 60;
        tvTimer.setText(String.format("%02d:%02d:%02d", hours, minutes, seconds));
    }

    private void resetTimer() {
        elapsedSeconds = 0;
        updateTimerDisplay();
    }

    private void loadRecordings() {
        recordingsList.clear();
        File recordingsDir = new File(getFilesDir(), "VoiceRecorder");

        if (recordingsDir.exists()) {
            File[] files = recordingsDir.listFiles((dir, name) -> name.endsWith(".mp3"));
            if (files != null) {
                for (File file : files) {
                    String duration = "00:01"; // default
                    recordingsList.add(new RecordingItem(
                            file.getAbsolutePath(),
                            file.getName().replace(".mp3", ""),
                            file.length(),
                            file.lastModified(),
                            duration
                    ));
                }
            }
        }

        if (tvRecordingCount != null) {
            tvRecordingCount.setText(recordingsList.size() + " recordings");
        }

        RecordingAdapter adapter = new RecordingAdapter(recordingsList, new OnRecordingActionListener() {
            @Override
            public void onPlay(RecordingItem item, int position) {
                playRecording(item, position);
            }

            @Override
            public void onDelete(RecordingItem item, int position) {
                deleteRecording(item, position);
            }
        });
        rvRecordings.setAdapter(adapter);
    }

    private void playRecording(RecordingItem item, int position) {
        if (currentPlayingPlayer != null && currentPlayingPosition == position) {
            if (currentPlayingPlayer.isPlaying()) {
                currentPlayingPlayer.pause();
                updatePlayButton(position, "▶");
                if (playbackUpdater != null) handler.removeCallbacks(playbackUpdater);
            } else {
                currentPlayingPlayer.start();
                updatePlayButton(position, "⏸");
                startProgressUpdater(position);
            }
            return;
        }

        if (currentPlayingPlayer != null) {
            currentPlayingPlayer.release();
            if (playbackUpdater != null) handler.removeCallbacks(playbackUpdater);
            updatePlayButton(currentPlayingPosition, "▶");
        }

        try {
            MediaPlayer player = new MediaPlayer();
            player.setDataSource(item.path);
            player.prepare();
            player.start();

            currentPlayingPlayer = player;
            currentPlayingPosition = position;
            updatePlayButton(position, "⏸");
            startProgressUpdater(position);

            player.setOnCompletionListener(mp -> {
                updatePlayButton(position, "▶");
                if (playbackUpdater != null) handler.removeCallbacks(playbackUpdater);
                currentPlayingPlayer = null;
                currentPlayingPosition = -1;
            });
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Cannot play file", Toast.LENGTH_SHORT).show();
        }
    }

    private void startProgressUpdater(int position) {
        if (playbackUpdater != null) handler.removeCallbacks(playbackUpdater);

        playbackUpdater = new Runnable() {
            @Override
            public void run() {
                if (currentPlayingPlayer != null && currentPlayingPlayer.isPlaying() && currentPlayingPosition == position) {
                    handler.postDelayed(this, 500);
                }
            }
        };
        handler.post(playbackUpdater);
    }

    private void updatePlayButton(int position, String symbol) {
        if (rvRecordings != null && rvRecordings.getLayoutManager() != null) {
            RecyclerView.ViewHolder holder = rvRecordings.findViewHolderForAdapterPosition(position);
            if (holder != null && holder.itemView != null) {
                TextView tvPlayPause = holder.itemView.findViewById(R.id.tvPlayPause);
                if (tvPlayPause != null) {
                    tvPlayPause.setText(symbol);
                }
            }
        }
    }

    private void deleteRecording(RecordingItem item, int position) {
        File file = new File(item.path);
        if (file.exists()) {
            file.delete();
            recordingsList.remove(position);
            if (rvRecordings != null && rvRecordings.getAdapter() != null) {
                rvRecordings.getAdapter().notifyItemRemoved(position);
            }
            Toast.makeText(this, "Recording deleted", Toast.LENGTH_SHORT).show();
            loadRecordings();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaRecorder != null) {
            mediaRecorder.release();
            mediaRecorder = null;
        }
        if (currentPlayingPlayer != null) {
            currentPlayingPlayer.release();
            currentPlayingPlayer = null;
        }
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    private static class RecordingItem {
        String path, name, duration;
        long size, date;
        RecordingItem(String path, String name, long size, long date, String duration) {
            this.path = path;
            this.name = name;
            this.size = size;
            this.date = date;
            this.duration = duration;
        }
    }

    interface OnRecordingActionListener {
        void onPlay(RecordingItem item, int position);
        void onDelete(RecordingItem item, int position);
    }

    private class RecordingAdapter extends RecyclerView.Adapter<RecordingAdapter.ViewHolder> {
        private List<RecordingItem> items;
        private OnRecordingActionListener listener;

        RecordingAdapter(List<RecordingItem> items, OnRecordingActionListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = getLayoutInflater().inflate(R.layout.item_recording, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            RecordingItem item = items.get(position);
            holder.tvFileName.setText(item.name);
            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            holder.tvFileDate.setText(sdf.format(new Date(item.date)));
            holder.tvDuration.setText(item.duration);

            holder.btnPlayPause.setOnClickListener(v -> listener.onPlay(item, position));
            holder.btnDelete.setOnClickListener(v -> listener.onDelete(item, position));

            if (currentPlayingPosition == position && currentPlayingPlayer != null && currentPlayingPlayer.isPlaying()) {
                holder.tvPlayPause.setText("⏸");
            } else {
                holder.tvPlayPause.setText("▶");
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvFileName, tvFileDate, tvDuration, tvPlayPause;
            LinearLayout btnPlayPause, btnDelete;

            ViewHolder(View itemView) {
                super(itemView);
                tvFileName = itemView.findViewById(R.id.tvFileName);
                tvFileDate = itemView.findViewById(R.id.tvFileDate);
                tvDuration = itemView.findViewById(R.id.tvDuration);
                tvPlayPause = itemView.findViewById(R.id.tvPlayPause);
                btnPlayPause = itemView.findViewById(R.id.btnPlayPause);
                btnDelete = itemView.findViewById(R.id.btnDelete);
            }
        }
    }
}