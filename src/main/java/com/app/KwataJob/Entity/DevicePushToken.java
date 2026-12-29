package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "device_push_tokens", uniqueConstraints = {
        @UniqueConstraint(name = "uk_device_push_token", columnNames = "token")
})
@Data
public class DevicePushToken {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 4096)
    private String token;

    @Column(nullable = false, length = 20)
    private String platform;

    @UpdateTimestamp
    private LocalDateTime majLe;
}
