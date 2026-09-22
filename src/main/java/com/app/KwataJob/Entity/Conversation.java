package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Data
public class Conversation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "expediteur_id")
    private User expediteur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "destinataire_id")
    private User destinataire;

    private UUID besoinId;
    private UUID produitId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @CreationTimestamp
    private LocalDateTime creeLe;
}
