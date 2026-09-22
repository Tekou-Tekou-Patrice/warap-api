package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Signalement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SignalementRepo extends JpaRepository<Signalement, UUID> {
    List<Signalement> findByStatutOrderByCreeLeAsc(Signalement.StatutSignalement statut);
}
