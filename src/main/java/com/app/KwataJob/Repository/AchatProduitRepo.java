package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.AchatProduit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AchatProduitRepo extends JpaRepository<AchatProduit, UUID> {
    List<AchatProduit> findAllByOrderByCreeLeDesc();

    List<AchatProduit> findByVendeurIdAndCodePromoIgnoreCase(UUID vendeurId, String codePromo);
}
