package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.DevicePushToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DevicePushTokenRepo extends JpaRepository<DevicePushToken, UUID> {
    List<DevicePushToken> findByUserId(UUID userId);

    Optional<DevicePushToken> findByToken(String token);

    void deleteByToken(String token);
}
