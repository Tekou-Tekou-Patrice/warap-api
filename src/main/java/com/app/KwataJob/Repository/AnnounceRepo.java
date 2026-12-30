package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Announce;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AnnounceRepo extends JpaRepository<Announce, UUID> {
    @EntityGraph(attributePaths = "user.profil")
    List<Announce> findByTypeAndStatut(Announce.TypeAnnounce type, Announce.StatutAnnounce statut);

    @EntityGraph(attributePaths = "user.profil")
    List<Announce> findByMetierIgnoreCaseAndVilleIgnoreCaseAndStatut(
            String metier, String ville, Announce.StatutAnnounce statut);

    @EntityGraph(attributePaths = "user.profil")
    List<Announce> findByUserId(UUID userId);

    @EntityGraph(attributePaths = "user.profil")
    @Override
    Optional<Announce> findById(UUID id);

    @EntityGraph(attributePaths = "user.profil")
    @Override
    List<Announce> findAll();

    long countByUserId(UUID userId);
}
