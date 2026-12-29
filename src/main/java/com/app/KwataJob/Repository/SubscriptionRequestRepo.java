package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.SubscriptionRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;

public interface SubscriptionRequestRepo extends JpaRepository<SubscriptionRequest, UUID> {
    List<SubscriptionRequest> findByUserIdAndStatutOrderByCreeLeDesc(
            UUID userId, SubscriptionRequest.RequestStatus statut);

    Optional<SubscriptionRequest> findFirstByUserIdAndStatutOrderByCreeLeDesc(
            UUID userId, SubscriptionRequest.RequestStatus statut);

    List<SubscriptionRequest> findByStatutAndExpireLeBefore(
            SubscriptionRequest.RequestStatus statut, LocalDateTime date);
}
