package com.app.KwataJob.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "wallet_transactions")
@Data
public class WalletTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    @JsonIgnore
    private Wallet wallet;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montant;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal soldeApres;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut statut = Statut.COMPLETEE;

    private String provider;
    private String referenceExterne;
    @Column(unique = true, length = 128)
    private String externalTransactionId;
    private String description;

    @CreationTimestamp
    private LocalDateTime creeLe;

    public enum Type { DEPOT, RETRAIT, PAIEMENT, RECEPTION, COMMISSION, REMBOURSEMENT }
    public enum Statut { EN_ATTENTE, COMPLETEE, ECHOUEE }
}
