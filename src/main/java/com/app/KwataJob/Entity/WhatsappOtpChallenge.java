package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(
        name = "whatsapp_otp_challenges",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_whatsapp_otp_phone_purpose",
                columnNames = {"telephone", "purpose"}),
        indexes = @Index(name = "idx_whatsapp_otp_expires_at", columnList = "expires_at"))
public class WhatsappOtpChallenge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String telephone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Purpose purpose;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "last_sent_at", nullable = false)
    private LocalDateTime lastSentAt;

    @Column(name = "window_started_at", nullable = false)
    private LocalDateTime windowStartedAt;

    @Column(name = "send_count", nullable = false)
    private int sendCount;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Version
    @Column(nullable = false)
    private long version;

    public enum Purpose {
        REGISTRATION,
        PASSWORD_RESET
    }
}
