package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.SubscriptionRequest;
import com.app.KwataJob.Repository.SubscriptionRequestRepo;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.PublicationRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionService {
    private final SubscriptionRequestRepo requestRepo;
    private final WalletService walletService;
    private final PlatformSettingsRepo settingsRepo;
    private final PublicationRepo publicationRepo;

    @Transactional
    public SubscriptionRequest payAndActivate(SubscriptionRequest request) {
        if (!walletService.hasCompletedDeposit(request.getUser().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Effectuez d'abord un dépôt wallet confirmé avant de souscrire à un abonnement");
        }
        walletService.charge(request.getUser().getId(), request.getMontant(),
                "Abonnement " + request.getType());
        settingsRepo.findById(1L)
                .map(settings -> settings.getAdminUserId())
                .flatMap(walletService::findUserWallet)
                .ifPresent(adminWallet -> walletService.creditExisting(
                        adminWallet,
                        request.getMontant(),
                        "Frais d'abonnement " + request.getType()));
        request.setStatut(SubscriptionRequest.RequestStatus.ACCEPTEE);
        if (request.getType() == SubscriptionRequest.SubscriptionType.MENSUEL
                || request.getType() == SubscriptionRequest.SubscriptionType.ANNUEL) {
            request.setExpireLe(request.getType() == SubscriptionRequest.SubscriptionType.ANNUEL
                    ? LocalDateTime.now().plusYears(1)
                    : LocalDateTime.now().plusMonths(1));
            request.setVideosRestantes(null);
        } else {
            request.setVideosRestantes(1);
        }
        return requestRepo.save(request);
    }

    @Transactional
    public boolean canPublishVideo(UUID userId) {
        var active = requestRepo.findFirstByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE);
        if (active.isEmpty()) return false;
        var request = active.get();
        if (request.getType() == SubscriptionRequest.SubscriptionType.MENSUEL
                || request.getType() == SubscriptionRequest.SubscriptionType.ANNUEL) {
            if (request.getExpireLe() != null && request.getExpireLe().isBefore(LocalDateTime.now())) {
                request.setStatut(SubscriptionRequest.RequestStatus.REFUSEE);
                requestRepo.save(request);
                return false;
            }
            return true;
        }
        return request.getVideosRestantes() != null && request.getVideosRestantes() > 0;
    }

    @Transactional
    public boolean hasActiveSubscription(UUID userId) {
        var active = requestRepo.findFirstByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE);
        if (active.isEmpty()) return false;
        var request = active.get();
        if (request.getExpireLe() != null
                && request.getExpireLe().isBefore(LocalDateTime.now())) {
            request.setStatut(SubscriptionRequest.RequestStatus.REFUSEE);
            requestRepo.save(request);
            return false;
        }
        return request.getType() == SubscriptionRequest.SubscriptionType.MENSUEL
                || request.getType() == SubscriptionRequest.SubscriptionType.ANNUEL;
    }

    @Transactional
    public void deactivateExpiredVideos(UUID userId) {
        final var active = requestRepo.findFirstByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE);
        if (active.isPresent()
                && active.get().getExpireLe() != null
                && active.get().getExpireLe().isBefore(LocalDateTime.now())) {
            active.get().setStatut(SubscriptionRequest.RequestStatus.REFUSEE);
            requestRepo.save(active.get());
            publicationRepo.findByAuteurIdAndTypeOrderByCreeLeDesc(
                    userId, com.app.KwataJob.Entity.Publication.TypePublication.VIDEO)
                    .stream()
                    .filter(video -> video.getStatut()
                            == com.app.KwataJob.Entity.Publication.StatutPublication.VISIBLE)
                    .forEach(video -> video.setStatut(
                            com.app.KwataJob.Entity.Publication.StatutPublication.MASQUEE));
            publicationRepo.flush();
        }
    }

    @Transactional
    public void consumeVideo(UUID userId) {
        requestRepo.findFirstByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE).ifPresent(request -> {
            if (request.getType() == SubscriptionRequest.SubscriptionType.PAR_VIDEO
                    && request.getVideosRestantes() != null) {
                request.setVideosRestantes(request.getVideosRestantes() - 1);
                requestRepo.save(request);
            }
        });
    }
}
