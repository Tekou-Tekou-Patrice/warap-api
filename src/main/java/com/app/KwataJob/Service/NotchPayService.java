package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Entity.WalletTransaction;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotchPayService {
    private final WalletService walletService;
    private final UserRepo userRepo;
    private final ObjectMapper objectMapper;

    @Value("${notchpay.private-key:}")
    private String privateKey;

    @Value("${notchpay.api-url:https://api.notchpay.co}")
    private String apiUrl;

    @Value("${notchpay.authorization-prefix:Bearer }")
    private String authorizationPrefix;

    public InitiationResult initiateDeposit(UUID userId, BigDecimal amount, String phone) {
        User user = findUser(userId);
        String recipientPhone = requirePhone(phone, user);
        String reference = "depot-" + UUID.randomUUID();
        WalletTransaction transaction = walletService.requestDeposit(
                userId, amount, "NOTCHPAY", reference, "Dépôt Notch Pay");

        try {
            String response = createAndChargePayment(
                    amount, reference, recipientPhone, user.getEmail());
            return new InitiationResult(transaction, reference, response);
        } catch (ResponseStatusException exception) {
            walletService.failNotchPayDeposit(reference);
            throw exception;
        }
    }

    public InitiationResult initiateWithdrawal(UUID userId, BigDecimal amount, String phone) {
        User user = findUser(userId);
        String recipientPhone = requirePhone(phone, user);
        String reference = "retrait-" + UUID.randomUUID();
        WalletTransaction transaction = walletService.requestWithdrawal(
                userId, amount, "NOTCHPAY", reference, "Retrait Notch Pay");

        String response;
        try {
            response = postTransfer(amount, reference, recipientPhone);
        } catch (ResponseStatusException exception) {
            walletService.failNotchPayWithdrawal(reference);
            throw exception;
        }
        WalletTransaction completed = walletService.confirmWithdrawal(
                userId, transaction.getId(), reference, "NOTCHPAY");
        return new InitiationResult(completed, reference, response);
    }

    private String createAndChargePayment(
            BigDecimal amount, String reference, String phone, String email) {
        Map<String, Object> createBody = new HashMap<>();
        createBody.put("amount", amount);
        createBody.put("currency", "XAF");
        createBody.put("reference", reference);
        createBody.put("description", "Dépôt wallet WARAP");
        if (email != null && !email.isBlank()) {
            createBody.put("email", email);
        }
        post("/payments", createBody);

        Map<String, Object> data = new HashMap<>();
        data.put("account_number", phone);
        Map<String, Object> chargeBody = new HashMap<>();
        chargeBody.put("channel", "cm.orange");
        chargeBody.put("data", data);
        return post("/payments/" + reference, chargeBody);
    }

    private String postTransfer(BigDecimal amount, String reference, String phone) {
        Map<String, Object> recipientBody = new HashMap<>();
        recipientBody.put("channel", "cm.orange");
        recipientBody.put("name", "WARAP");
        recipientBody.put("phone", phone);
        recipientBody.put("account_number", phone);
        String recipientResponse = post("/recipients", recipientBody);

        String recipientId = extractRecipientId(recipientResponse);
        Map<String, Object> transferBody = new HashMap<>();
        transferBody.put("recipient", recipientId);
        transferBody.put("amount", amount);
        transferBody.put("currency", "XAF");
        return post("/transfers", transferBody);
    }

    private String extractRecipientId(String response) {
        try {
            JsonNode recipient = objectMapper.readTree(response).path("recipient");
            String id = recipient.path("id").asText(null);
            if (id == null || id.isBlank()) {
                throw new ResponseStatusException(
                        org.springframework.http.HttpStatus.BAD_GATEWAY,
                        "Notch Pay n'a pas retourné d'identifiant destinataire");
            }
            return id;
        } catch (JacksonException | IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Réponse destinataire Notch Pay invalide");
        }
    }

    private String post(String path, Map<String, Object> body) {
        if (privateKey == null || privateKey.isBlank()) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                    "La clé privée Notch Pay n'est pas configurée");
        }

        try {
            return RestClient.builder()
                    .baseUrl(apiUrl)
                    .defaultHeader(HttpHeaders.AUTHORIZATION, authorizationPrefix + privateKey)
                    .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .build()
                    .post()
                    .uri(path)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Notch Pay a refusé la demande de paiement");
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Notch Pay est indisponible");
        }
    }

    private User findUser(UUID userId) {
        return userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    private String requirePhone(String requestedPhone, User user) {
        String phone = requestedPhone == null || requestedPhone.isBlank()
                ? user.getTelephone()
                : requestedPhone.trim();
        if (phone == null || phone.isBlank()) {
            throw new ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "Le numéro de téléphone Mobile Money est obligatoire");
        }
        return phone;
    }

    public record InitiationResult(
            WalletTransaction transaction,
            String reference,
            String notchPayResponse) {
    }
}
