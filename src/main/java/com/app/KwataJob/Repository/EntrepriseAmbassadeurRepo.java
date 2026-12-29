package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur.Statut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EntrepriseAmbassadeurRepo
        extends JpaRepository<EntrepriseAmbassadeur, UUID> {
    Optional<EntrepriseAmbassadeur> findByEntrepriseUserIdAndAmbassadeurId(
            UUID entrepriseUserId,
            UUID ambassadeurId);

    List<EntrepriseAmbassadeur> findByEntrepriseUserIdOrderByModifieLeDesc(
            UUID entrepriseUserId);

    List<EntrepriseAmbassadeur> findByAmbassadeurIdAndStatutInOrderByModifieLeDesc(
            UUID ambassadeurId,
            List<Statut> statuts);

    @Query("""
            select association from EntrepriseAmbassadeur association
            join fetch association.ambassadeur ambassadeur
            where association.entrepriseUser.id = :entrepriseUserId
              and ambassadeur.promoCode = :promoCode
              and association.statut = :statut
            """)
    Optional<EntrepriseAmbassadeur> findByEntrepriseAndPromoCodeAndStatut(
            @Param("entrepriseUserId") UUID entrepriseUserId,
            @Param("promoCode") String promoCode,
            @Param("statut") Statut statut);
}
