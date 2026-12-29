package com.app.KwataJob.Entity;

import com.app.KwataJob.Util.TextCompressionUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Publication {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auteur_id", nullable = false)
    @JsonIgnore
    private User auteur;

    @Enumerated(EnumType.STRING)
    private TypePublication type;

    @Column(nullable = false)
    private String mediaUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String ville;
    private long likesCount = 0;
    private long commentairesCount = 0;
    private long vuesCount = 0;
    private long partagesCount = 0;

    @Enumerated(EnumType.STRING)
    private StatutPublication statut = StatutPublication.VISIBLE;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @JsonProperty("auteurId")
    public UUID auteurId() {
        return auteur == null ? null : auteur.getId();
    }

    @JsonProperty("auteurTelephone")
    public String auteurTelephone() {
        return auteur == null ? null : auteur.getTelephone();
    }

    @JsonProperty("auteurNom")
    public String auteurNom() {
        return auteur == null || auteur.getProfil() == null
                ? null : auteur.getProfil().getNom();
    }

    @JsonProperty("auteurPhotoUrl")
    public String auteurPhotoUrl() {
        return auteur == null || auteur.getProfil() == null
                ? null : auteur.getProfil().getPhotoUrl();
    }

    @JsonProperty("auteurEntreprise")
    public boolean auteurEntreprise() {
        return auteur != null && auteur.getProfil() != null
                && auteur.getProfil().getType() == Profil.TypeProfil.ENTREPRISE;
    }

    @JsonProperty("auteurTitre")
    public String auteurTitre() {
        return auteur == null || auteur.getProfil() == null
                ? null : auteur.getProfil().getTitre();
    }

    @JsonProperty("auteurVille")
    public String auteurVille() {
        return auteur == null || auteur.getProfil() == null
                ? null : auteur.getProfil().getVille();
    }

    @JsonProperty("auteurDisponible")
    public boolean auteurDisponible() {
        return auteur != null && auteur.getProfil() != null
                && Boolean.TRUE.equals(auteur.getProfil().getDisponible());
    }

    @PrePersist
    @PreUpdate
    public void compressContent() {
        this.description = TextCompressionUtils.compress(this.description);
        this.ville = TextCompressionUtils.compress(this.ville);
    }

    @PostLoad
    public void decompressContent() {
        this.description = TextCompressionUtils.decompress(this.description);
        this.ville = TextCompressionUtils.decompress(this.ville);
    }

    public enum TypePublication { PHOTO, VIDEO }
    public enum StatutPublication { VISIBLE, MASQUEE, SUPPRIMEE }
}
