package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Evaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EvaluationRepo extends JpaRepository<Evaluation, UUID> {
    boolean existsByMissionIdAndAuteurId(UUID missionId, UUID auteurId);
}
