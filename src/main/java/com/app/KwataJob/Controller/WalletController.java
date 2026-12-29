package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Wallet;
import com.app.KwataJob.Entity.WalletTransaction;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.NotchPayService;
import com.app.KwataJob.Service.PawaPayService;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.SasPayService;
import com.app.KwataJob.Service.WalletService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {
    private final WalletService walletService;
    private final PasswordService passwordService;
    private final UserRepo userRepo;
    private final ProfilRepo profilRepo;
    private final NotchPayService notchPayService;
    private final SasPayService sasPayService;
    private final PawaPayService pawaPayService;
    private final ObjectMapper objectMapper;

    @Value("${notchpay.webhook-secret:}")
    private String notchPayWebhookSecret;

    @GetMapping("/{userId}")
    public Wallet get(@PathVariable UUID userId,
                      @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.getOrCreate(userId);
    }

    @GetMapping("/{userId}/transactions")
    public List<WalletTransaction> history(@PathVariable UUID userId,
                                           @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.history(userId);
    }

    @GetMapping("/{senderId}/destinataire")
    public RecipientLookup lookupRecipient(
            @PathVariable UUID senderId,
            @RequestParam String telephone,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        passwordService.verifyWalletPassword(senderId, password);
        String normalizedPhone = normalizeCameroonMobile(telephone);
        User recipient = userRepo.findByTelephone(normalizedPhone)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucun compte WARAP trouvé avec ce numéro"));
        if (recipient.getId().equals(senderId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Vous ne pouvez pas vous envoyer de l’argent");
        }
        Profil profile = profilRepo.findByUserId(recipient.getId()).orElse(null);
        return new RecipientLookup(
                recipient.getId(),
                profile == null ? null : profile.getNom(),
                recipient.getTelephone(),
                profile == null ? null : profile.getTitre(),
                profile == null ? null : profile.getVille(),
                profile == null ? null : profile.getPhotoUrl());
    }

    @PostMapping("/{userId}/depot")
    public WalletTransaction deposit(@PathVariable UUID userId,
                                     @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                     @RequestBody MoneyRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.requestDeposit(
                userId,
                request.montant(),
                request.provider(),
                request.referenceExterne(),
                request.description());
    }

    @PostMapping("/{userId}/depot/notchpay")
    public NotchPayService.InitiationResult initiateNotchPayDeposit(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @RequestBody NotchPayDepositRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return notchPayService.initiateDeposit(userId, request.montant(), request.telephone());
    }

    @GetMapping("/pawapay/active-conf")
    public JsonNode pawaPayActiveConf() { return pawaPayService.activeConfiguration(); }

    @PostMapping("/{userId}/depot/pawapay")
    public JsonNode pawaPayDeposit(@PathVariable UUID userId,
                                   @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                   @RequestBody PawaPayDepositRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return pawaPayService.initiateDeposit(userId, request.montant(), request.telephone(), request.provider(), request.currency());
    }

    @GetMapping("/pawapay/check/{depositId}")
    public WalletTransaction checkPawaPayDeposit(@PathVariable String depositId) {
        return pawaPayService.verifyAndProcessDeposit(depositId);
    }

    @PostMapping("/{userId}/depot/saspay")
    public SasPayService.CheckoutResult sasPayDeposit(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @RequestBody SasPayDepositRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        Profil profile = profilRepo.findByUserId(userId).orElse(null);
        String customerName = request.customerName() == null || request.customerName().isBlank()
                ? profile == null ? null : profile.getNom()
                : request.customerName();
        String customerEmail = request.customerEmail() == null || request.customerEmail().isBlank()
                ? user.getEmail()
                : request.customerEmail();
        return sasPayService.createDeposit(
                userId,
                request.montant(),
                customerEmail,
                customerName,
                user.getTelephone());
    }

    @GetMapping("/{userId}/depot/saspay/check/{checkoutSessionId}")
    public WalletTransaction checkSasPayDeposit(
            @PathVariable UUID userId,
            @PathVariable String checkoutSessionId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        passwordService.verifyWalletPassword(userId, password);
        return sasPayService.verifyDeposit(userId, checkoutSessionId);
    }

    @PostMapping("/saspay/webhook")
    public ResponseEntity<Void> receiveSasPayWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @RequestHeader(value = "X-Webhook-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "X-Webhook-Event", required = false) String event) {
        sasPayService.handleWebhook(rawBody, signature, timestamp, event);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/pawapay")
    public ResponseEntity<WalletTransaction> recevoirWebhookPawaPay(@RequestBody String rawBody) {
        WalletTransaction tx = pawaPayService.handleWebhook(rawBody);
        return ResponseEntity.ok(tx);
    }

    @PostMapping("/{userId}/depot/confirm")
    public WalletTransaction confirmDeposit(@PathVariable UUID userId,
                                           @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                           @RequestBody ConfirmationRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.confirmDeposit(userId, request.transactionId(), request.referenceExterne(), request.provider());
    }

    @PostMapping("/notchpay")
    public ResponseEntity<Void> recevoirWebhookNotchPay(
            @RequestBody String rawBody,
            @RequestHeader(value = "x-notch-signature", required = false) String signature) {
        if (!verifierSignature(rawBody, signature)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            JsonNode payload = objectMapper.readTree(rawBody);
            String type = payload.path("type").asText(null);
            JsonNode data = payload.path("data");
            String reference = data.path("reference").asText(null);

            if (reference == null || reference.isBlank()) {
                return ResponseEntity.badRequest().build();
            }
            if ("payment.complete".equals(type) && "complete".equals(data.path("status").asText())) {
                JsonNode amountTotal = data.get("amount_total");
                if (amountTotal == null || !amountTotal.isNumber()) {
                    return ResponseEntity.badRequest().build();
                }
                walletService.confirmNotchPayDeposit(reference, amountTotal.decimalValue());
            } else if ("payment.failed".equals(type) || "payment.cancelled".equals(type)) {
                walletService.failNotchPayDeposit(reference);
            }
            return ResponseEntity.ok().build();
        } catch (ResponseStatusException exception) {
            return ResponseEntity.status(exception.getStatusCode()).build();
        } catch (JacksonException | IllegalArgumentException exception) {
            return ResponseEntity.badRequest().build();
        }
    }

    @PostMapping("/{userId}/depot-orange-money")
    public WalletTransaction orangeMoneyDeposit(@PathVariable UUID userId,
                                                @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                                @RequestBody OrangeMoneyDepositRequest request) {
        passwordService.verifyWalletPassword(userId, password);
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
    public WalletTransaction withdraw(@PathVariable UUID userId,
                                      @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                      @RequestBody MoneyRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.requestWithdrawal(
                userId,
                request.montant(),
                request.provider(),
                request.referenceExterne(),
                request.description());
    }

    @PostMapping("/{userId}/retrait/notchpay")
    public NotchPayService.InitiationResult initiateNotchPayWithdrawal(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @RequestBody NotchPayWithdrawalRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return notchPayService.initiateWithdrawal(userId, request.montant(), request.telephone());
    }

    @PostMapping("/{userId}/retrait/confirm")
    public WalletTransaction confirmWithdraw(@PathVariable UUID userId,
                                            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                            @RequestBody ConfirmationRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.confirmWithdrawal(userId, request.transactionId(), request.referenceExterne(), request.provider());
    }

    @PostMapping("/{userId}/paiement")
    public WalletTransaction payment(@PathVariable UUID userId,
                                     @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                     @RequestBody PaymentRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return walletService.transfer(userId, request.destinataireId(), request.montant(), request.description());
    }

    public record MoneyRequest(BigDecimal montant, String referenceExterne, String description, String provider) {}
    public record NotchPayDepositRequest(BigDecimal montant, String telephone) {}
    public record SasPayDepositRequest(BigDecimal montant, String customerEmail, String customerName) {}
    public record PawaPayDepositRequest(BigDecimal montant, String telephone, String provider, String currency) {}
    public record NotchPayWithdrawalRequest(BigDecimal montant, String telephone) {}
    public record OrangeMoneyDepositRequest(BigDecimal montant, String referenceExterne, String provider) {}
    public record PaymentRequest(UUID destinataireId, BigDecimal montant, String description) {}
    public record RecipientLookup(
            UUID userId, String nom, String telephone, String titre, String ville, String photoUrl) {}
    public record ConfirmationRequest(UUID transactionId, String referenceExterne, String provider) {}

    private String normalizeCameroonMobile(String input) {
        String value = input == null ? "" : input.replaceAll("[\\s().-]", "");
        if (value.startsWith("+237")) value = value.substring(4);
        else if (value.startsWith("237")) value = value.substring(3);
        if (!value.matches("6\\d{8}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Saisissez un numéro camerounais de 9 chiffres commençant par 6");
        }
        return value;
    }

    private boolean verifierSignature(String payload, String signatureRecue) {
        if (payload == null || signatureRecue == null || notchPayWebhookSecret == null
                || notchPayWebhookSecret.isBlank()) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    notchPayWebhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String signatureCalculee = toHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(
                    signatureCalculee.getBytes(StandardCharsets.US_ASCII),
                    signatureRecue.trim().toLowerCase(Locale.ROOT)
                            .getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException exception) {
            return false;
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            int unsignedValue = value & 0xff;
            result.append(Character.forDigit(unsignedValue >>> 4, 16));
            result.append(Character.forDigit(unsignedValue & 0x0f, 16));
        }
        return result.toString();
    }
}
