package com.app.KwataJob.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "evenement_inscriptions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_evenement_inscription_user",
                columnNames = {"evenement_id", "participant_id"}))
@Data
public class EvenementInscription {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evenement_id", nullable = false)
    @JsonIgnore
    private EntrepriseEvenement evenement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    @JsonIgnore
    private User participant;

    @Column(nullable = false, length = 160)
    private String nom;

    @Column(nullable = false, length = 40)
    private String telephone;

    @Column(length = 160)
    private String email;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montantInitial;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal reduction;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montantPaye;

    @Column(nullable = false, precision = 19, scale = 2)
    @JsonIgnore
    private BigDecimal commissionAmbassadeur;

    @Column(length = 32)
    private String codePromo;

    @CreationTimestamp
    private LocalDateTime creeLe;
}
