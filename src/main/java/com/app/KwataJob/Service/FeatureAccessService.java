package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.PlatformSettings;
import com.app.KwataJob.Repository.AnnounceRepo;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.PublicationRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FeatureAccessService {
    private final PlatformSettingsRepo settingsRepo;
    private final PublicationRepo publicationRepo;
    private final CatalogueRepo catalogueRepo;
    private final AnnounceRepo announceRepo;
    private final SubscriptionService subscriptionService;

    public void checkPublication(UUID userId, String type) {
        final PlatformSettings settings = settingsRepo.findById(1L)
                .orElseGet(() -> settingsRepo.save(new PlatformSettings()));
        final boolean free = "VIDEO".equals(type)
                ? settings.isVideosGratuitsAutorises()
                : settings.isPhotosGratuitsAutorises();
        final int limit = "VIDEO".equals(type)
                ? settings.getVideosGratuites()
                : settings.getPhotosGratuites();
        final long count = publicationRepo.countByAuteurIdAndType(
                userId,
                "VIDEO".equals(type)
                        ? com.app.KwataJob.Entity.Publication.TypePublication.VIDEO
                        : com.app.KwataJob.Entity.Publication.TypePublication.PHOTO);
        final boolean paidAccess = "VIDEO".equals(type)
                ? subscriptionService.canPublishVideo(userId)
                : subscriptionService.hasActiveSubscription(userId);
        if (!free && !paidAccess) {
            reject("La publication de " + type.toLowerCase()
                    + " nécessite un abonnement actif.");
        }
        if (free && count >= limit && !paidAccess) {
            reject("La limite gratuite de " + limit + " " + type.toLowerCase()
                    + " est atteinte.");
        }
    }

    public void checkProduct(UUID userId) {
        final PlatformSettings settings = settings();
        if ((!settings.isProduitsGratuitsAutorises()
                || catalogueRepo.countByUserId(userId) >= settings.getProduitsGratuits())
                && !subscriptionService.hasActiveSubscription(userId)) {
            reject("La publication de produits nécessite un abonnement actif ou une limite gratuite disponible.");
        }
    }

    public void checkNeed(UUID userId) {
        final PlatformSettings settings = settings();
        if ((!settings.isBesoinsGratuitsAutorises()
                || announceRepo.countByUserId(userId) >= settings.getBesoinsGratuits())
                && !subscriptionService.hasActiveSubscription(userId)) {
            reject("La publication de besoins nécessite un abonnement actif ou une limite gratuite disponible.");
        }
    }

    private PlatformSettings settings() {
        return settingsRepo.findById(1L)
                .orElseGet(() -> settingsRepo.save(new PlatformSettings()));
    }

    private void reject(String message) {
        throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, message);
    }
}
