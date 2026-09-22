package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Mission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

import java.util.Optional;

public interface MissionRepo extends JpaRepository<Mission, UUID> {
    List<Mission> findByClientIdOrTravailleurId(UUID clientId, UUID travailleurId);
    Optional<Mission> findByBesoinId(UUID besoinId);
}
