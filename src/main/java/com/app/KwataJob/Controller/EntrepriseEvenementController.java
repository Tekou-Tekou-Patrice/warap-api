package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.EntrepriseEvenement;
import com.app.KwataJob.Service.EntrepriseEvenementService;
import com.app.KwataJob.Service.PasswordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/evenements")
public class EntrepriseEvenementController {
    private final EntrepriseEvenementService eventService;
    private final PasswordService passwordService;

    public EntrepriseEvenementController(
            EntrepriseEvenementService eventService, PasswordService passwordService) {
        this.eventService = eventService;
        this.passwordService = passwordService;
    }

    @GetMapping
    public List<EntrepriseEvenementService.EventView> publicEvents() {
        return eventService.publicEvents();
    }

    @GetMapping("/entreprise/{userId}")
    public List<EntrepriseEvenementService.EventView> companyEvents(@PathVariable UUID userId) {
        return eventService.companyEvents(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntrepriseEvenementService.EventView create(
            @RequestParam UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody CreateEventRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return eventService.create(userId, new EntrepriseEvenementService.CreateEventRequest(
                request.type(),
                request.titre(),
                request.description(),
                request.dateDebut(),
                request.lieu(),
                request.mode(),
                request.prix(),
                request.capacite()));
    }

    @PostMapping("/{eventId}/devis")
    public QuoteResponse quote(
            @PathVariable UUID eventId, @RequestBody PromoQuoteRequest request) {
        EntrepriseEvenementService.PriceQuote quote =
                eventService.quote(eventId, request.codePromo());
        return new QuoteResponse(
                quote.montantInitial(),
                quote.reduction(),
                quote.montantAPayer(),
                quote.codePromo());
    }

    @PostMapping("/{eventId}/inscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    public EntrepriseEvenementService.RegistrationView register(
            @PathVariable UUID eventId,
            @RequestParam UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody RegistrationRequest request) {
        if (eventService.quote(eventId, request.codePromo()).montantAPayer().signum() > 0) {
            passwordService.verifyWalletPassword(userId, password);
        }
        return eventService.register(
                eventId,
                userId,
                new EntrepriseEvenementService.RegistrationRequest(
                        request.nom(),
                        request.telephone(),
                        request.email(),
                        request.codePromo(),
                        request.montantAttendu()));
    }

    @GetMapping("/{eventId}/inscriptions")
    public List<EntrepriseEvenementService.RegistrationView> registrations(
            @PathVariable UUID eventId,
            @RequestParam UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        passwordService.verifyWalletPassword(userId, password);
        return eventService.registrations(eventId, userId);
    }

    @PutMapping("/{eventId}/statut")
    public EntrepriseEvenementService.EventView setStatus(
            @PathVariable UUID eventId,
            @RequestParam UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody StatusRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return eventService.setStatus(eventId, userId, request.statut());
    }

    public record CreateEventRequest(
            @NotNull EntrepriseEvenement.Type type,
            @NotBlank String titre,
            @NotBlank String description,
            @NotNull @Future LocalDateTime dateDebut,
            String lieu,
            @NotNull EntrepriseEvenement.Mode mode,
            @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal prix,
            @Min(1) Integer capacite) {}

    public record PromoQuoteRequest(String codePromo) {}

    public record RegistrationRequest(
            @NotBlank String nom,
            @NotBlank String telephone,
            String email,
            String codePromo,
            BigDecimal montantAttendu) {}

    public record StatusRequest(@NotNull EntrepriseEvenement.Statut statut) {}

    public record QuoteResponse(
            BigDecimal montantInitial,
            BigDecimal reduction,
            BigDecimal montantAPayer,
            String codePromo) {}
}
