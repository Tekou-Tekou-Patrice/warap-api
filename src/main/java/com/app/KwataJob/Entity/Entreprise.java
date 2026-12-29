package com.app.KwataJob.Entity;

import com.app.KwataJob.Util.TextCompressionUtils;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;

@Entity
@Table(name = "entreprises")
@Data
public class Entreprise {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String nom;
    private String description;
    private String ville;
    private String secteur;
    private String logoUrl;
    private String slogan;
    private String taille;
    private String siteWeb;
    private Integer anneeCreation;

    @Column(columnDefinition = "TEXT")
    private String specialites;

    private UUID userId;

    @PrePersist
    @PreUpdate
    public void compressContent() {
        this.nom = TextCompressionUtils.compress(this.nom);
        this.description = TextCompressionUtils.compress(this.description);
        this.ville = TextCompressionUtils.compress(this.ville);
        this.secteur = TextCompressionUtils.compress(this.secteur);
        this.logoUrl = TextCompressionUtils.compress(this.logoUrl);
        this.slogan = TextCompressionUtils.compress(this.slogan);
        this.taille = TextCompressionUtils.compress(this.taille);
        this.siteWeb = TextCompressionUtils.compress(this.siteWeb);
        this.specialites = TextCompressionUtils.compress(this.specialites);
    }

    @PostLoad
    public void decompressContent() {
        this.nom = TextCompressionUtils.decompress(this.nom);
        this.description = TextCompressionUtils.decompress(this.description);
        this.ville = TextCompressionUtils.decompress(this.ville);
        this.secteur = TextCompressionUtils.decompress(this.secteur);
        this.logoUrl = TextCompressionUtils.decompress(this.logoUrl);
        this.slogan = TextCompressionUtils.decompress(this.slogan);
        this.taille = TextCompressionUtils.decompress(this.taille);
        this.siteWeb = TextCompressionUtils.decompress(this.siteWeb);
        this.specialites = TextCompressionUtils.decompress(this.specialites);
    }
}
