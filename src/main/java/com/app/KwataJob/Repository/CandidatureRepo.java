package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CandidatureRepo extends JpaRepository<Candidature, UUID> {
    List<Candidature> findByBesoinId(UUID besoinId);
    List<Candidature> findByTravailleurId(UUID travailleurId);
}
