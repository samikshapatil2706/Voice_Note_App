package com.example.voicenoteapp.utils;

import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.IOException;

public class AudioPlayerManager {
    private MediaPlayer mediaPlayer;
    private OnPlaybackListener listener;
    private Handler handler;
    private Runnable runnable;
    private boolean isPlaying = false;
    private String currentFilePath = "";

    public interface OnPlaybackListener {
        void onProgressUpdate(int progress);
        void onPlaybackComplete();
        void onError(String error);
    }

    public AudioPlayerManager() {
        handler = new Handler(Looper.getMainLooper());
    }

    public void setOnPlaybackListener(OnPlaybackListener listener) {
        this.listener = listener;
    }

    public void playAudio(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            if (listener != null) {
                listener.onError("File path is empty");
            }
            return;
        }

        currentFilePath = filePath;

        try {
            // Release previous media player
            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }

            // Create new media player
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(filePath);
            mediaPlayer.prepare();

            mediaPlayer.setOnPreparedListener(mp -> {
                Log.d("AudioPlayer", "Media prepared, duration: " + mp.getDuration());
                mp.start();
                isPlaying = true;
                startProgressUpdate();

                if (listener != null) {
                    listener.onProgressUpdate(0);
                }
            });

            mediaPlayer.setOnCompletionListener(mp -> {
                Log.d("AudioPlayer", "Playback completed");
                isPlaying = false;
                stopProgressUpdate();
                if (listener != null) {
                    listener.onPlaybackComplete();
                }
            });

            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Log.e("AudioPlayer", "MediaPlayer Error: what=" + what + ", extra=" + extra);
                isPlaying = false;
                stopProgressUpdate();
                if (listener != null) {
                    listener.onError("Playback error: " + what);
                }
                return true;
            });

        } catch (IOException e) {
            Log.e("AudioPlayer", "Error playing audio", e);
            if (listener != null) {
                listener.onError("Error: " + e.getMessage());
            }
        }
    }

    private void startProgressUpdate() {
        if (runnable != null) {
            handler.removeCallbacks(runnable);
        }

        runnable = new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && isPlaying && listener != null) {
                    int currentPosition = mediaPlayer.getCurrentPosition();
                    listener.onProgressUpdate(currentPosition);
                    handler.postDelayed(this, 100);
                }
            }
        };
        handler.post(runnable);
    }

    private void stopProgressUpdate() {
        if (runnable != null) {
            handler.removeCallbacks(runnable);
        }
    }

    public void pauseAudio() {
        if (mediaPlayer != null && isPlaying) {
            mediaPlayer.pause();
            isPlaying = false;
            stopProgressUpdate();
            Log.d("AudioPlayer", "Audio paused");
        }
    }

    public void resumeAudio() {
        if (mediaPlayer != null && !isPlaying) {
            mediaPlayer.start();
            isPlaying = true;
            startProgressUpdate();
            Log.d("AudioPlayer", "Audio resumed");
        }
    }

    public void stopAudio() {
        if (mediaPlayer != null) {
            if (isPlaying) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
            isPlaying = false;
            stopProgressUpdate();
            Log.d("AudioPlayer", "Audio stopped");
        }
    }

    public void seekTo(int position) {
        if (mediaPlayer != null && position >= 0 && position <= getDuration()) {
            mediaPlayer.seekTo(position);
        }
    }

    public int getDuration() {
        return mediaPlayer != null ? mediaPlayer.getDuration() : 0;
    }

    public int getCurrentPosition() {
        return mediaPlayer != null ? mediaPlayer.getCurrentPosition() : 0;
    }

    public boolean isPlaying() {
        return isPlaying;
    }

    public void release() {
        stopProgressUpdate();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        isPlaying = false;
        Log.d("AudioPlayer", "AudioPlayer released");
    }
}