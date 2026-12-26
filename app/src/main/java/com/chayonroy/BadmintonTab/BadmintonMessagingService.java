package com.chayonroy.BadmintonTab;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

public class BadmintonMessagingService extends FirebaseMessagingService {
    private static final String TAG = "BadmintonFCM";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        Map<String, String> data = remoteMessage.getData();
        RemoteMessage.Notification notification = remoteMessage.getNotification();

        String title = NotificationHelper.firstNonEmpty(
                notification != null ? notification.getTitle() : null,
                data.get(NotificationHelper.KEY_TITLE)
        );
        String body = NotificationHelper.firstNonEmpty(
                notification != null ? notification.getBody() : null,
                data.get(NotificationHelper.KEY_BODY)
        );
        String imageUrl = NotificationHelper.firstNonEmpty(
                notification != null && notification.getImageUrl() != null
                        ? notification.getImageUrl().toString()
                        : null,
                data.get(NotificationHelper.KEY_IMAGE_URL)
        );
        String targetActivity = NotificationHelper.firstNonEmpty(
                data.get(NotificationHelper.KEY_TARGET_ACTIVITY),
                data.get(NotificationHelper.KEY_ACTIVITY_ALT),
                data.get(NotificationHelper.KEY_SCREEN_ALT)
        );

        NotificationHelper.showNotification(
                this,
                title,
                body,
                imageUrl,
                targetActivity,
                data
        );
    }

    @Override
    public void onNewToken(@NonNull String token) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "FCM registration token: " + token);
        }
        FirebaseMessaging.getInstance().subscribeToTopic(NotificationHelper.DEFAULT_TOPIC);
    }
}
