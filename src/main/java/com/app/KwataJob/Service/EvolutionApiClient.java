package com.app.KwataJob.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Map;
import java.util.regex.Pattern;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Service
public class EvolutionApiClient {
    private static final Logger logger = LoggerFactory.getLogger(EvolutionApiClient.class);
    private static final Pattern INSTANCE_NAME = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    @Value("${evolution.api-url:}")
    private String apiUrl;

    @Value("${evolution.api-key:}")
    private String apiKey;

    @Value("${evolution.instance:}")
    private String instance;

    public void sendText(String telephone, String text) {
        validateConfiguration();
        String number = telephone.replaceAll("\\D", "");
        if (number.matches("6\\d{8}")) {
            number = "237" + number;
        }

        try {
            RestClient.builder()
                    .baseUrl(apiUrl.replaceAll("/+$", ""))
                    .build()
                    .post()
                    .uri("/message/sendText/{instanceName}", instance)
                    .header("apikey", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(textPayload(number, text))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            logger.warn("Evolution API could not send a WhatsApp message");
            throw new ResponseStatusException(
                    SERVICE_UNAVAILABLE, "WhatsApp ne peut pas envoyer le code pour le moment.");
        }

    }

    static Map<String, String> textPayload(String number, String text) {
        return Map.of("number", number, "text", text);
    }

    private void validateConfiguration() {
        boolean validUrl = false;
        try {
            URI uri = URI.create(apiUrl);
            validUrl = ("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && (uri.getPath() == null || uri.getPath().isBlank() || "/".equals(uri.getPath()))
                    && uri.getQuery() == null
                    && uri.getFragment() == null;
        } catch (IllegalArgumentException | NullPointerException exception) {
            validUrl = false;
        }
        if (!validUrl || apiKey == null || apiKey.isBlank()
                || instance == null || !INSTANCE_NAME.matcher(instance).matches()) {
            throw new ResponseStatusException(
                    SERVICE_UNAVAILABLE, "Le service WhatsApp n’est pas encore configuré.");
        }
    }
}
