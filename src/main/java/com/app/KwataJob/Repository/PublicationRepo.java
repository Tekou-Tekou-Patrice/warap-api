package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Publication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PublicationRepo extends JpaRepository<Publication, UUID> {
    List<Publication> findByStatutOrderByCreeLeDesc(Publication.StatutPublication statut);
    List<Publication> findByAuteurIdOrderByCreeLeDesc(UUID auteurId);
    List<Publication> findByAuteurIdAndTypeOrderByCreeLeDesc(
            UUID auteurId, Publication.TypePublication type);
    List<Publication> findByAuteurIdAndTypeAndStatutOrderByCreeLeDesc(
            UUID auteurId, Publication.TypePublication type,
            Publication.StatutPublication statut);
    long countByAuteurIdAndType(UUID auteurId, Publication.TypePublication type);
}
