package com.chayonroy.BadmintonTab;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

/**
 * Singleton background music controller that plays continuously across all
 * non-scoring screens and automatically pauses during matches or backgrounding.
 */
final class BgmManager {
    private static final String PREFS_NAME = "badminton_tab_prefs";
    private static final String KEY_MUSIC_ENABLED = "home_music_enabled";
    private static final float BGM_VOLUME = 0.35f;
    private static final long PAUSE_DEBOUNCE_MS = 180L;

    private static BgmManager instance;

    private final Context appContext;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pauseRunnable = this::pauseNow;

    private MediaPlayer player;
    private boolean musicEnabled;
    private int activeNonScoringScreens = 0;

    private BgmManager(Context context) {
        this.appContext = context.getApplicationContext();
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.musicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, true);
    }

    static synchronized BgmManager get(Context context) {
        if (instance == null) {
            instance = new BgmManager(context);
        }
        return instance;
    }

    boolean isMusicEnabled() {
        return musicEnabled;
    }

    void setMusicEnabled(boolean enabled) {
        musicEnabled = enabled;
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MUSIC_ENABLED, enabled)
                .apply();
        if (enabled && activeNonScoringScreens > 0) {
            startNow();
        } else {
            pauseNow();
        }
    }

    void onNonScoringScreenResumed() {
        activeNonScoringScreens++;
        handler.removeCallbacks(pauseRunnable);
        if (musicEnabled) {
            startNow();
        }
    }

    void onNonScoringScreenPaused() {
        activeNonScoringScreens = Math.max(0, activeNonScoringScreens - 1);
        if (activeNonScoringScreens == 0) {
            handler.removeCallbacks(pauseRunnable);
            handler.postDelayed(pauseRunnable, PAUSE_DEBOUNCE_MS);
        }
    }

    void pauseForScoring() {
        handler.removeCallbacks(pauseRunnable);
        pauseNow();
    }

    private void ensurePlayer() {
        if (player == null) {
            player = MediaPlayer.create(appContext, R.raw.home_bgm);
            if (player != null) {
                player.setLooping(true);
                player.setVolume(BGM_VOLUME, BGM_VOLUME);
            }
        }
    }

    private void startNow() {
        if (!musicEnabled) {
            return;
        }
        ensurePlayer();
        if (player != null && !player.isPlaying()) {
            try {
                player.start();
            } catch (IllegalStateException ignored) {
            }
        }
    }

    private void pauseNow() {
        if (player != null && player.isPlaying()) {
            try {
                player.pause();
            } catch (IllegalStateException ignored) {
            }
        }
    }
}
