package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.EvenementInscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EvenementInscriptionRepo extends JpaRepository<EvenementInscription, UUID> {
    long countByEvenementId(UUID evenementId);

    boolean existsByEvenementIdAndParticipantId(UUID evenementId, UUID participantId);

    List<EvenementInscription> findByEvenementIdOrderByCreeLeDesc(UUID evenementId);
}
