package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.PublicationLike;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PublicationLikeRepo extends JpaRepository<PublicationLike, UUID> {
    boolean existsByPublicationIdAndUserId(UUID publicationId, UUID userId);
    PublicationLike findByPublicationIdAndUserId(UUID publicationId, UUID userId);
    long countByPublicationId(UUID publicationId);
}
