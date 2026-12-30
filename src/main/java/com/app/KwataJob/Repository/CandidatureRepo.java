package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Candidature;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidatureRepo extends JpaRepository<Candidature, UUID> {
    @EntityGraph(attributePaths = {"besoin", "travailleur"})
    List<Candidature> findByBesoinId(UUID besoinId);

    @EntityGraph(attributePaths = {"besoin", "travailleur"})
    List<Candidature> findByTravailleurId(UUID travailleurId);

    @EntityGraph(attributePaths = {"besoin", "travailleur"})
    @Override
    Optional<Candidature> findById(UUID id);

    @Query("""
        select c from Candidature c
        join fetch c.besoin b
        join fetch c.travailleur t
        left join fetch t.profil
        where b.user.id = :userId
        order by c.creeLe desc
        """)
    List<Candidature> findForCompany(@Param("userId") UUID userId);

    @Query("""
        select c from Candidature c
        join fetch c.besoin b
        join fetch c.travailleur t
        left join fetch t.profil
        where c.id = :candidatureId and b.user.id = :userId
        """)
    Optional<Candidature> findCompanyCandidature(
            @Param("candidatureId") UUID candidatureId, @Param("userId") UUID userId);

    @Query("select count(c) from Candidature c where c.besoin.user.id = :userId")
    long countForCompany(@Param("userId") UUID userId);

    @Query("""
        select count(c) from Candidature c
        where c.besoin.user.id = :userId and c.etapeRecrutement = :stage
        """)
    long countForCompanyByStage(
            @Param("userId") UUID userId,
            @Param("stage") Candidature.EtapeRecrutement stage);
}
