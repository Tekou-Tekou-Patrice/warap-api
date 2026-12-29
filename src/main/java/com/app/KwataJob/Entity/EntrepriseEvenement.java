package com.app.KwataJob.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "entreprise_evenements")
@Data
public class EntrepriseEvenement {
    public enum Type { FORMATION, SEMINAIRE }
    public enum Mode { PRESENTIEL, EN_LIGNE }
    public enum Statut { OUVERT, FERME }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entreprise_user_id", nullable = false)
    @JsonIgnore
    private User entrepriseUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Column(nullable = false, length = 160)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private LocalDateTime dateDebut;

    @Column(length = 255)
    private String lieu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Mode mode;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal prix = BigDecimal.ZERO;

    private Integer capacite;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Statut statut = Statut.OUVERT;

    @CreationTimestamp
    private LocalDateTime creeLe;
}
