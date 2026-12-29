package com.app.KwataJob;

import com.app.KwataJob.Entity.PlatformSettings;
import com.app.KwataJob.Entity.Publication;
import com.app.KwataJob.Entity.SubscriptionRequest;
import com.app.KwataJob.Repository.AnnounceRepo;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.PublicationRepo;
import com.app.KwataJob.Repository.SubscriptionRequestRepo;
import com.app.KwataJob.Service.FeatureAccessService;
import com.app.KwataJob.Service.SubscriptionService;
import com.app.KwataJob.Service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubscriptionServiceTests {
    private final SubscriptionRequestRepo requestRepo = mock(SubscriptionRequestRepo.class);
    private final WalletService walletService = mock(WalletService.class);
    private final PlatformSettingsRepo settingsRepo = mock(PlatformSettingsRepo.class);
    private final PublicationRepo publicationRepo = mock(PublicationRepo.class);
    private final CatalogueRepo catalogueRepo = mock(CatalogueRepo.class);
    private final AnnounceRepo announceRepo = mock(AnnounceRepo.class);
    private final SubscriptionService subscriptionService =
            new SubscriptionService(requestRepo, walletService, settingsRepo, publicationRepo);

    @Test
    void activeMonthlySubscriptionUnlocksAllPremiumPublicationAndListingFeatures() {
        UUID userId = UUID.randomUUID();
        SubscriptionRequest videoOnly = subscription(
                SubscriptionRequest.SubscriptionType.PAR_VIDEO, null, 1);
        SubscriptionRequest monthly = subscription(
                SubscriptionRequest.SubscriptionType.MENSUEL, LocalDateTime.now().plusDays(20), null);
        when(requestRepo.findByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE))
                .thenReturn(List.of(videoOnly, monthly));

        PlatformSettings settings = new PlatformSettings();
        settings.setPhotosGratuitsAutorises(false);
        settings.setVideosGratuitsAutorises(false);
        settings.setProduitsGratuitsAutorises(false);
        settings.setBesoinsGratuitsAutorises(false);
        when(settingsRepo.findById(1L)).thenReturn(Optional.of(settings));

        FeatureAccessService featureAccess = new FeatureAccessService(
                settingsRepo, publicationRepo, catalogueRepo, announceRepo, subscriptionService);

        assertDoesNotThrow(() -> featureAccess.checkPublication(userId, "PHOTO"));
        assertDoesNotThrow(() -> featureAccess.checkPublication(userId, "VIDEO"));
        assertDoesNotThrow(() -> featureAccess.checkProduct(userId));
        assertDoesNotThrow(() -> featureAccess.checkNeed(userId));
        assertTrue(subscriptionService.hasActiveSubscription(userId));
        assertTrue(subscriptionService.canPublishVideo(userId));
        assertEquals(monthly, subscriptionService.findUsable(userId).orElseThrow());

        subscriptionService.consumeVideo(userId);
        assertEquals(1, videoOnly.getVideosRestantes());
        verify(requestRepo, never()).save(videoOnly);
    }

    @Test
    void videoOnlyPurchaseDoesNotUnlockOtherPremiumFeatures() {
        UUID userId = UUID.randomUUID();
        SubscriptionRequest videoOnly = subscription(
                SubscriptionRequest.SubscriptionType.PAR_VIDEO, null, 1);
        when(requestRepo.findByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE))
                .thenReturn(List.of(videoOnly));

        PlatformSettings settings = new PlatformSettings();
        settings.setPhotosGratuitsAutorises(false);
        when(settingsRepo.findById(1L)).thenReturn(Optional.of(settings));
        FeatureAccessService featureAccess = new FeatureAccessService(
                settingsRepo, publicationRepo, catalogueRepo, announceRepo, subscriptionService);

        assertFalse(subscriptionService.hasActiveSubscription(userId));
        assertTrue(subscriptionService.canPublishVideo(userId));
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> featureAccess.checkPublication(userId, "PHOTO"));
        assertEquals(HttpStatus.PAYMENT_REQUIRED, exception.getStatusCode());

        subscriptionService.consumeVideo(userId);
        assertEquals(0, videoOnly.getVideosRestantes());
        verify(requestRepo).save(videoOnly);
    }

    private SubscriptionRequest subscription(
            SubscriptionRequest.SubscriptionType type, LocalDateTime expiry, Integer videosRemaining) {
        SubscriptionRequest request = new SubscriptionRequest();
        request.setType(type);
        request.setStatut(SubscriptionRequest.RequestStatus.ACCEPTEE);
        request.setExpireLe(expiry);
        request.setVideosRestantes(videosRemaining);
        return request;
    }
}
