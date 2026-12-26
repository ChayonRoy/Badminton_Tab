package com.chayonroy.BadmintonTab;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentDialog;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;

import com.google.firebase.remoteconfig.ConfigUpdate;
import com.google.firebase.remoteconfig.ConfigUpdateListener;
import com.google.firebase.remoteconfig.ConfigUpdateListenerRegistration;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;

final class ForceUpdateHelper {
    private static final String TAG = "ForceUpdateHelper";

    private static final String KEY_FORCE_UPDATE_ENABLED = "force_update_enabled";
    private static final String KEY_MIN_VERSION_CODE = "min_supported_version_code";
    private static final String KEY_LATEST_VERSION_NAME = "latest_version_name";
    private static final String KEY_UPDATE_TITLE = "update_title";
    private static final String KEY_UPDATE_MESSAGE = "update_message";
    private static final String KEY_UPDATE_URL = "update_url";

    private static final long FETCH_INTERVAL_RELEASE_SEC = 3600L; // 1 hour

    private final Activity activity;
    private final FirebaseRemoteConfig remoteConfig;
    private ConfigUpdateListenerRegistration updateListenerReg;
    private Dialog updateDialog;

    ForceUpdateHelper(@NonNull Activity activity) {
        this.activity = activity;
        this.remoteConfig = FirebaseRemoteConfig.getInstance();

        FirebaseRemoteConfigSettings settings = new FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(BuildConfig.DEBUG ? 0L : FETCH_INTERVAL_RELEASE_SEC)
                .build();
        remoteConfig.setConfigSettingsAsync(settings);
        remoteConfig.setDefaultsAsync(R.xml.remote_config_defaults);

        updateListenerReg = remoteConfig.addOnConfigUpdateListener(new ConfigUpdateListener() {
            @Override
            public void onUpdate(@NonNull ConfigUpdate configUpdate) {
                if (configUpdate.getUpdatedKeys().contains(KEY_FORCE_UPDATE_ENABLED)
                        || configUpdate.getUpdatedKeys().contains(KEY_MIN_VERSION_CODE)
                        || configUpdate.getUpdatedKeys().contains(KEY_LATEST_VERSION_NAME)
                        || configUpdate.getUpdatedKeys().contains(KEY_UPDATE_TITLE)
                        || configUpdate.getUpdatedKeys().contains(KEY_UPDATE_MESSAGE)
                        || configUpdate.getUpdatedKeys().contains(KEY_UPDATE_URL)) {
                    remoteConfig.activate().addOnCompleteListener(activity, task -> checkAndShowIfNeeded());
                }
            }

            @Override
            public void onError(@NonNull FirebaseRemoteConfigException error) {
                Log.w(TAG, "Remote Config real-time update error: " + error.getMessage());
            }
        });
    }

    void checkForUpdate() {
        // Check cached/activated values immediately so a known forced update cannot be bypassed offline.
        checkAndShowIfNeeded();

        remoteConfig.fetchAndActivate()
                .addOnCompleteListener(activity, task -> {
                    if (task.isSuccessful()) {
                        checkAndShowIfNeeded();
                    } else if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Remote Config fetch failed.");
                    }
                });
    }

    void onResume() {
        checkAndShowIfNeeded();
    }

    void onDestroy() {
        if (updateListenerReg != null) {
            updateListenerReg.remove();
            updateListenerReg = null;
        }
        dismissDialog();
    }

    private void checkAndShowIfNeeded() {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        boolean enabled = remoteConfig.getBoolean(KEY_FORCE_UPDATE_ENABLED);
        long minVersionCode = remoteConfig.getLong(KEY_MIN_VERSION_CODE);
        boolean mustUpdate = enabled && BuildConfig.VERSION_CODE < minVersionCode;

        if (!mustUpdate) {
            dismissDialog();
            return;
        }

        String latestVersion = nonEmptyOrFallback(
                remoteConfig.getString(KEY_LATEST_VERSION_NAME),
                BuildConfig.VERSION_NAME
        );
        String title = nonEmptyOrFallback(
                remoteConfig.getString(KEY_UPDATE_TITLE),
                activity.getString(R.string.update_default_title)
        );
        String message = nonEmptyOrFallback(
                remoteConfig.getString(KEY_UPDATE_MESSAGE),
                activity.getString(R.string.update_default_message)
        );
        String updateUrl = nonEmptyOrFallback(
                remoteConfig.getString(KEY_UPDATE_URL),
                activity.getString(R.string.play_store_url)
        );

        showForceUpdateDialog(title, message, latestVersion, updateUrl);
    }

    private void showForceUpdateDialog(
            @NonNull String title,
            @NonNull String message,
            @NonNull String latestVersion,
            @NonNull String updateUrl
    ) {
        if (updateDialog != null && updateDialog.isShowing()) {
            bindDialogContent(updateDialog, title, message, latestVersion, updateUrl);
            return;
        }

        View content = LayoutInflater.from(activity).inflate(
                R.layout.dialog_force_update,
                activity.findViewById(android.R.id.content),
                false
        );

        ComponentDialog dialog = new ComponentDialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(content);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.getOnBackPressedDispatcher().addCallback(dialog, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                activity.finishAffinity();
            }
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            int maxWidthPx = (int) (360 * dm.density);
            int width = Math.min((int) (dm.widthPixels * 0.88f), maxWidthPx);
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }

        bindDialogContent(dialog, title, message, latestVersion, updateUrl);
        updateDialog = dialog;
        dialog.show();
    }

    private void bindDialogContent(
            @NonNull Dialog dialog,
            @NonNull String title,
            @NonNull String message,
            @NonNull String latestVersion,
            @NonNull String updateUrl
    ) {
        TextView titleView = dialog.findViewById(R.id.updateDialogTitle);
        TextView messageView = dialog.findViewById(R.id.updateDialogMessage);
        TextView currentChip = dialog.findViewById(R.id.updateCurrentVersion);
        TextView latestChip = dialog.findViewById(R.id.updateLatestVersion);
        Button btnUpdate = dialog.findViewById(R.id.btnUpdateNow);

        if (titleView != null) {
            titleView.setText(title);
        }
        if (messageView != null) {
            messageView.setText(message);
        }
        if (currentChip != null) {
            currentChip.setText(activity.getString(R.string.version_label, BuildConfig.VERSION_NAME));
        }
        if (latestChip != null) {
            latestChip.setText(activity.getString(R.string.version_label, latestVersion));
        }
        if (btnUpdate != null) {
            btnUpdate.setOnClickListener(v -> openUpdateUrl(updateUrl));
        }
    }

    private void openUpdateUrl(@NonNull String rawUrl) {
        String url = rawUrl.trim();
        try {
            // If pointing to Play Store, prefer opening the native Play Store app first.
            if (url.contains("play.google.com/store/apps/details")) {
                Uri webUri = Uri.parse(url);
                String pkg = webUri.getQueryParameter("id");
                if (pkg != null && !pkg.isEmpty()) {
                    try {
                        Intent marketIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg));
                        marketIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        activity.startActivity(marketIntent);
                        return;
                    } catch (ActivityNotFoundException ignored) {
                        // Fall through to browser link.
                    }
                }
            }
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(activity, R.string.update_link_error, Toast.LENGTH_LONG).show();
        }
    }

    private void dismissDialog() {
        if (updateDialog != null) {
            if (updateDialog.isShowing()) {
                updateDialog.dismiss();
            }
            updateDialog = null;
        }
    }

    @NonNull
    private static String nonEmptyOrFallback(String value, @NonNull String fallback) {
        return (value != null && !value.trim().isEmpty()) ? value.trim() : fallback;
    }
}
