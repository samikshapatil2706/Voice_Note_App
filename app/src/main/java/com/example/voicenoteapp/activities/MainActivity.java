package com.example.voicenoteapp.activities;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.voicenoteapp.R;
import com.example.voicenoteapp.adapters.RecordingAdapter;
import com.example.voicenoteapp.database.DatabaseHelper;
import com.example.voicenoteapp.models.RecordingModel;
import com.example.voicenoteapp.utils.SharedPrefManager;
import com.example.voicenoteapp.utils.VoiceToTextManager;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements RecordingAdapter.OnRecordingClickListener {

    private ImageButton btnRecord, btnLogout, btnVoiceToText, btnSearch, btnDarkMode;
    private RecyclerView recyclerView;
    private TextView tvUsername, tvRecordingStatus, tvNowPlaying;
    private Button btnStopRecording;
    private EditText etSearch;
    private RecordingAdapter adapter;
    private DatabaseHelper databaseHelper;
    private MediaRecorder mediaRecorder;
    private String currentRecordingPath;
    private boolean isRecording = false;
    private VoiceToTextManager voiceToTextManager;
    private List<RecordingModel> allRecordings;

    // MediaPlayer
    private MediaPlayer mediaPlayer;
    private Handler handler;
    private Runnable runnable;
    private SeekBar seekBar;
    private TextView tvCurrentTime, tvTotalTime;
    private ImageButton btnPlayPause;
    private boolean isPlaying = false;
    private String currentPlayingPath = "";

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load dark mode preference
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("dark_mode", false);
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        setContentView(R.layout.activity_main);

        databaseHelper = new DatabaseHelper(this);
        voiceToTextManager = new VoiceToTextManager(this);
        handler = new Handler();

        initViews();
        setupRecyclerView();
        loadRecordings();
        setupMediaPlayer();

        if (!hasPermissions()) {
            requestPermissions();
        }

        // Record button
        btnRecord.setOnClickListener(v -> {
            if (isRecording) {
                stopRecording();
            } else {
                if (hasPermissions()) {
                    startRecording();
                } else {
                    requestPermissions();
                }
            }
        });

        btnLogout.setOnClickListener(v -> {
            SharedPrefManager.getInstance(this).logout();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        btnVoiceToText.setOnClickListener(v -> showVoiceToTextDialog());

        btnStopRecording.setOnClickListener(v -> {
            if (isRecording) {
                stopRecording();
            }
        });

        // Dark mode toggle
        btnDarkMode.setOnClickListener(v -> {
            boolean newMode = !isDarkMode;
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("dark_mode", newMode);
            editor.apply();
            recreate(); // Restart activity to apply theme
        });

        // Search
        btnSearch.setOnClickListener(v -> {
            if (etSearch.getVisibility() == View.GONE) {
                etSearch.setVisibility(View.VISIBLE);
            } else {
                etSearch.setVisibility(View.GONE);
                etSearch.setText("");
                adapter.filter("");
            }
        });

        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        // SeekBar
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer.seekTo(progress);
                    tvCurrentTime.setText(milliSecondsToTimer(progress));
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnPlayPause.setOnClickListener(v -> {
            if (mediaPlayer != null && !currentPlayingPath.isEmpty()) {
                if (isPlaying) {
                    pauseAudio();
                } else {
                    resumeAudio();
                }
            } else {
                Toast.makeText(this, "No audio selected. Please record or select a recording.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void initViews() {
        btnRecord = findViewById(R.id.btnRecord);
        btnLogout = findViewById(R.id.btnLogout);
        btnVoiceToText = findViewById(R.id.btnVoiceToText);
        btnSearch = findViewById(R.id.btnSearch);
        btnDarkMode = findViewById(R.id.btnDarkMode);
        recyclerView = findViewById(R.id.recyclerView);
        tvUsername = findViewById(R.id.tvUsername);
        tvRecordingStatus = findViewById(R.id.tvRecordingStatus);
        btnStopRecording = findViewById(R.id.btnStopRecording);
        etSearch = findViewById(R.id.etSearch);
        seekBar = findViewById(R.id.seekBar);
        tvCurrentTime = findViewById(R.id.tvCurrentTime);
        tvTotalTime = findViewById(R.id.tvTotalTime);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        tvNowPlaying = findViewById(R.id.tvNowPlaying);

        tvUsername.setText("Hello, " + SharedPrefManager.getInstance(this).getUsername());
        etSearch.setVisibility(View.GONE);

        seekBar.setProgress(0);
        tvCurrentTime.setText("00:00");
        tvTotalTime.setText("00:00");
        tvNowPlaying.setText("No audio playing");
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecordingAdapter(this);
        recyclerView.setAdapter(adapter);
    }

    private void loadRecordings() {
        int userId = SharedPrefManager.getInstance(this).getUserId();
        allRecordings = databaseHelper.getRecordingsByUser(userId);
        adapter.setRecordings(allRecordings);

        Log.d("MainActivity", "Total recordings: " + allRecordings.size());
        for (RecordingModel rec : allRecordings) {
            Log.d("MainActivity", "File: " + rec.getFileName() + ", Path: " + rec.getFilePath() + ", Size: " + rec.getDuration());
        }
    }

    private void setupMediaPlayer() {
        mediaPlayer = new MediaPlayer();
        mediaPlayer.setOnCompletionListener(mp -> {
            isPlaying = false;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            handler.removeCallbacks(runnable);
            seekBar.setProgress(0);
            tvCurrentTime.setText("00:00");
            Toast.makeText(MainActivity.this, "Playback finished", Toast.LENGTH_SHORT).show();
        });

        mediaPlayer.setOnErrorListener((mp, what, extra) -> {
            Log.e("MediaPlayer", "Error: what=" + what + ", extra=" + extra);
            Toast.makeText(MainActivity.this, "Playback error", Toast.LENGTH_SHORT).show();
            isPlaying = false;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            return true;
        });

        mediaPlayer.setOnPreparedListener(mp -> {
            int duration = mp.getDuration();
            if (duration > 0) {
                seekBar.setMax(duration);
                tvTotalTime.setText(milliSecondsToTimer(duration));
                mp.start();
                isPlaying = true;
                btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
                startProgressUpdate();
                Toast.makeText(MainActivity.this, "Playing audio...", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void playAudio(String filePath, String fileName) {
        try {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.reset();

            File audioFile = new File(filePath);
            if (!audioFile.exists()) {
                Toast.makeText(this, "File not found: " + fileName, Toast.LENGTH_LONG).show();
                return;
            }

            if (audioFile.length() < 1000) {
                Toast.makeText(this, "File too small/corrupted: " + audioFile.length() + " bytes", Toast.LENGTH_LONG).show();
                return;
            }

            Log.d("Playback", "Playing: " + filePath);
            Log.d("Playback", "File size: " + audioFile.length() + " bytes");

            mediaPlayer.setDataSource(filePath);
            mediaPlayer.prepareAsync();
            currentPlayingPath = filePath;
            tvNowPlaying.setText("Now Playing: " + fileName);

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Cannot play: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void startProgressUpdate() {
        if (runnable != null) {
            handler.removeCallbacks(runnable);
        }

        runnable = new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && isPlaying && mediaPlayer.isPlaying()) {
                    int currentPosition = mediaPlayer.getCurrentPosition();
                    seekBar.setProgress(currentPosition);
                    tvCurrentTime.setText(milliSecondsToTimer(currentPosition));
                    handler.postDelayed(this, 100);
                }
            }
        };
        handler.post(runnable);
    }

    private void pauseAudio() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            isPlaying = false;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_play);
            handler.removeCallbacks(runnable);
            Toast.makeText(this, "Paused", Toast.LENGTH_SHORT).show();
        }
    }

    private void resumeAudio() {
        if (mediaPlayer != null && !mediaPlayer.isPlaying()) {
            mediaPlayer.start();
            isPlaying = true;
            btnPlayPause.setImageResource(android.R.drawable.ic_media_pause);
            startProgressUpdate();
            Toast.makeText(this, "Playing", Toast.LENGTH_SHORT).show();
        }
    }

    private String milliSecondsToTimer(long milliseconds) {
        if (milliseconds <= 0) return "00:00";
        int minutes = (int) (milliseconds / 1000 / 60);
        int seconds = (int) (milliseconds / 1000 % 60);
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
    }

    private boolean hasPermissions() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void requestPermissions() {
        ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, PERMISSION_REQUEST_CODE);
    }

    private void startRecording() {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String fileName = "Voice_" + timeStamp + ".3gp";

        File recordingsDir = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
        if (recordingsDir != null && !recordingsDir.exists()) {
            recordingsDir.mkdirs();
        }

        currentRecordingPath = recordingsDir + "/" + fileName;
        Log.d("Recording", "Saving to: " + currentRecordingPath);

        mediaRecorder = new MediaRecorder();
        mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
        mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
        mediaRecorder.setOutputFile(currentRecordingPath);

        try {
            mediaRecorder.prepare();
            mediaRecorder.start();
            isRecording = true;
            btnRecord.setImageResource(android.R.drawable.ic_media_pause);
            tvRecordingStatus.setVisibility(View.VISIBLE);
            btnStopRecording.setVisibility(View.VISIBLE);
            tvRecordingStatus.setText("🔴 Recording... Speak now!");
            Toast.makeText(this, "Recording started - Speak into microphone", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to start recording", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopRecording() {
        if (mediaRecorder != null && isRecording) {
            try {
                mediaRecorder.stop();
                Log.d("Recording", "Stopped successfully");
            } catch (RuntimeException e) {
                Log.e("Recording", "Stop error", e);
            }
            mediaRecorder.release();
            mediaRecorder = null;
            isRecording = false;

            btnRecord.setImageResource(android.R.drawable.ic_media_play);
            tvRecordingStatus.setVisibility(View.GONE);
            btnStopRecording.setVisibility(View.GONE);

            File file = new File(currentRecordingPath);
            Log.d("Recording", "File size: " + file.length() + " bytes");

            if (file.exists() && file.length() > 5000) {
                RecordingModel recording = new RecordingModel(
                        file.getName(),
                        currentRecordingPath,
                        file.length(),
                        new Date(),
                        "",
                        SharedPrefManager.getInstance(this).getUserId()
                );

                long id = databaseHelper.addRecording(recording);
                Log.d("Recording", "Saved to DB with ID: " + id);
                loadRecordings();

                String sizeKB = (file.length() / 1024) + " KB";
                Toast.makeText(this, "✅ Recording saved! Size: " + sizeKB, Toast.LENGTH_LONG).show();

                // Auto-play the recording
                handler.postDelayed(() -> {
                    playAudio(currentRecordingPath, file.getName());
                }, 500);

            } else {
                Toast.makeText(this, "❌ Recording failed - too short. Please speak longer.", Toast.LENGTH_LONG).show();
                if (file.exists()) {
                    file.delete();
                }
            }
        }
    }

    private void shareAudioFile(String filePath, String fileName) {
        File file = new File(filePath);
        if (!file.exists()) {
            Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Uri fileUri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("audio/3gpp");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Share Audio Recording"));
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, "Error sharing", Toast.LENGTH_SHORT).show();
        }
    }

    private void showVoiceToTextDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_rename, null);
        EditText etText = view.findViewById(R.id.etText);
        Button btnStartVoice = view.findViewById(R.id.btnStartVoice);
        Button btnSave = view.findViewById(R.id.btnSave);
        Button btnCancel = view.findViewById(R.id.btnCancel);

        etText.setHint("Enter your note here...");
        builder.setTitle("Create Text Note");
        builder.setView(view);
        AlertDialog dialog = builder.create();

        btnStartVoice.setOnClickListener(v -> {
            voiceToTextManager.setOnVoiceRecognitionListener(new VoiceToTextManager.OnVoiceRecognitionListener() {
                @Override
                public void onResults(String text) {
                    String current = etText.getText().toString();
                    if (current.isEmpty()) etText.setText(text);
                    else etText.setText(current + " " + text);
                }
                @Override
                public void onError(String error) {
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_SHORT).show();
                }
            });
            voiceToTextManager.startListening();
        });

        btnSave.setOnClickListener(v -> {
            String text = etText.getText().toString();
            if (!text.isEmpty()) {
                String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
                RecordingModel recording = new RecordingModel(
                        "Note_" + timeStamp + ".txt", "", 0, new Date(), text,
                        SharedPrefManager.getInstance(this).getUserId()
                );
                databaseHelper.addRecording(recording);
                loadRecordings();
                Toast.makeText(MainActivity.this, "Note saved", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override
    public void onPlayClick(RecordingModel recording, int position) {
        if (recording.getFilePath() == null || recording.getFilePath().isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle(recording.getFileName())
                    .setMessage(recording.getTextTranscript())
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        File file = new File(recording.getFilePath());
        Log.d("PlayClick", "Path: " + recording.getFilePath());
        Log.d("PlayClick", "Exists: " + file.exists());
        Log.d("PlayClick", "Size: " + file.length());

        if (!file.exists()) {
            Toast.makeText(this, "File not found: " + recording.getFileName(), Toast.LENGTH_LONG).show();
            return;
        }

        if (currentPlayingPath.equals(recording.getFilePath())) {
            if (isPlaying) pauseAudio();
            else resumeAudio();
        } else {
            playAudio(recording.getFilePath(), recording.getFileName());
        }
    }

    @Override
    public void onShareClick(RecordingModel recording, int position) {
        if (recording.getFilePath() == null || recording.getFilePath().isEmpty()) {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, recording.getTextTranscript());
            startActivity(Intent.createChooser(shareIntent, "Share Note"));
        } else {
            shareAudioFile(recording.getFilePath(), recording.getFileName());
        }
    }

    @Override
    public void onDeleteClick(RecordingModel recording, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete")
                .setMessage("Delete " + recording.getFileName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (currentPlayingPath.equals(recording.getFilePath())) {
                        if (mediaPlayer != null) mediaPlayer.stop();
                        currentPlayingPath = "";
                        tvNowPlaying.setText("No audio playing");
                        seekBar.setProgress(0);
                        tvCurrentTime.setText("00:00");
                    }
                    databaseHelper.deleteRecording(recording.getId());
                    if (recording.getFilePath() != null && !recording.getFilePath().isEmpty()) {
                        new File(recording.getFilePath()).delete();
                    }
                    loadRecordings();
                    Toast.makeText(MainActivity.this, "Deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onRenameClick(RecordingModel recording, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_rename, null);
        EditText etNewName = view.findViewById(R.id.etText);
        Button btnSave = view.findViewById(R.id.btnSave);
        Button btnCancel = view.findViewById(R.id.btnCancel);

        String nameWithoutExt = recording.getFileName().replace(".3gp", "").replace(".txt", "");
        etNewName.setText(nameWithoutExt);

        builder.setTitle("Rename");
        builder.setView(view);
        AlertDialog dialog = builder.create();

        btnSave.setOnClickListener(v -> {
            String newName = etNewName.getText().toString().trim();
            if (!newName.isEmpty()) {
                String ext = recording.getFileName().endsWith(".3gp") ? ".3gp" : ".txt";
                databaseHelper.updateRecordingName(recording.getId(), newName + ext);
                loadRecordings();
                Toast.makeText(MainActivity.this, "Renamed", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }
        if (handler != null && runnable != null) {
            handler.removeCallbacks(runnable);
        }
    }
}