package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.WalletTransaction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
public class SasPayService {
    private static final String PROVIDER = "SASPAY";
    private static final String XAF = "XAF";
    private static final Logger logger = LoggerFactory.getLogger(SasPayService.class);

    private final WalletService walletService;
    private final ObjectMapper objectMapper;

    @Value("${saspay.api-url:https://sandbox-api.saspay.me/api/v1}")
    private String apiUrl;

    @Value("${saspay.api-key:}")
    private String apiKey;

    @Value("${saspay.webhook-secret:}")
    private String webhookSecret;

    public SasPayService(
            WalletService walletService,
            ObjectMapper objectMapper) {
        this.walletService = walletService;
        this.objectMapper = objectMapper;
    }

    public CheckoutResult createDeposit(
            UUID userId,
            BigDecimal amount,
            String customerEmail,
            String customerName,
            String customerPhone) {
        validateConfiguration();
        BigDecimal normalizedAmount = validateAmount(amount);
        String email = requiredText(customerEmail, "Saisissez une adresse e-mail valide.");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adresse e-mail invalide.");
        }
        String name = requiredText(customerName, "Le nom du client est requis.");
        String orderReference = "WARAP-" + UUID.randomUUID();

        WalletTransaction transaction = walletService.requestDeposit(
                userId,
                normalizedAmount,
                PROVIDER,
                orderReference,
                "Dépôt portefeuille via SasPay");

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("amount", normalizedAmount.setScale(2).toPlainString());
        request.put("currency", XAF);
        request.put("country", "CM");
        request.put("description", "Dépôt WARAP");
        request.put("customer_email", email);
        request.put("customer_name", name);
        if (customerPhone != null && !customerPhone.isBlank()) {
            request.put("customer_phone", customerPhone.trim());
        }
        request.put("metadata", Map.of(
                "warap_reference", orderReference,
                "wallet_transaction_id", transaction.getId().toString()));

        try {
            JsonNode response = postJson("/checkout-sessions/", request);
            JsonNode data = response.path("data");
            if (response.has("success") && !response.path("success").asBoolean()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "SasPay a refusé la création du lien de paiement.");
            }
            String sessionId = requiredTextAt(data, "id");
            String checkoutUrl = requiredTextAt(data, "checkout_url");
            validateCheckoutUrl(checkoutUrl);
            walletService.associateSasPayCheckout(orderReference, sessionId);
            return new CheckoutResult(sessionId, checkoutUrl, orderReference);
        } catch (ResponseStatusException exception) {
            walletService.failSasPayDeposit(orderReference, null);
            throw exception;
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().is4xxClientError()) {
                walletService.failSasPayDeposit(orderReference, null);
            }
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Impossible de créer le lien de paiement SasPay.");
        } catch (RestClientException | JacksonException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Impossible de joindre ou lire la réponse SasPay.");
        }
    }

    public WalletTransaction verifyDeposit(UUID userId, String checkoutSessionId) {
        validateConfiguration();
        WalletTransaction transaction =
                walletService.getSasPayDepositByCheckoutId(userId, checkoutSessionId);
        JsonNode session = getJson(
                "/checkout-sessions/" + encodePathSegment(checkoutSessionId) + "/status/");
        String sessionStatus = textAt(session.path("data"), "status");
        String paymentId = textAt(session.path("data"), "transaction_id");
        String transactionStatus = textAt(session.path("data"), "transaction_status");

        if ("CANCELLED".equalsIgnoreCase(sessionStatus)
                || "EXPIRED".equalsIgnoreCase(sessionStatus)
                || "FAILED".equalsIgnoreCase(transactionStatus)) {
            return walletService.failSasPayDeposit(
                    transaction.getReferenceExterne(), checkoutSessionId);
        }
        if (!"PAID".equalsIgnoreCase(sessionStatus)
                || !"SUCCESS".equalsIgnoreCase(transactionStatus)
                || paymentId == null || paymentId.isBlank()) {
            return transaction;
        }

        JsonNode payment = getJson(
                "/payments/" + encodePathSegment(paymentId) + "/verify/");
        JsonNode verified = payment.path("data");
        if (!paymentId.equals(textAt(verified, "id"))
                || !"SUCCESS".equalsIgnoreCase(textAt(verified, "status"))
                || !"INBOUND".equalsIgnoreCase(textAt(verified, "flow_direction"))
                || !XAF.equalsIgnoreCase(textAt(verified, "currency"))) {
            return transaction;
        }

        BigDecimal verifiedAmount = decimalAt(verified, "requested_amount");
        if (verifiedAmount == null || verifiedAmount.compareTo(transaction.getMontant()) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Le montant confirmé par SasPay ne correspond pas au dépôt.");
        }
        return walletService.confirmSasPayDeposit(
                transaction.getReferenceExterne(), checkoutSessionId, verifiedAmount);
    }

    public void handleWebhook(
            String rawBody, String signature, String timestampHeader, String eventHeader) {
        verifyWebhookSignature(rawBody, signature, timestampHeader);
        JsonNode payload;
        try {
            payload = objectMapper.readTree(rawBody);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Événement SasPay invalide.");
        }
        String event = textAt(payload, "event");
        if (event == null || !event.equals(eventHeader)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le type d’événement SasPay ne correspond pas.");
        }
        if ("transaction.success".equals(event)) {
            validateConfiguration();
            refreshPendingDeposits();
        }
    }

    @Scheduled(fixedDelayString = "${saspay.status-poll-interval-ms:60000}")
    public void refreshPendingDeposits() {
        if (apiKey == null || apiKey.isBlank()) return;
        for (WalletService.SasPayDepositRef deposit : walletService.pendingSasPayDeposits()) {
            try {
                verifyDeposit(deposit.userId(), deposit.checkoutSessionId());
            } catch (RuntimeException exception) {
                logger.warn("SasPay status refresh failed for a pending wallet deposit: {}",
                        exception.getMessage());
            }
        }
    }

    private JsonNode postJson(String path, Map<String, ?> body) {
        String response = RestClient.builder()
                .baseUrl(apiUrl)
                .build()
                .post()
                .uri(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
        return parseResponse(response);
    }

    private JsonNode getJson(String path) {
        try {
            String response = RestClient.builder()
                    .baseUrl(apiUrl)
                    .build()
                    .get()
                    .uri(path)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .retrieve()
                    .body(String.class);
            return parseResponse(response);
        } catch (RestClientResponseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "SasPay n’a pas pu vérifier le statut du dépôt.");
        } catch (RestClientException | JacksonException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "Impossible de vérifier le paiement auprès de SasPay.");
        }
    }

    private JsonNode parseResponse(String response) {
        if (response == null || response.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Réponse SasPay vide.");
        }
        try {
            JsonNode root = objectMapper.readTree(response);
            if (root.has("success") && !root.path("success").asBoolean()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "SasPay a rejeté la requête.");
            }
            return root;
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Réponse SasPay invalide.");
        }
    }

    private void validateConfiguration() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "La clé API SasPay n’est pas configurée.");
        }
        boolean validApiUrl;
        try {
            java.net.URI uri = java.net.URI.create(apiUrl);
            validApiUrl = "https".equalsIgnoreCase(uri.getScheme())
                    && (("api.saspay.me".equalsIgnoreCase(uri.getHost())
                    || "sandbox-api.saspay.me".equalsIgnoreCase(uri.getHost()))
                    && "/api/v1".equals(uri.getPath()))
                    && uri.getUserInfo() == null
                    && uri.getQuery() == null
                    && uri.getFragment() == null;
        } catch (IllegalArgumentException exception) {
            validApiUrl = false;
        }
        if (!validApiUrl) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "URL API SasPay invalide.");
        }
    }

    private void verifyWebhookSignature(String rawBody, String signature, String timestampHeader) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Le secret webhook SasPay n’est pas configuré.");
        }
        if (rawBody == null || signature == null || timestampHeader == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Signature SasPay absente.");
        }
        final long timestamp;
        try {
            timestamp = Long.parseLong(timestampHeader);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Horodatage SasPay invalide.");
        }
        long now = java.time.Instant.now().getEpochSecond();
        if (timestamp < now - 300 || timestamp > now + 300) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Webhook SasPay expiré.");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = HexFormat.of().formatHex(mac.doFinal(
                    (timestampHeader + "." + rawBody).getBytes(StandardCharsets.UTF_8)))
                    .getBytes(StandardCharsets.US_ASCII);
            byte[] received = signature.trim().toLowerCase(Locale.ROOT)
                    .getBytes(StandardCharsets.US_ASCII);
            if (!MessageDigest.isEqual(expected, received)) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Signature SasPay invalide.");
            }
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 n’est pas disponible", exception);
        }
    }

    private static BigDecimal validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le montant du dépôt doit être un nombre entier positif.");
        }
        return amount;
    }

    private static String requiredText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
        }
        return value.trim();
    }

    private static String requiredTextAt(JsonNode node, String field) {
        String value = textAt(node, field);
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "La réponse SasPay ne contient pas " + field + ".");
        }
        return value;
    }

    private static String textAt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText(null);
    }

    private static BigDecimal decimalAt(JsonNode node, String field) {
        String value = textAt(node, field);
        if (value == null) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void validateCheckoutUrl(String checkoutUrl) {
        try {
            java.net.URI uri = java.net.URI.create(checkoutUrl);
            String expectedHost = apiUrl.contains("sandbox-api.saspay.me")
                    ? "sandbox-checkout.saspay.me"
                    : "pay.saspay.me";
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !expectedHost.equalsIgnoreCase(uri.getHost())
                    || uri.getUserInfo() != null
                    || uri.getFragment() != null) {
                throw new IllegalArgumentException("Untrusted SasPay checkout URL");
            }
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "L’URL de paiement retournée par SasPay est invalide.");
        }
    }

    private static String encodePathSegment(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }

    public record CheckoutResult(String checkoutSessionId, String checkoutUrl, String orderReference) {}
}
