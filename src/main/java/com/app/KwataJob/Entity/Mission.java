package com.app.KwataJob.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Mission {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne
    @JoinColumn(name = "besoin_id", nullable = false, unique = true)
    @JsonIgnore
    private Announce besoin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    @JsonIgnore
    private User client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "travailleur_id", nullable = false)
    @JsonIgnore
    private User travailleur;

    private Double montant;

    @Enumerated(EnumType.STRING)
    private StatutMission statut = StatutMission.ACCEPTEE;

    @Column(columnDefinition = "TEXT")
    private String conditions;

    private boolean montantBloque = false;

    @CreationTimestamp
    private LocalDateTime creeLe;

    private LocalDateTime termineeLe;

    @com.fasterxml.jackson.annotation.JsonProperty("besoinId")
    public UUID besoinId() {
        return besoin == null ? null : besoin.getId();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("besoinTitre")
    public String besoinTitre() {
        return besoin == null ? null : besoin.getTitre();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("clientId")
    public UUID clientId() {
        return client == null ? null : client.getId();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("clientTelephone")
    public String clientTelephone() {
        return client == null ? null : client.getTelephone();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("travailleurId")
    public UUID travailleurId() {
        return travailleur == null ? null : travailleur.getId();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("travailleurTelephone")
    public String travailleurTelephone() {
        return travailleur == null ? null : travailleur.getTelephone();
    }

    public enum StatutMission { ACCEPTEE, EN_COURS, TERMINEE, LITIGE, ANNULEE }
}
