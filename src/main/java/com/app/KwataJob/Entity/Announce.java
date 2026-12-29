package com.app.KwataJob.Entity;

import com.app.KwataJob.Util.TextCompressionUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Announce {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Enumerated(EnumType.STRING)
    private TypeAnnounce type = TypeAnnounce.BESOIN;
    private String metier;
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Double budget;
    private String ville;
    private String quartier;

    private String urgence = "MOYENNE";
    private boolean baraDuJour = false;

    @Enumerated(EnumType.STRING)
    private StatutAnnounce statut = StatutAnnounce.OUVERT;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @com.fasterxml.jackson.annotation.JsonProperty("userId")
    public UUID userId() {
        return user == null ? null : user.getId();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("userTelephone")
    public String userTelephone() {
        return user == null ? null : user.getTelephone();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("demandeurNom")
    public String demandeurNom() {
        return user == null || user.getProfil() == null
                ? null : user.getProfil().getNom();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("demandeurPhotoUrl")
    public String demandeurPhotoUrl() {
        return user == null || user.getProfil() == null
                ? null : user.getProfil().getPhotoUrl();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("demandeurTitre")
    public String demandeurTitre() {
        return user == null || user.getProfil() == null
                ? null : user.getProfil().getTitre();
    }

    @com.fasterxml.jackson.annotation.JsonProperty("demandeurDisponible")
    public boolean demandeurDisponible() {
        return user != null && user.getProfil() != null
                && Boolean.TRUE.equals(user.getProfil().getDisponible());
    }

    @PrePersist
    @PreUpdate
    public void compressContent() {
        this.metier = TextCompressionUtils.compress(this.metier);
        this.titre = TextCompressionUtils.compress(this.titre);
        this.description = TextCompressionUtils.compress(this.description);
        this.ville = TextCompressionUtils.compress(this.ville);
        this.quartier = TextCompressionUtils.compress(this.quartier);
    }

    @PostLoad
    public void decompressContent() {
        this.metier = TextCompressionUtils.decompress(this.metier);
        this.titre = TextCompressionUtils.decompress(this.titre);
        this.description = TextCompressionUtils.decompress(this.description);
        this.ville = TextCompressionUtils.decompress(this.ville);
        this.quartier = TextCompressionUtils.decompress(this.quartier);
    }

    public enum TypeAnnounce { BESOIN, COMPETENCE }
    public enum StatutAnnounce { OUVERT, EN_COURS, CLOTURE, ANNULE }
}
