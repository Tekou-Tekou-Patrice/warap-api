package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.AppNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppNotificationRepo extends JpaRepository<AppNotification, UUID> {
    List<AppNotification> findTop100ByRecipientIdOrderByCreeLeDesc(UUID recipientId);

    Optional<AppNotification> findByIdAndRecipientId(UUID id, UUID recipientId);
}
