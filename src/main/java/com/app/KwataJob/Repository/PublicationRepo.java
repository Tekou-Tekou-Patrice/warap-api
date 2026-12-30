package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Publication;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PublicationRepo extends JpaRepository<Publication, UUID> {
    @EntityGraph(attributePaths = "auteur.profil")
    List<Publication> findByStatutOrderByCreeLeDesc(Publication.StatutPublication statut);

    @EntityGraph(attributePaths = "auteur.profil")
    List<Publication> findByAuteurIdOrderByCreeLeDesc(UUID auteurId);

    @EntityGraph(attributePaths = "auteur.profil")
    List<Publication> findByAuteurIdAndTypeOrderByCreeLeDesc(
            UUID auteurId, Publication.TypePublication type);

    @EntityGraph(attributePaths = "auteur.profil")
    List<Publication> findByAuteurIdAndTypeAndStatutOrderByCreeLeDesc(
            UUID auteurId, Publication.TypePublication type,
            Publication.StatutPublication statut);

    @EntityGraph(attributePaths = "auteur.profil")
    @Override
    Optional<Publication> findById(UUID id);

    @EntityGraph(attributePaths = "auteur.profil")
    @Override
    List<Publication> findAll();

    long countByAuteurIdAndType(UUID auteurId, Publication.TypePublication type);
}
