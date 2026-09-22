package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "subscription_requests")
@Data
public class SubscriptionRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus statut = RequestStatus.EN_ATTENTE;

    private LocalDateTime expireLe;
    private Integer videosRestantes;

    @CreationTimestamp
    private LocalDateTime creeLe;

    public enum SubscriptionType { PAR_VIDEO, MENSUEL, ANNUEL }
    public enum RequestStatus { EN_ATTENTE, ACCEPTEE, REFUSEE }
}
