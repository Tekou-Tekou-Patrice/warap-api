package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.RecruitmentInterview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface RecruitmentInterviewRepo extends JpaRepository<RecruitmentInterview, UUID> {
    List<RecruitmentInterview> findByEntrepriseIdOrderByDateHeureAsc(UUID entrepriseId);
    long countByEntrepriseIdAndStatutAndDateHeureAfter(
            UUID entrepriseId, RecruitmentInterview.StatutEntretien statut, LocalDateTime dateHeure);
    boolean existsByEntrepriseIdAndCandidatureIdAndStatut(
            UUID entrepriseId, UUID candidatureId, RecruitmentInterview.StatutEntretien statut);
}
