package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.WhatsappOtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface WhatsappOtpChallengeRepo extends JpaRepository<WhatsappOtpChallenge, Long> {
    Optional<WhatsappOtpChallenge> findByTelephoneAndPurpose(
            String telephone, WhatsappOtpChallenge.Purpose purpose);

    void deleteByTelephoneAndPurpose(String telephone, WhatsappOtpChallenge.Purpose purpose);

    void deleteByExpiresAtBefore(LocalDateTime cutoff);
}
