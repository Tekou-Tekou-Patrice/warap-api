package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Announce;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AnnounceRepo extends JpaRepository<Announce, UUID> {
    List<Announce> findByTypeAndStatut(Announce.TypeAnnounce type, Announce.StatutAnnounce statut);
    List<Announce> findByMetierIgnoreCaseAndVilleIgnoreCaseAndStatut(
            String metier, String ville, Announce.StatutAnnounce statut);
    List<Announce> findByUserId(UUID userId);
    long countByUserId(UUID userId);
}
