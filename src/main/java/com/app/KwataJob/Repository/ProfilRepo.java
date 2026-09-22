package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Profil;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProfilRepo extends JpaRepository<Profil, UUID> {
    @Query("select p from Profil p where p.user.id = :userId")
    Optional<Profil> findByUserId(@Param("userId") UUID userId);
    List<Profil> findByVilleIgnoreCase(String ville);
    List<Profil> findByVilleIgnoreCaseAndNoteMoyenneGreaterThanEqual(String ville, Double note);
    List<Profil> findByType(Profil.TypeProfil type);

    @Query("""
        select p from Profil p
        where lower(coalesce(p.nom, '')) like lower(concat('%', :query, '%'))
           or lower(coalesce(p.bio, '')) like lower(concat('%', :query, '%'))
           or lower(coalesce(p.ville, '')) like lower(concat('%', :query, '%'))
        order by p.nom
        """)
    List<Profil> search(@Param("query") String query);

    @Query("""
        select p from Profil p
        where p.type = :type
          and (
            lower(coalesce(p.nom, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(p.bio, '')) like lower(concat('%', :query, '%'))
            or lower(coalesce(p.ville, '')) like lower(concat('%', :query, '%'))
          )
        order by p.nom
        """)
    List<Profil> searchByType(@Param("query") String query,
                              @Param("type") Profil.TypeProfil type);
}
