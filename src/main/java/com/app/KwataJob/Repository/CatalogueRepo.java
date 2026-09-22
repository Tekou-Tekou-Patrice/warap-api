package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Produit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CatalogueRepo extends JpaRepository<Produit, UUID> {
    List<Produit> findByStatut(Produit.StatutProduit statut);
    List<Produit> findByVilleIgnoreCase(String ville);
    List<Produit> findByCategorieIgnoreCase(String categorie);
    List<Produit> findByUserId(UUID userId);
    long countByUserId(UUID userId);
}
