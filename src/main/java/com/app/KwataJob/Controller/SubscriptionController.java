package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.SubscriptionRequest;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Repository.SubscriptionRequestRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/abonnements")
@RequiredArgsConstructor
public class SubscriptionController {
    private final SubscriptionRequestRepo requestRepo;
    private final UserRepo userRepo;
    private final SubscriptionService subscriptionService;
    private final PlatformSettingsRepo settingsRepo;
    private final EntrepriseRepo entrepriseRepo;
    private final PasswordService passwordService;

    @GetMapping("/utilisateur/{userId}")
    public ResponseEntity<ActiveSubscription> current(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        passwordService.verifyWalletPassword(userId, password);
        if (!userRepo.existsById(userId)) {
            return ResponseEntity.notFound().build();
        }
        return subscriptionService.findUsable(userId)
                .map(request -> ResponseEntity.ok(ActiveSubscription.from(request)))
                .orElseGet(() -> ResponseEntity.ok(ActiveSubscription.none()));
    }

    @GetMapping("/tarifs-entreprise")
    public BusinessSubscriptionPrices businessPrices() {
        var settings = settingsRepo.findById(1L)
                .orElseGet(com.app.KwataJob.Entity.PlatformSettings::new);
        return new BusinessSubscriptionPrices(
                settings.getBusinessMonthlyPrice() == null
                        ? new BigDecimal("10000.00") : settings.getBusinessMonthlyPrice(),
                settings.getBusinessAnnualPrice() == null
                        ? new BigDecimal("100000.00") : settings.getBusinessAnnualPrice());
    }

    @PostMapping("/demande")
    public ResponseEntity<?> request(@RequestParam UUID userId,
                                     @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                     @RequestBody SubscriptionRequestBody body) {
        passwordService.verifyWalletPassword(userId, password);
        return userRepo.findById(userId).map(user -> {
            SubscriptionRequest request = new SubscriptionRequest();
            request.setUser(user);
            boolean entreprise = entrepriseRepo.findByUserId(userId).isPresent()
                    || user.getProfil() != null
                    && user.getProfil().getType() == Profil.TypeProfil.ENTREPRISE;
            if (entreprise && body.type() == SubscriptionRequest.SubscriptionType.PAR_VIDEO) {
                return ResponseEntity.badRequest().body("Une entreprise doit choisir un abonnement mensuel ou annuel");
            }
            if (body.type() == SubscriptionRequest.SubscriptionType.ANNUEL
                    && !entreprise) {
                return ResponseEntity.badRequest().body(
                        "L'abonnement annuel est réservé aux entreprises");
            }
            if (body.type() == null || body.montant() == null || body.montant().signum() <= 0) {
                return ResponseEntity.badRequest().body("Type et montant d'abonnement invalides");
            }
            var settings = settingsRepo.findById(1L).orElse(null);
            if (settings != null) {
                BigDecimal expected = switch (body.type()) {
                    case PAR_VIDEO -> settings.getIndividualPublicationPrice();
                    case MENSUEL -> entreprise
                            ? settings.getBusinessMonthlyPrice()
                            : settings.getIndividualMonthlyPrice();
                    case ANNUEL -> settings.getBusinessAnnualPrice();
                };
                if (expected != null && body.montant().compareTo(expected) != 0) {
                    return ResponseEntity.badRequest().body(
                            "Le montant de l'abonnement a changé. Rechargez la page.");
                }
            }
            request.setType(body.type());
            request.setMontant(body.montant());
            SubscriptionRequest saved = subscriptionService.payAndActivate(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "id", saved.getId(),
                    "type", saved.getType(),
                    "montant", saved.getMontant(),
                    "statut", saved.getStatut(),
                    "message", "Demande d'abonnement envoyée"
            ));
        }).orElse(ResponseEntity.notFound().build());
    }

    public record SubscriptionRequestBody(
            SubscriptionRequest.SubscriptionType type,
            BigDecimal montant
    ) {}

    public record BusinessSubscriptionPrices(BigDecimal mensuel, BigDecimal annuel) {}

    public record ActiveSubscription(
            UUID id,
            String type,
            String statut,
            BigDecimal montant,
            java.time.LocalDateTime expireLe,
            Integer videosRestantes
    ) {
        static ActiveSubscription none() {
            return new ActiveSubscription(null, null, "AUCUN", null, null, null);
        }

        static ActiveSubscription from(SubscriptionRequest request) {
            return new ActiveSubscription(
                    request.getId(),
                    request.getType().name(),
                    request.getStatut().name(),
                    request.getMontant(),
                    request.getExpireLe(),
                    request.getVideosRestantes());
        }
    }
}
