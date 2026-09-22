package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Entreprise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface EntrepriseRepo extends JpaRepository<Entreprise, UUID> {
    java.util.Optional<Entreprise> findByUserId(UUID userId);
    @Query("""
        select e from Entreprise e
        where lower(coalesce(e.nom, '')) like lower(concat('%', :query, '%'))
           or lower(coalesce(e.description, '')) like lower(concat('%', :query, '%'))
           or lower(coalesce(e.ville, '')) like lower(concat('%', :query, '%'))
           or lower(coalesce(e.secteur, '')) like lower(concat('%', :query, '%'))
        order by e.nom
        """)
    List<Entreprise> search(@Param("query") String query);
}
