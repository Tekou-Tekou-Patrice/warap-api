package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Signalement {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "auteur_id")
    private User auteur;

    private String typeCible;
    private UUID cibleId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String motif;

    @Enumerated(EnumType.STRING)
    private StatutSignalement statut = StatutSignalement.OUVERT;

    @CreationTimestamp
    private LocalDateTime creeLe;

    public enum StatutSignalement { OUVERT, EN_COURS, TRAITE, REJETE }
}
