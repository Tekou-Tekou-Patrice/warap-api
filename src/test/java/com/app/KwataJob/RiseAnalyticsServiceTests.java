package com.app.KwataJob;

import com.app.KwataJob.Service.RiseAnalyticsService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class RiseAnalyticsServiceTests {
	@Test
	void skipsForwardingWhenRiseAnalyticsIsNotConfigured() {
		RiseAnalyticsService service = new RiseAnalyticsService("http://localhost:8080", "");

		assertDoesNotThrow(() -> service.track(UUID.randomUUID(), "user_connected", null, "session-1"));
	}

	@Test
	void doesNotFailTheRequestWhenRiseAnalyticsIsUnavailable() {
		RiseAnalyticsService service = new RiseAnalyticsService("http://localhost:1", "configured-key");

		assertDoesNotThrow(() -> service.track(UUID.randomUUID(), "user_connected", null, "session-1"));
	}
}
