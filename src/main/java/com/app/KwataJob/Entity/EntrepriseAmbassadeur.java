package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "entreprise_ambassadeurs",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_entreprise_ambassadeur",
                columnNames = {"entreprise_user_id", "ambassadeur_user_id"}))
@Data
public class EntrepriseAmbassadeur {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_user_id", nullable = false)
    private User entrepriseUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ambassadeur_user_id", nullable = false)
    private User ambassadeur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut = Statut.EN_ATTENTE;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionPercent;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @UpdateTimestamp
    private LocalDateTime modifieLe;

    public enum Statut {
        EN_ATTENTE,
        ACCEPTEE,
        REFUSEE,
        REVOQUEE
    }
}
