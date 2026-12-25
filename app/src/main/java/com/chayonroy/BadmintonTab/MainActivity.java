package com.chayonroy.BadmintonTab;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ToggleButton;

import com.google.firebase.messaging.FirebaseMessaging;

public class MainActivity extends AppCompatActivity {
    Button singles, doubles;
    private ImageView musicToggleIcon;
    private BgmManager bgmManager;
    private ForceUpdateHelper forceUpdateHelper;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                // Notification permission result handled; channel is already registered.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.mainContent), false);

        NotificationHelper.createNotificationChannel(this);
        requestNotificationPermissionIfNeeded();
        initFirebaseMessaging();
        forceUpdateHelper = new ForceUpdateHelper(this);
        forceUpdateHelper.checkForUpdate();
        NotificationHelper.handleLaunchIntent(this, getIntent());

        bgmManager = BgmManager.get(this);
        singles = findViewById(R.id.Singles);
        doubles = findViewById(R.id.Dounles);
        ToggleButton musicToggle = findViewById(R.id.btnMusicToggle);
        musicToggleIcon = findViewById(R.id.musicToggleIcon);

        musicToggle.setChecked(bgmManager.isMusicEnabled());
        updateMusicIcon();

        musicToggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            bgmManager.setMusicEnabled(isChecked);
            updateMusicIcon();
        });

        singles.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, SingleFormActivity.class);
            startActivity(intent);
        });
        doubles.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, DoublesChoiceActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        NotificationHelper.handleLaunchIntent(this, intent);
    }

    private void initFirebaseMessaging() {
        FirebaseMessaging.getInstance()
                .subscribeToTopic(NotificationHelper.DEFAULT_TOPIC)
                .addOnCompleteListener(task -> {
                    if (BuildConfig.DEBUG) {
                        Log.d("BadmintonFCM", "Subscribed to topic '"
                                + NotificationHelper.DEFAULT_TOPIC + "': " + task.isSuccessful());
                    }
                });
        if (BuildConfig.DEBUG) {
            FirebaseMessaging.getInstance().getToken()
                    .addOnSuccessListener(token -> Log.d("BadmintonFCM", "FCM token: " + token));
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void updateMusicIcon() {
        musicToggleIcon.setImageResource(
                bgmManager.isMusicEnabled() ? R.drawable.ic_music_on : R.drawable.ic_music_off
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        bgmManager.onNonScoringScreenResumed();
        if (forceUpdateHelper != null) {
            forceUpdateHelper.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        bgmManager.onNonScoringScreenPaused();
    }

    @Override
    protected void onDestroy() {
        if (forceUpdateHelper != null) {
            forceUpdateHelper.onDestroy();
        }
        super.onDestroy();
    }
}
