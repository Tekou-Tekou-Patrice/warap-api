package com.app.KwataJob.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClientException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class RiseAnalyticsService {
	private static final Logger logger = LoggerFactory.getLogger(RiseAnalyticsService.class);
	private final RestClient client;
	private final String apiKey;

	public RiseAnalyticsService(
			@Value("${rise.analytics.url:http://localhost:8080}") String baseUrl,
			@Value("${rise.analytics.api-key:}") String apiKey) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofSeconds(3));
		requestFactory.setReadTimeout(Duration.ofSeconds(5));
		this.client = RestClient.builder()
				.baseUrl(baseUrl)
				.requestFactory(requestFactory)
				.build();
		this.apiKey = apiKey;
	}

	public void track(UUID userId, String eventName, String feature, String sessionId) {
		if (apiKey.isBlank()) {
			return;
		}
		Map<String, Object> properties = feature == null
				? Map.of()
				: Map.of("feature", feature);
		try {
			client.post()
					.uri("/api/v1/events")
					.header("X-API-Key", apiKey)
					.body(new RiseEvent(
							eventName, userId.toString(), sessionId, Instant.now(), properties))
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientException exception) {
			logger.warn("Could not forward analytics event '{}': {}", eventName, exception.getMessage());
		}
	}

	private record RiseEvent(
			String eventName,
			String userId,
			String sessionId,
			Instant occurredAt,
			Map<String, Object> properties) {
	}
}
