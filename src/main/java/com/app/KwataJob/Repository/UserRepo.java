package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface UserRepo extends JpaRepository<User, UUID> {
    Optional<User> findByTelephone(String telephone);
    boolean existsByTelephone(String telephone);
    boolean existsByPromoCode(String promoCode);
    List<User> findByRoleAndPromoCodeIsNull(User.Role role);
}
