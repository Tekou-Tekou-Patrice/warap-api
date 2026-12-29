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
import java.util.Optional;
import java.util.UUID;
import java.util.List;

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
        return findActiveGlobalSubscription(userId).isPresent()
                || findUsableVideoSubscription(userId).isPresent();
    }

    @Transactional
    public boolean hasActiveSubscription(UUID userId) {
        return findActiveGlobalSubscription(userId).isPresent();
    }

    @Transactional
    public void deactivateExpiredVideos(UUID userId) {
        boolean expiredGlobalSubscription = false;
        for (SubscriptionRequest request : activeRequests(userId)) {
            if (isGlobalSubscription(request)
                    && isExpired(request, LocalDateTime.now())) {
                request.setStatut(SubscriptionRequest.RequestStatus.REFUSEE);
                requestRepo.save(request);
                expiredGlobalSubscription = true;
            }
        }
        if (expiredGlobalSubscription) {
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
    public Optional<SubscriptionRequest> findUsable(UUID userId) {
        Optional<SubscriptionRequest> global = findActiveGlobalSubscription(userId);
        return global.isPresent() ? global : findUsableVideoSubscription(userId);
    }

    @Transactional
    public void consumeVideo(UUID userId) {
        if (findActiveGlobalSubscription(userId).isPresent()) return;
        findUsableVideoSubscription(userId).ifPresent(request -> {
            request.setVideosRestantes(request.getVideosRestantes() - 1);
            requestRepo.save(request);
        });
    }

    private Optional<SubscriptionRequest> findActiveGlobalSubscription(UUID userId) {
        LocalDateTime now = LocalDateTime.now();
        for (SubscriptionRequest request : activeRequests(userId)) {
            if (!isGlobalSubscription(request)) continue;
            if (isExpired(request, now)) {
                request.setStatut(SubscriptionRequest.RequestStatus.REFUSEE);
                requestRepo.save(request);
                continue;
            }
            return Optional.of(request);
        }
        return Optional.empty();
    }

    private Optional<SubscriptionRequest> findUsableVideoSubscription(UUID userId) {
        return activeRequests(userId).stream()
                .filter(request -> request.getType() == SubscriptionRequest.SubscriptionType.PAR_VIDEO)
                .filter(request -> request.getVideosRestantes() != null
                        && request.getVideosRestantes() > 0)
                .findFirst();
    }

    private List<SubscriptionRequest> activeRequests(UUID userId) {
        return requestRepo.findByUserIdAndStatutOrderByCreeLeDesc(
                userId, SubscriptionRequest.RequestStatus.ACCEPTEE);
    }

    private boolean isGlobalSubscription(SubscriptionRequest request) {
        return request.getType() == SubscriptionRequest.SubscriptionType.MENSUEL
                || request.getType() == SubscriptionRequest.SubscriptionType.ANNUEL;
    }

    private boolean isExpired(SubscriptionRequest request, LocalDateTime now) {
        return request.getExpireLe() != null && request.getExpireLe().isBefore(now);
    }
}
