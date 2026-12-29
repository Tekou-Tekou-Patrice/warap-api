package com.app.KwataJob.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Candidature {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "besoin_id", nullable = false)
    @JsonIgnore
    private Announce besoin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "travailleur_id", nullable = false)
    @JsonIgnore
    private User travailleur;

    private Double devis;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    private StatutCandidature statut = StatutCandidature.EN_ATTENTE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(32) default 'NOUVELLE'")
    private EtapeRecrutement etapeRecrutement = EtapeRecrutement.NOUVELLE;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @JsonProperty("besoinId")
    public UUID besoinId() {
        return besoin == null ? null : besoin.getId();
    }

    @JsonProperty("besoinTitre")
    public String besoinTitre() {
        return besoin == null ? null : besoin.getTitre();
    }

    @JsonProperty("travailleurId")
    public UUID travailleurId() {
        return travailleur == null ? null : travailleur.getId();
    }

    @JsonProperty("travailleurTelephone")
    public String travailleurTelephone() {
        return travailleur == null ? null : travailleur.getTelephone();
    }

    public enum StatutCandidature { EN_ATTENTE, ACCEPTEE, REFUSEE, RETIREE }
    public enum EtapeRecrutement {
        NOUVELLE, A_ETUDIER, PRESELECTIONNEE, ENTRETIEN_PLANIFIE,
        OFFRE_EMISE, EMBAUCHEE, REFUSEE
    }
}
