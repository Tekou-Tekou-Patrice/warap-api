package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.SubscriptionRequest;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Repository.SubscriptionRequestRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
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

    @PostMapping("/demande")
    public ResponseEntity<?> request(@RequestParam UUID userId,
                                     @RequestBody SubscriptionRequestBody body) {
        return userRepo.findById(userId).map(user -> {
            SubscriptionRequest request = new SubscriptionRequest();
            request.setUser(user);
            if (user.getProfil() != null
                    && user.getProfil().getType() == Profil.TypeProfil.ENTREPRISE
                    && body.type() == SubscriptionRequest.SubscriptionType.PAR_VIDEO) {
                return ResponseEntity.badRequest().body("Une entreprise doit choisir un abonnement mensuel ou annuel");
            }
            if (body.type() == SubscriptionRequest.SubscriptionType.ANNUEL
                    && (user.getProfil() == null
                    || user.getProfil().getType() != Profil.TypeProfil.ENTREPRISE)) {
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
                    case MENSUEL -> user.getProfil() != null
                            && user.getProfil().getType() == Profil.TypeProfil.ENTREPRISE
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
}
