package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.SubscriptionRequest;
import com.app.KwataJob.Repository.SubscriptionRequestRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class SubscriptionExpirationScheduler {
    private final SubscriptionRequestRepo requestRepo;
    private final SubscriptionService subscriptionService;

    @Scheduled(fixedDelay = 60_000)
    public void deactivateExpiredVideos() {
        requestRepo.findByStatutAndExpireLeBefore(
                        SubscriptionRequest.RequestStatus.ACCEPTEE,
                        LocalDateTime.now())
                .forEach(request -> subscriptionService.deactivateExpiredVideos(
                        request.getUser().getId()));
    }
}
