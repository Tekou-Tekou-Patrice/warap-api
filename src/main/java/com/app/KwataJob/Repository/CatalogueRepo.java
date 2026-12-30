package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Produit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogueRepo extends JpaRepository<Produit, UUID> {
    @EntityGraph(attributePaths = {"photos", "user.profil"})
    List<Produit> findByStatut(Produit.StatutProduit statut);

    @EntityGraph(attributePaths = {"photos", "user.profil"})
    List<Produit> findByVilleIgnoreCase(String ville);

    @EntityGraph(attributePaths = {"photos", "user.profil"})
    List<Produit> findByCategorieIgnoreCase(String categorie);

    @EntityGraph(attributePaths = {"photos", "user.profil"})
    List<Produit> findByUserId(UUID userId);

    long countByUserId(UUID userId);

    @EntityGraph(attributePaths = {"photos", "user.profil"})
    List<Produit> findAllByOrderByVuesCountDesc();

    @EntityGraph(attributePaths = {"photos", "user.profil"})
    @Override
    Optional<Produit> findById(UUID id);

    @EntityGraph(attributePaths = {"photos", "user.profil"})
    @Override
    List<Produit> findAll();

    @Modifying
    @Query("update Produit p set p.vuesCount = p.vuesCount + 1 where p.id = :id")
    int incrementViews(@Param("id") UUID id);

    @Query(value = "select * from produit where id = :id for update", nativeQuery = true)
    java.util.Optional<Produit> findByIdForUpdate(@Param("id") UUID id);
}
