package com.app.KwataJob.Controller;

import com.app.KwataJob.Service.EntrepriseAmbassadeurService;
import com.app.KwataJob.Service.PasswordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/ambassadeurs")
@RequiredArgsConstructor
public class EntrepriseAmbassadeurController {
    private final EntrepriseAmbassadeurService ambassadorService;
    private final PasswordService passwordService;
    private final com.app.KwataJob.Service.CommissionAmbassadeurService commissionService;

    @GetMapping("/entreprise/{entrepriseUserId}")
    public List<EntrepriseAmbassadeurService.CompanyAmbassadorView> companyAmbassadors(
            @PathVariable UUID entrepriseUserId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(entrepriseUserId, password);
        return ambassadorService.companyAmbassadors(entrepriseUserId);
    }

    @PostMapping("/entreprise/{entrepriseUserId}/invitations")
    public EntrepriseAmbassadeurService.CompanyAmbassadorView invite(
            @PathVariable UUID entrepriseUserId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody InviteRequest request) {
        authenticate(entrepriseUserId, password);
        return ambassadorService.invite(
                entrepriseUserId,
                request.telephone(),
                request.commissionPercent(),
                request.discountPercent());
    }

    @DeleteMapping("/entreprise/{entrepriseUserId}/{associationId}")
    public void revoke(
            @PathVariable UUID entrepriseUserId,
            @PathVariable UUID associationId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(entrepriseUserId, password);
        ambassadorService.revoke(entrepriseUserId, associationId);
    }

    @GetMapping("/utilisateur/{userId}")
    public List<EntrepriseAmbassadeurService.UserAmbassadorView> invitations(
            @PathVariable UUID userId) {
        return ambassadorService.userInvitations(userId);
    }

    @GetMapping("/utilisateur/{userId}/commissions")
    public List<com.app.KwataJob.Service.CommissionAmbassadeurService.AssociationSummary>
            ambassadorCommissions(
                    @PathVariable UUID userId,
                    @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(userId, password);
        return commissionService.forAmbassador(userId);
    }

    @GetMapping("/utilisateur/{userId}/commissions/{associationId}")
    public List<com.app.KwataJob.Service.CommissionAmbassadeurService.CommissionView>
            ambassadorCommissionDetails(
                    @PathVariable UUID userId,
                    @PathVariable UUID associationId,
                    @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(userId, password);
        return commissionService.ambassadorDetails(associationId, userId);
    }

    @GetMapping("/entreprise/{entrepriseUserId}/commissions")
    public List<com.app.KwataJob.Service.CommissionAmbassadeurService.AssociationSummary>
            companyCommissions(
                    @PathVariable UUID entrepriseUserId,
                    @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(entrepriseUserId, password);
        return commissionService.forCompany(entrepriseUserId);
    }

    @GetMapping("/entreprise/{entrepriseUserId}/commissions/{associationId}")
    public List<com.app.KwataJob.Service.CommissionAmbassadeurService.CommissionView>
            companyCommissionDetails(
                    @PathVariable UUID entrepriseUserId,
                    @PathVariable UUID associationId,
                    @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(entrepriseUserId, password);
        return commissionService.companyDetails(associationId, entrepriseUserId);
    }

    @PutMapping("/{associationId}/reponse")
    public EntrepriseAmbassadeurService.UserAmbassadorView respond(
            @PathVariable UUID associationId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody ResponseRequest request) {
        authenticate(request.userId(), password);
        return ambassadorService.respond(associationId, request.userId(), request.accepter());
    }

    private void authenticate(UUID userId, String password) {
        passwordService.verifyWalletPassword(userId, password);
    }

    public record InviteRequest(
            @NotBlank String telephone,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
            BigDecimal commissionPercent,
            @NotNull @DecimalMin("0.00") @DecimalMax("99.99")
            BigDecimal discountPercent) {}

    public record ResponseRequest(@NotNull UUID userId, boolean accepter) {}
}
