package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Commentaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommentaireRepo extends JpaRepository<Commentaire, UUID> {
    List<Commentaire> findByPublicationIdOrderByCreeLeAsc(UUID publicationId);
}
