package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.PlatformSettings;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/settings")
@RequiredArgsConstructor
public class PlatformSettingsController {
    private final PlatformSettingsRepo settingsRepo;

    @GetMapping
    public PlatformSettings get() {
        PlatformSettings settings = settingsRepo.findById(1L)
                .orElseGet(() -> settingsRepo.save(new PlatformSettings()));
        boolean changed = false;
        if ("KwataJob".equalsIgnoreCase(settings.getPlatformName())) {
            settings.setPlatformName("WARAP");
            changed = true;
        }
        if (settings.getIndividualPublicationPrice() == null) {
            settings.setIndividualPublicationPrice(new java.math.BigDecimal("500.00"));
            changed = true;
        }
        if (settings.getIndividualMonthlyPrice() == null) {
            settings.setIndividualMonthlyPrice(new java.math.BigDecimal("5000.00"));
            changed = true;
        }
        if (settings.getBusinessMonthlyPrice() == null) {
            settings.setBusinessMonthlyPrice(new java.math.BigDecimal("10000.00"));
            changed = true;
        }
        if (settings.getBusinessAnnualPrice() == null) {
            settings.setBusinessAnnualPrice(new java.math.BigDecimal("100000.00"));
            changed = true;
        }
        if (settings.getTransactionCommissionPercent() == null) {
            settings.setTransactionCommissionPercent(new java.math.BigDecimal("10.00"));
            changed = true;
        }
        if (settings.getSaleCommissionPercent() == null) {
            settings.setSaleCommissionPercent(new java.math.BigDecimal("10.00"));
            changed = true;
        }
        if (settings.getWithdrawalCommissionPercent() == null) {
            settings.setWithdrawalCommissionPercent(new java.math.BigDecimal("2.00"));
            changed = true;
        }
        if (settings.getSubscriptionCommissionPercent() == null) {
            settings.setSubscriptionCommissionPercent(java.math.BigDecimal.ZERO);
            changed = true;
        }
        if (changed) settings = settingsRepo.save(settings);
        return settings;
    }

    @PutMapping
    public PlatformSettings update(@RequestBody PlatformSettings input) {
        PlatformSettings settings = get();
        if (input.getIndividualPublicationPrice() == null
                || input.getIndividualPublicationPrice().signum() < 0
                || input.getIndividualMonthlyPrice() == null
                || input.getIndividualMonthlyPrice().signum() < 0
                || input.getBusinessMonthlyPrice() == null
                || input.getBusinessMonthlyPrice().signum() < 0
                || input.getBusinessAnnualPrice() == null
                || input.getBusinessAnnualPrice().signum() < 0
                || input.getTransactionCommissionPercent() == null
                || input.getTransactionCommissionPercent().signum() < 0
                || input.getTransactionCommissionPercent().compareTo(new java.math.BigDecimal("100")) > 0
                || input.getSaleCommissionPercent() == null
                || input.getSaleCommissionPercent().signum() < 0
                || input.getSaleCommissionPercent().compareTo(new java.math.BigDecimal("100")) > 0
                || input.getWithdrawalCommissionPercent() == null
                || input.getWithdrawalCommissionPercent().signum() < 0
                || input.getWithdrawalCommissionPercent().compareTo(new java.math.BigDecimal("100")) > 0
                || input.getSubscriptionCommissionPercent() == null
                || input.getSubscriptionCommissionPercent().signum() < 0
                || input.getSubscriptionCommissionPercent().compareTo(new java.math.BigDecimal("100")) > 0
                || input.getVideosGratuites() < 0
                || input.getPhotosGratuites() < 0
                || input.getProduitsGratuits() < 0
                || input.getBesoinsGratuits() < 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Les tarifs doivent être positifs et la commission comprise entre 0 et 100");
        }
        settings.setPlatformName(input.getPlatformName());
        settings.setContactPhone(input.getContactPhone());
        settings.setSecondaryPhone(input.getSecondaryPhone());
        settings.setWhatsapp(input.getWhatsapp());
        settings.setMtnNumber(input.getMtnNumber());
        settings.setMtnName(input.getMtnName());
        settings.setMtnAccountCode(input.getMtnAccountCode());
        settings.setMtnEnabled(input.isMtnEnabled());
        settings.setOrangeNumber(input.getOrangeNumber());
        settings.setOrangeName(input.getOrangeName());
        settings.setOrangeAccountCode(input.getOrangeAccountCode());
        settings.setOrangeEnabled(input.isOrangeEnabled());
        settings.setFreePublicationLimit(input.getFreePublicationLimit());
        settings.setVideosGratuitsAutorises(input.isVideosGratuitsAutorises());
        settings.setVideosGratuites(input.getVideosGratuites());
        settings.setPhotosGratuitsAutorises(input.isPhotosGratuitsAutorises());
        settings.setPhotosGratuites(input.getPhotosGratuites());
        settings.setProduitsGratuitsAutorises(input.isProduitsGratuitsAutorises());
        settings.setProduitsGratuits(input.getProduitsGratuits());
        settings.setBesoinsGratuitsAutorises(input.isBesoinsGratuitsAutorises());
        settings.setBesoinsGratuits(input.getBesoinsGratuits());
        if (input.getBesoinsCategories() != null) {
            if (input.getBesoinsCategories().length() > 4000) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_REQUEST,
                        "La liste des catégories est trop longue");
            }
            settings.setBesoinsCategories(input.getBesoinsCategories());
        }
        settings.setIndividualPublicationPrice(input.getIndividualPublicationPrice());
        settings.setIndividualMonthlyPrice(input.getIndividualMonthlyPrice());
        settings.setBusinessMonthlyPrice(input.getBusinessMonthlyPrice());
        settings.setBusinessAnnualPrice(input.getBusinessAnnualPrice());
        settings.setTransactionCommissionPercent(input.getTransactionCommissionPercent());
        settings.setSaleCommissionPercent(input.getSaleCommissionPercent());
        settings.setWithdrawalCommissionPercent(input.getWithdrawalCommissionPercent());
        settings.setSubscriptionCommissionPercent(input.getSubscriptionCommissionPercent());
        settings.setAdminUserId(input.getAdminUserId());
        return settingsRepo.save(settings);
    }
}
