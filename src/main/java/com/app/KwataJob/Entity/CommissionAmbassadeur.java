package com.app.KwataJob.Entity;

import com.app.KwataJob.Util.TextCompressionUtils;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "commissions_ambassadeurs",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_ambassador_commission_source",
                columnNames = {"association_id", "source_type", "source_id"}))
@Data
public class CommissionAmbassadeur {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "association_id", nullable = false)
    private EntrepriseAmbassadeur association;

    @Column(nullable = false, length = 24)
    private String sourceType;

    @Column(nullable = false)
    private UUID sourceId;

    @Column(nullable = false, length = 180)
    private String sourceTitre;

    @Column(nullable = false, length = 32)
    private String codePromo;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal montant;

    @CreationTimestamp
    private LocalDateTime creeLe;

    @PostLoad
    public void decompressSourceTitle() {
        sourceTitre = TextCompressionUtils.decompress(sourceTitre);
    }
}
