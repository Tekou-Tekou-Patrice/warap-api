package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.AppNotification;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.AppNotificationRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.WebSocket.NotificationWebSocketHandler;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppNotificationService {
    private final AppNotificationRepo notificationRepo;
    private final UserRepo userRepo;
    private final NotificationWebSocketHandler webSocketHandler;
    private final FirebasePushService pushService;
    private final ObjectMapper objectMapper;

    @Transactional
    public NotificationView create(
            UUID recipientId,
            String type,
            String title,
            String message,
            Map<String, String> data) {
        if (recipientId == null) return null;
        User recipient = userRepo.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Notification recipient does not exist: " + recipientId));
        AppNotification notification = new AppNotification();
        notification.setRecipient(recipient);
        notification.setType(type);
        notification.setTitre(title);
        notification.setMessage(message);
        notification.setDataJson(writeData(data));
        AppNotification saved = notificationRepo.save(notification);
        NotificationView view = view(saved, data);

        Runnable publish = () -> {
            webSocketHandler.send(recipientId, view);
            pushService.send(saved, data);
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            publish.run();
                        }
                    });
        } else {
            publish.run();
        }
        return view;
    }

    @Transactional
    public List<NotificationView> forUser(UUID userId) {
        if (!userRepo.existsById(userId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Utilisateur introuvable");
        }
        return notificationRepo.findTop100ByRecipientIdOrderByCreeLeDesc(userId)
                .stream()
                .map(notification -> view(notification, readData(notification.getDataJson())))
                .toList();
    }

    @Transactional
    public NotificationView markRead(UUID userId, UUID notificationId) {
        AppNotification notification = notificationRepo.findByIdAndRecipientId(
                        notificationId, userId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Notification introuvable"));
        if (notification.getLueLe() == null) {
            notification.setLueLe(LocalDateTime.now());
            notificationRepo.save(notification);
        }
        return view(notification, readData(notification.getDataJson()));
    }

    private NotificationView view(AppNotification notification, Map<String, String> data) {
        return new NotificationView(
                notification.getId(),
                notification.getType(),
                notification.getTitre(),
                notification.getMessage(),
                data,
                notification.getLueLe() != null,
                notification.getCreeLe());
    }

    private String writeData(Map<String, String> data) {
        try {
            return objectMapper.writeValueAsString(data == null ? Map.of() : data);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Invalid notification data", exception);
        }
    }

    private Map<String, String> readData(String data) {
        if (data == null || data.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(
                    data,
                    objectMapper.getTypeFactory().constructMapType(
                            Map.class, String.class, String.class));
        } catch (Exception exception) {
            throw new IllegalStateException("Stored notification data is invalid", exception);
        }
    }

    public record NotificationView(
            UUID id,
            String type,
            String titre,
            String message,
            Map<String, String> data,
            boolean lue,
            LocalDateTime creeLe) {}
}
