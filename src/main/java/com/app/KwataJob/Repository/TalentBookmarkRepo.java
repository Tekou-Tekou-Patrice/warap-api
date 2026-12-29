package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.TalentBookmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TalentBookmarkRepo extends JpaRepository<TalentBookmark, UUID> {
    List<TalentBookmark> findByEntrepriseIdOrderByCreeLeDesc(UUID entrepriseId);
    boolean existsByEntrepriseIdAndTalentId(UUID entrepriseId, UUID talentId);
    Optional<TalentBookmark> findByIdAndEntrepriseId(UUID id, UUID entrepriseId);
    long countByEntrepriseId(UUID entrepriseId);
}
