package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Wallet;
import com.app.KwataJob.Entity.WalletTransaction;
import com.app.KwataJob.Service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {
    private final WalletService walletService;

    @GetMapping("/{userId}")
    public Wallet get(@PathVariable UUID userId) {
        return walletService.getOrCreate(userId);
    }

    @GetMapping("/{userId}/transactions")
    public List<WalletTransaction> history(@PathVariable UUID userId) {
        return walletService.history(userId);
    }

    @PostMapping("/{userId}/depot")
    public WalletTransaction deposit(@PathVariable UUID userId, @RequestBody MoneyRequest request) {
        return walletService.requestDeposit(
                userId,
                request.montant(),
                request.provider(),
                request.referenceExterne(),
                request.description());
    }

    @PostMapping("/{userId}/depot/confirm")
    public WalletTransaction confirmDeposit(@PathVariable UUID userId,
                                           @RequestBody ConfirmationRequest request) {
        return walletService.confirmDeposit(userId, request.transactionId(), request.referenceExterne(), request.provider());
    }

    @PostMapping("/{userId}/depot-orange-money")
    public WalletTransaction orangeMoneyDeposit(@PathVariable UUID userId,
                                                @RequestBody OrangeMoneyDepositRequest request) {
        String reference = request.referenceExterne() == null || request.referenceExterne().isBlank()
                ? "AUTO-OM-" + java.util.UUID.randomUUID()
                : request.referenceExterne();
        return walletService.requestDeposit(
                userId,
                request.montant(),
                "ORANGE",
                reference,
                "Dépôt Orange Money");
    }

    @PostMapping("/{userId}/retrait")
    public WalletTransaction withdraw(@PathVariable UUID userId, @RequestBody MoneyRequest request) {
        return walletService.requestWithdrawal(
                userId,
                request.montant(),
                request.provider(),
                request.referenceExterne(),
                request.description());
    }

    @PostMapping("/{userId}/retrait/confirm")
    public WalletTransaction confirmWithdraw(@PathVariable UUID userId,
                                            @RequestBody ConfirmationRequest request) {
        return walletService.confirmWithdrawal(userId, request.transactionId(), request.referenceExterne(), request.provider());
    }

    @PostMapping("/{userId}/paiement")
    public WalletTransaction payment(@PathVariable UUID userId, @RequestBody PaymentRequest request) {
        return walletService.transfer(userId, request.destinataireId(), request.montant(), request.description());
    }

    public record MoneyRequest(BigDecimal montant, String referenceExterne, String description, String provider) {}
    public record OrangeMoneyDepositRequest(BigDecimal montant, String referenceExterne, String provider) {}
    public record PaymentRequest(UUID destinataireId, BigDecimal montant, String description) {}
    public record ConfirmationRequest(UUID transactionId, String referenceExterne, String provider) {}
}
