package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface UserRepo extends JpaRepository<User, UUID> {
    @EntityGraph(attributePaths = {"competences", "profil"})
    Optional<User> findByTelephone(String telephone);

    @EntityGraph(attributePaths = {"competences", "profil"})
    @Override
    Optional<User> findById(UUID id);

    @EntityGraph(attributePaths = {"competences", "profil"})
    @Override
    List<User> findAll();

    boolean existsByTelephone(String telephone);
    boolean existsByPromoCode(String promoCode);
    List<User> findByRoleAndPromoCodeIsNull(User.Role role);
}
