package com.app.KwataJob.Entity;

import com.app.KwataJob.Util.TextCompressionUtils;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Data
public class Produit {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Double prix;

    @ElementCollection
    private List<String> photos = new ArrayList<>();

    private String categorie;
    private String ville;
    private long vuesCount = 0;

    @Enumerated(EnumType.STRING)
    private StatutProduit statut = StatutProduit.ACTIF;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @JsonProperty("vendeurId")
    public UUID vendeurId() {
        return user == null ? null : user.getId();
    }

    @JsonProperty("vendeurTelephone")
    public String vendeurTelephone() {
        return user == null ? null : user.getTelephone();
    }

    @JsonProperty("vendeurNom")
    public String vendeurNom() {
        return user == null || user.getProfil() == null
                ? null : user.getProfil().getNom();
    }

    @JsonProperty("vendeurPhotoUrl")
    public String vendeurPhotoUrl() {
        return user == null || user.getProfil() == null
                ? null : user.getProfil().getPhotoUrl();
    }

    @PrePersist
    @PreUpdate
    public void compressContent() {
        this.titre = TextCompressionUtils.compress(this.titre);
        this.description = TextCompressionUtils.compress(this.description);
        this.categorie = TextCompressionUtils.compress(this.categorie);
        this.ville = TextCompressionUtils.compress(this.ville);
    }

    @PostLoad
    public void decompressContent() {
        this.titre = TextCompressionUtils.decompress(this.titre);
        this.description = TextCompressionUtils.decompress(this.description);
        this.categorie = TextCompressionUtils.decompress(this.categorie);
        this.ville = TextCompressionUtils.decompress(this.ville);
    }

    public enum StatutProduit { ACTIF, VENDU, SUPPRIME }
}
