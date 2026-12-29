package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.EntrepriseEvenement;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EntrepriseEvenementRepo extends JpaRepository<EntrepriseEvenement, UUID> {
    List<EntrepriseEvenement> findByStatutAndDateDebutGreaterThanEqualOrderByDateDebutAsc(
            EntrepriseEvenement.Statut statut, LocalDateTime dateDebut);

    List<EntrepriseEvenement> findByEntrepriseUserIdOrderByDateDebutDesc(UUID entrepriseUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select event from EntrepriseEvenement event where event.id = :id")
    Optional<EntrepriseEvenement> findByIdForUpdate(@Param("id") UUID id);
}
