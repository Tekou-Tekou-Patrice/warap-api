package com.app.KwataJob.Entity;

import com.app.KwataJob.Util.TextCompressionUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Entity
@Data
public class Profil {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    @JsonIgnore
    private User user;

    private String nom;
    private String photoUrl;

    @Column(columnDefinition = "TEXT")
    private String bio;

    private String ville;
    private String quartier;
    private Double noteMoyenne = 0.0;
    private Integer nbAvis = 0;
    private boolean badgeVerifie = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeProfil type = TypeProfil.PARTICULIER;

    private String secteur;

    private String titre;

    @Column(columnDefinition = "TEXT")
    private String competences;

    @Column(columnDefinition = "TEXT")
    private String experience;

    @Column(columnDefinition = "TEXT")
    private String formation;

    private Boolean ouvertAuxMissions = true;
    private Boolean disponible = false;

    @JsonProperty("telephone")
    public String getTelephone() {
        return user == null ? null : user.getTelephone();
    }

    @JsonProperty("email")
    public String getEmail() {
        return user == null ? null : user.getEmail();
    }

    @JsonProperty("userId")
    public UUID getUserId() {
        return user == null ? null : user.getId();
    }

    @PrePersist
    @PreUpdate
    public void compressContent() {
        this.bio = TextCompressionUtils.compress(this.bio);
        this.nom = TextCompressionUtils.compress(this.nom);
        this.ville = TextCompressionUtils.compress(this.ville);
        this.quartier = TextCompressionUtils.compress(this.quartier);
        this.secteur = TextCompressionUtils.compress(this.secteur);
        this.titre = TextCompressionUtils.compress(this.titre);
        this.competences = TextCompressionUtils.compress(this.competences);
        this.experience = TextCompressionUtils.compress(this.experience);
        this.formation = TextCompressionUtils.compress(this.formation);
    }

    @PostLoad
    public void decompressContent() {
        this.bio = TextCompressionUtils.decompress(this.bio);
        this.nom = TextCompressionUtils.decompress(this.nom);
        this.ville = TextCompressionUtils.decompress(this.ville);
        this.quartier = TextCompressionUtils.decompress(this.quartier);
        this.secteur = TextCompressionUtils.decompress(this.secteur);
        this.titre = TextCompressionUtils.decompress(this.titre);
        this.competences = TextCompressionUtils.decompress(this.competences);
        this.experience = TextCompressionUtils.decompress(this.experience);
        this.formation = TextCompressionUtils.decompress(this.formation);
    }

    public enum TypeProfil { PARTICULIER, ENTREPRISE }
}
