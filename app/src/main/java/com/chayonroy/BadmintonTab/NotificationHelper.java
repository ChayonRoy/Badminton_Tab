package com.chayonroy.BadmintonTab;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

final class NotificationHelper {
    private static final String TAG = "NotificationHelper";

    static final String DEFAULT_TOPIC = "all_users";
    static final String KEY_TARGET_ACTIVITY = "target_activity";
    static final String KEY_ACTIVITY_ALT = "activity";
    static final String KEY_SCREEN_ALT = "screen";
    static final String KEY_IMAGE_URL = "image";
    static final String KEY_TITLE = "title";
    static final String KEY_BODY = "body";
    static final String KEY_FROM_NOTIFICATION = "from_push_notification";

    private static final int IMAGE_CONNECT_TIMEOUT_MS = 8000;
    private static final int IMAGE_READ_TIMEOUT_MS = 10000;
    private static final int MAX_IMAGE_DIM_PX = 1024;

    private static final AtomicInteger NEXT_NOTIFICATION_ID = new AtomicInteger(1000);

    private NotificationHelper() {
    }

    static void createNotificationChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        String channelId = context.getString(R.string.default_notification_channel_id);
        CharSequence name = context.getString(R.string.default_notification_channel_name);
        String description = context.getString(R.string.default_notification_channel_desc);

        NotificationChannel channel = new NotificationChannel(
                channelId,
                name,
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(description);
        channel.enableVibration(true);

        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    static boolean hasNotificationPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled();
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    static void showNotification(
            @NonNull Context context,
            @Nullable String title,
            @Nullable String body,
            @Nullable String imageUrl,
            @Nullable String targetActivity,
            @Nullable Map<String, String> data
    ) {
        createNotificationChannel(context);

        if (!hasNotificationPermission(context)) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted; skipping notification display.");
            return;
        }

        String finalTitle = (title != null && !title.trim().isEmpty())
                ? title.trim()
                : context.getString(R.string.app_name);
        String finalBody = body != null ? body.trim() : "";

        Intent targetIntent = buildTargetIntent(context, targetActivity, data);
        int notificationId = NEXT_NOTIFICATION_ID.getAndIncrement();

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                targetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String channelId = context.getString(R.string.default_notification_channel_id);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_notification)
                .setColor(ContextCompat.getColor(context, R.color.home_text))
                .setContentTitle(finalTitle)
                .setContentText(finalBody)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        Bitmap bigImage = (imageUrl != null && !imageUrl.trim().isEmpty())
                ? downloadBitmap(imageUrl.trim())
                : null;

        if (bigImage != null) {
            builder.setLargeIcon(bigImage)
                    .setStyle(new NotificationCompat.BigPictureStyle()
                            .bigPicture(bigImage)
                            .bigLargeIcon((Bitmap) null)
                            .setBigContentTitle(finalTitle)
                            .setSummaryText(finalBody));
        } else if (!finalBody.isEmpty()) {
            builder.setStyle(new NotificationCompat.BigTextStyle()
                    .bigText(finalBody)
                    .setBigContentTitle(finalTitle));
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException e) {
            Log.w(TAG, "Unable to post notification due to missing permission.", e);
        }
    }

    /**
     * Handles background-delivered FCM notification taps where Android opens the launcher
     * activity with the FCM data payload attached as Intent extras.
     */
    static boolean handleLaunchIntent(@NonNull Activity activity, @Nullable Intent intent) {
        if (intent == null || intent.getExtras() == null) {
            return false;
        }
        if (intent.getBooleanExtra(KEY_FROM_NOTIFICATION, false)) {
            return false;
        }
        Bundle extras = intent.getExtras();
        String target = extractTargetActivity(extras);
        if (target == null || target.trim().isEmpty()) {
            return false;
        }

        Class<?> targetClass = resolveActivityClass(target);
        if (targetClass == null || targetClass.equals(activity.getClass())) {
            return false;
        }

        // Consume routing keys so configuration changes do not re-trigger navigation.
        intent.removeExtra(KEY_TARGET_ACTIVITY);
        intent.removeExtra(KEY_ACTIVITY_ALT);
        intent.removeExtra(KEY_SCREEN_ALT);

        Intent dest = new Intent(activity, targetClass);
        copyExtrasToIntent(extras, dest);
        dest.putExtra(KEY_FROM_NOTIFICATION, true);
        activity.startActivity(dest);
        return true;
    }

    @NonNull
    static Intent buildTargetIntent(
            @NonNull Context context,
            @Nullable String targetActivity,
            @Nullable Map<String, String> data
    ) {
        String resolvedKey = targetActivity;
        if ((resolvedKey == null || resolvedKey.trim().isEmpty()) && data != null) {
            resolvedKey = firstNonEmpty(
                    data.get(KEY_TARGET_ACTIVITY),
                    data.get(KEY_ACTIVITY_ALT),
                    data.get(KEY_SCREEN_ALT)
            );
        }

        Class<?> targetClass = resolveActivityClass(resolvedKey);
        if (targetClass == null) {
            targetClass = MainActivity.class;
        }

        Intent intent = new Intent(context, targetClass);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (targetClass.equals(MainActivity.class)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }
        intent.putExtra(KEY_FROM_NOTIFICATION, true);

        if (data != null) {
            for (Map.Entry<String, String> entry : data.entrySet()) {
                String key = entry.getKey();
                String val = entry.getValue();
                if (key == null || val == null || isRoutingMetaKey(key)) {
                    continue;
                }
                putTypedExtra(intent, key, val);
            }
        }
        return intent;
    }

    @Nullable
    static Class<?> resolveActivityClass(@Nullable String rawTarget) {
        if (rawTarget == null || rawTarget.trim().isEmpty()) {
            return null;
        }
        String normalized = rawTarget.trim()
                .toLowerCase(Locale.US)
                .replace("-", "_")
                .replace(" ", "_");

        // Strip package prefix if caller passed a fully qualified class name.
        int lastDot = normalized.lastIndexOf('.');
        if (lastDot >= 0 && lastDot < normalized.length() - 1) {
            normalized = normalized.substring(lastDot + 1);
        }

        switch (normalized) {
            case "main":
            case "home":
            case "mainactivity":
                return MainActivity.class;
            case "single_form":
            case "singles_form":
            case "singleformactivity":
                return SingleFormActivity.class;
            case "doubles_choice":
            case "doubleschoiceactivity":
                return DoublesChoiceActivity.class;
            case "doubles_form":
            case "double_service_form":
            case "doublesformactivity":
                return DoublesFormActivity.class;
            case "intl_form":
            case "international_form":
            case "international_doubles_form":
            case "internationaldobulesformactivity":
            case "internationaldoublesformactivity":
                return InternationalDobulesFormActivity.class;
            case "singles":
            case "singles_match":
            case "singlesactivity":
                return SinglesActivity.class;
            case "doubles":
            case "double_service":
            case "doubles_match":
            case "doublesactivity":
                return DoublesActivity.class;
            case "international_doubles":
            case "intl_doubles":
            case "internationaldoublesactivity":
                return InternationalDoublesActivity.class;
            case "game_over":
            case "gameover":
                return GameOver.class;
            default:
                return null;
        }
    }

    @Nullable
    static String firstNonEmpty(@Nullable String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return null;
    }

    @Nullable
    private static String extractTargetActivity(@NonNull Bundle extras) {
        return firstNonEmpty(
                extras.getString(KEY_TARGET_ACTIVITY),
                extras.getString(KEY_ACTIVITY_ALT),
                extras.getString(KEY_SCREEN_ALT)
        );
    }

    private static void copyExtrasToIntent(@NonNull Bundle source, @NonNull Intent dest) {
        for (String key : source.keySet()) {
            if (key == null || isRoutingMetaKey(key) || key.startsWith("google.") || key.startsWith("gcm.")) {
                continue;
            }
            Object value = source.get(key);
            if (value instanceof String) {
                putTypedExtra(dest, key, (String) value);
            } else if (value instanceof Integer) {
                dest.putExtra(key, (Integer) value);
            } else if (value instanceof Boolean) {
                dest.putExtra(key, (Boolean) value);
            }
        }
    }

    private static boolean isRoutingMetaKey(@NonNull String key) {
        return KEY_TARGET_ACTIVITY.equals(key)
                || KEY_ACTIVITY_ALT.equals(key)
                || KEY_SCREEN_ALT.equals(key)
                || KEY_IMAGE_URL.equals(key)
                || KEY_TITLE.equals(key)
                || KEY_BODY.equals(key)
                || KEY_FROM_NOTIFICATION.equals(key)
                || "from".equals(key)
                || "collapse_key".equals(key);
    }

    private static void putTypedExtra(@NonNull Intent intent, @NonNull String key, @NonNull String value) {
        if ("serveA".equals(key)
                || "serveB".equals(key)
                || "val_serve_a".equals(key)
                || "val_serve_b".equals(key)
                || "a".equals(key)
                || "b".equals(key)) {
            try {
                intent.putExtra(key, Integer.parseInt(value.trim()));
                return;
            } catch (NumberFormatException ignored) {
                // Fall through and store as String.
            }
        }
        intent.putExtra(key, value);
    }

    @Nullable
    private static Bitmap downloadBitmap(@NonNull String urlString) {
        if (!urlString.startsWith("https://") && !urlString.startsWith("http://")) {
            return null;
        }
        HttpURLConnection connection = null;
        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(IMAGE_CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(IMAGE_READ_TIMEOUT_MS);
            connection.setDoInput(true);
            connection.setInstanceFollowRedirects(true);
            connection.connect();

            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                return null;
            }

            // Read bytes once, then downsample safely for notification display.
            try (InputStream input = connection.getInputStream()) {
                Bitmap raw = BitmapFactory.decodeStream(input);
                if (raw == null) {
                    return null;
                }
                int w = raw.getWidth();
                int h = raw.getHeight();
                if (w > MAX_IMAGE_DIM_PX || h > MAX_IMAGE_DIM_PX) {
                    float scale = Math.min(MAX_IMAGE_DIM_PX / (float) w, MAX_IMAGE_DIM_PX / (float) h);
                    Bitmap scaled = Bitmap.createScaledBitmap(
                            raw,
                            Math.max(1, Math.round(w * scale)),
                            Math.max(1, Math.round(h * scale)),
                            true
                    );
                    if (scaled != raw) {
                        raw.recycle();
                    }
                    return scaled;
                }
                return raw;
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to download notification image: " + urlString, e);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
