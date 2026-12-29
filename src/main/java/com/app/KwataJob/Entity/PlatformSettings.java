package com.app.KwataJob.Entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "platform_settings")
@Data
public class PlatformSettings {
    @Id
    private Long id = 1L;

    @Column(nullable = false)
    private String platformName = "WARAP";
    private String contactPhone;
    private String secondaryPhone;
    private String whatsapp;
    private String mtnNumber;
    private String mtnName;
    private String mtnAccountCode;
    private boolean mtnEnabled = true;
    private String orangeNumber;
    private String orangeName;
    private String orangeAccountCode;
    private boolean orangeEnabled = true;
    private int freePublicationLimit = 10;
    private boolean videosGratuitsAutorises = true;
    private int videosGratuites = 5;
    private boolean photosGratuitsAutorises = true;
    private int photosGratuites = 10;
    private boolean produitsGratuitsAutorises = true;
    private int produitsGratuits = 10;
    private boolean besoinsGratuitsAutorises = true;
    private int besoinsGratuits = 10;

    @Column(columnDefinition = "TEXT")
    private String besoinsCategories;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal individualPublicationPrice = new BigDecimal("500.00");

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal individualMonthlyPrice = new BigDecimal("5000.00");

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal businessMonthlyPrice = new BigDecimal("10000.00");

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal businessAnnualPrice = new BigDecimal("100000.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal transactionCommissionPercent = new BigDecimal("10.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal saleCommissionPercent = new BigDecimal("10.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal withdrawalCommissionPercent = new BigDecimal("2.00");

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal subscriptionCommissionPercent = BigDecimal.ZERO;

    private UUID adminUserId;

    @UpdateTimestamp
    private LocalDateTime majLe;
}
