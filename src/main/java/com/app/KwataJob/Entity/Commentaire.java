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
public class Commentaire {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "publication_id", nullable = false)
    @JsonIgnore
    private Publication publication;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auteur_id", nullable = false)
    @JsonIgnore
    private User auteur;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @CreationTimestamp
    private LocalDateTime creeLe;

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

    @JsonProperty("auteurTelephone")
    public String auteurTelephone() {
        return auteur == null ? null : auteur.getTelephone();
    }
}
