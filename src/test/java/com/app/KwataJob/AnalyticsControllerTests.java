package com.app.KwataJob;

import com.app.KwataJob.Controller.AnalyticsController;
import com.app.KwataJob.Controller.AnalyticsController.TrackAnalyticsRequest;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.RiseAnalyticsService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnalyticsControllerTests {
	private final UserRepo users = mock(UserRepo.class);
	private final RiseAnalyticsService analytics = mock(RiseAnalyticsService.class);
	private final AnalyticsController controller = new AnalyticsController(users, analytics);

	@Test
	void forwardsAllowedEventsForExistingUsers() {
		UUID userId = UUID.randomUUID();
		when(users.existsById(userId)).thenReturn(true);

		controller.track(new TrackAnalyticsRequest(userId, "message_sent", null, "session-1"));

		verify(analytics).track(userId, "message_sent", null, "session-1");
	}

	@Test
	void rejectsUnknownFeatures() {
		UUID userId = UUID.randomUUID();
		when(users.existsById(userId)).thenReturn(true);

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> controller.track(new TrackAnalyticsRequest(
						userId, "feature_used", "unknown", "session-1")));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
		verify(analytics, never()).track(userId, "feature_used", "unknown", "session-1");
	}

	@Test
	void rejectsEventsForUnknownUsers() {
		UUID userId = UUID.randomUUID();

		ResponseStatusException exception = assertThrows(
				ResponseStatusException.class,
				() -> controller.track(new TrackAnalyticsRequest(
						userId, "message_sent", null, "session-1")));

		assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
		verify(analytics, never()).track(userId, "message_sent", null, "session-1");
	}
}
