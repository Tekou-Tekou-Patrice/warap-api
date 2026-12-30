package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Commentaire;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommentaireRepo extends JpaRepository<Commentaire, UUID> {
    @EntityGraph(attributePaths = "auteur.profil")
    List<Commentaire> findByPublicationIdOrderByCreeLeAsc(UUID publicationId);

    @EntityGraph(attributePaths = "auteur.profil")
    @Override
    Optional<Commentaire> findById(UUID id);
}
