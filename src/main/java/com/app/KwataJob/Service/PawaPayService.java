package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.WalletTransaction;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PawaPayService {
  private final WalletService walletService;
  private final ObjectMapper objectMapper;
  @Value("${pawapay.api-token:}") private String token;
  @Value("${pawapay.api-url:https://api.sandbox.pawapay.io}") private String url;
  public JsonNode activeConfiguration() { return get("/v2/active-conf"); }

  public String normalizeProvider(String provider) {
    if (provider == null || provider.isBlank()) return "ORANGE_CMR";
    String p = provider.trim().toUpperCase();
    if (p.contains("ORANGE")) return "ORANGE_CMR";
    if (p.contains("MTN") || p.contains("MOMO")) return "MTN_MOMO_CMR";
    return p;
  }

  public JsonNode initiateDeposit(UUID userId, BigDecimal amount, String phone, String provider, String currency) {
    String depositId = UUID.randomUUID().toString();
    String phoneNumber = normalizePhone(phone);
    String resolvedProvider = normalizeProvider(provider);
    String resolvedCurrency = (currency == null || currency.isBlank()) ? "XAF" : currency.trim().toUpperCase();
    WalletTransaction transaction = walletService.requestDeposit(userId, amount, "PAWAPAY", depositId, "Dépôt pawaPay");

    Map<String, Object> body = new LinkedHashMap<>();
    body.put("depositId", depositId);
    body.put("payer", Map.of("type", "MMO", "accountDetails", Map.of("phoneNumber", phoneNumber, "provider", resolvedProvider)));
    body.put("amount", amount.stripTrailingZeros().toPlainString());
    body.put("currency", resolvedCurrency);
    body.put("clientReferenceId", transaction.getId().toString());
    body.put("customerMessage", "WARAP wallet");

    try {
      String raw = client().post().uri("/v2/deposits").body(body).retrieve().body(String.class);
      JsonNode resp = objectMapper.readTree(raw == null || raw.isBlank() ? "{}" : raw);
      String status = statusOf(resp);
      if (isTerminalFailure(status)) {
        safeFail(depositId);
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, failureMessage(resp));
      }
      ObjectNode out = objectMapper.createObjectNode();
      out.put("depositId", depositId);
      out.put("status", status.isBlank() ? "ACCEPTED" : status);
      return out;
    } catch (ResponseStatusException e) {
      throw e;
    } catch (RestClientResponseException e) {
      safeFail(depositId);
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "pawaPay refuse la demande: " + e.getStatusCode() + " - " + e.getResponseBodyAsString());
    } catch (Exception e) {
      safeFail(depositId);
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "pawaPay indisponible: " + e.getMessage());
    }
  }

  public JsonNode fetchDepositStatus(String depositId) {
    return get("/v2/deposits/" + depositId);
  }

  public WalletTransaction verifyAndProcessDeposit(String depositId) {
    JsonNode resp = fetchDepositStatus(depositId);
    JsonNode data = resp.path("data");
    if (data.isMissingNode() || data.isNull()) {
      data = resp;
    }
    String status = data.path("status").asText("");
    if ("COMPLETED".equalsIgnoreCase(status)) {
      String amountStr = data.path("amount").asText();
      BigDecimal amount = (amountStr != null && !amountStr.isBlank()) ? new BigDecimal(amountStr) : null;
      if (amount == null) {
        WalletTransaction tx = walletService.getTransactionByReference(depositId);
        amount = tx.getMontant();
      }
      return walletService.confirmPawaPayDeposit(depositId, amount);
    } else if ("FAILED".equalsIgnoreCase(status) || "REJECTED".equalsIgnoreCase(status)) {
      return walletService.failPawaPayDeposit(depositId);
    }
    return walletService.getTransactionByReference(depositId);
  }

  public WalletTransaction handleWebhook(String rawBody) {
    try {
      JsonNode root = objectMapper.readTree(rawBody);
      JsonNode data = root.path("data");
      if (data.isMissingNode() || data.isNull() || !data.has("depositId")) {
        data = root;
      }
      String depositId = data.path("depositId").asText(null);
      if (depositId == null || depositId.isBlank()) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "depositId absent du webhook pawaPay");
      }
      return verifyAndProcessDeposit(depositId);
    } catch (ResponseStatusException rse) {
      throw rse;
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Format invalide pour le webhook pawaPay");
    }
  }

  private String statusOf(JsonNode resp) {
    String nested = resp.path("data").path("status").asText("");
    if (!nested.isBlank()) return nested;
    return resp.path("status").asText("");
  }

  private boolean isTerminalFailure(String status) {
    return "FAILED".equalsIgnoreCase(status) || "REJECTED".equalsIgnoreCase(status);
  }

  private String failureMessage(JsonNode resp) {
    JsonNode reason = resp.path("failureReason");
    if (reason.isMissingNode() || reason.isNull()) {
      reason = resp.path("data").path("failureReason");
    }
    String message = reason.path("failureMessage").asText("");
    if (message.isBlank()) message = reason.isTextual() ? reason.asText("") : "";
    return message.isBlank() ? "pawaPay a refusé le dépôt" : message;
  }

  private void safeFail(String depositId) {
    try {
      walletService.failPawaPayDeposit(depositId);
    } catch (RuntimeException ignored) {
      // Le dépôt reste en attente si la transaction locale n'est plus annulable.
    }
  }

  private JsonNode get(String path) {
    try {
      return objectMapper.readTree(client().get().uri(path).retrieve().body(String.class));
    } catch (RestClientResponseException e) {
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "pawaPay erreur: " + e.getStatusCode());
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Impossible de joindre pawaPay");
    }
  }

  private RestClient client() {
    if (token == null || token.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "PAWAPAY_API_TOKEN absent");
    return RestClient.builder().baseUrl(url).defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token).defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE).build();
  }

  private String normalizePhone(String phone) {
    String p = phone == null ? "" : phone.replaceAll("[\\s().-]", "");
    if (p.startsWith("+237")) p = p.substring(4);
    else if (p.startsWith("237")) p = p.substring(3);
    if (!p.matches("6\\d{8}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Numéro camerounais invalide (9 chiffres commençant par 6)");
    return "237" + p;
  }
}