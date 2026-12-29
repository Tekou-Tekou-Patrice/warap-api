package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.AppNotification;
import com.app.KwataJob.Entity.DevicePushToken;
import com.app.KwataJob.Repository.DevicePushTokenRepo;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class FirebasePushService {
    private static final Logger log = LoggerFactory.getLogger(FirebasePushService.class);

    private final DevicePushTokenRepo tokenRepo;

    @Value("${kwatajob.push.enabled:false}")
    private boolean enabled;

    @Value("${kwatajob.firebase.project-id:}")
    private String projectId;

    private FirebaseMessaging messaging;

    @PostConstruct
    void initialize() {
        if (!enabled) {
            log.info("Firebase push notifications are disabled");
            return;
        }
        try {
            FirebaseApp app = FirebaseApp.getApps().stream()
                    .filter(candidate -> candidate.getName().equals(FirebaseApp.DEFAULT_APP_NAME))
                    .findFirst()
                    .orElse(null);
            if (app == null) {
                FirebaseOptions.Builder options = FirebaseOptions.builder()
                        .setCredentials(com.google.auth.oauth2.GoogleCredentials.getApplicationDefault());
                if (!projectId.isBlank()) options.setProjectId(projectId);
                app = FirebaseApp.initializeApp(options.build());
            }
            messaging = FirebaseMessaging.getInstance(app);
            log.info("Firebase push notifications initialized");
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Firebase push is enabled, but Application Default Credentials are unavailable",
                    exception);
        }
    }

    public void send(AppNotification notification, Map<String, String> data) {
        if (!enabled || messaging == null) return;
        List<DevicePushToken> tokens =
                tokenRepo.findByUserId(notification.getRecipient().getId());
        if (tokens.isEmpty()) return;

        Map<String, String> payload = new HashMap<>(data);
        payload.put("notificationId", notification.getId().toString());
        payload.put("type", notification.getType());
        for (DevicePushToken device : tokens) {
            Message message = Message.builder()
                    .setToken(device.getToken())
                    .setNotification(Notification.builder()
                            .setTitle(notification.getTitre())
                            .setBody(notification.getMessage())
                            .build())
                    .putAllData(payload)
                    .build();
            try {
                messaging.send(message);
            } catch (com.google.firebase.messaging.FirebaseMessagingException exception) {
                if (exception.getMessagingErrorCode()
                        == com.google.firebase.messaging.MessagingErrorCode.UNREGISTERED) {
                    tokenRepo.delete(device);
                    log.info("Removed an expired FCM token for user {}", notification.getRecipient().getId());
                } else {
                    log.warn("Could not send FCM notification {}: {}",
                            notification.getId(), exception.getMessage());
                }
            }
        }
    }
}
