package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Mission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

import java.util.Optional;

public interface MissionRepo extends JpaRepository<Mission, UUID> {
    @EntityGraph(attributePaths = {"besoin", "client", "travailleur"})
    List<Mission> findByClientIdOrTravailleurId(UUID clientId, UUID travailleurId);

    @EntityGraph(attributePaths = {"besoin", "client", "travailleur"})
    Optional<Mission> findByBesoinId(UUID besoinId);

    @EntityGraph(attributePaths = {"besoin", "client", "travailleur"})
    @Override
    Optional<Mission> findById(UUID id);
}
