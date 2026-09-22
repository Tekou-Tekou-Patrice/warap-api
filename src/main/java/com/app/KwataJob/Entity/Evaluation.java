package com.app.KwataJob.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Evaluation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mission_id", nullable = false)
    @JsonIgnore
    private Mission mission;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auteur_id", nullable = false)
    @JsonIgnore
    private User auteur;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evalue_id", nullable = false)
    @JsonIgnore
    private User evalue;

    private int note;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @com.fasterxml.jackson.annotation.JsonProperty("missionId")
    public UUID missionId() {
        return mission == null ? null : mission.getId();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("auteurId")
    public UUID auteurId() {
        return auteur == null ? null : auteur.getId();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("auteurTelephone")
    public String auteurTelephone() {
        return auteur == null ? null : auteur.getTelephone();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("evalueId")
    public UUID evalueId() {
        return evalue == null ? null : evalue.getId();
    }
}
