package com.app.KwataJob.Controller;

import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.RiseAnalyticsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
	private static final Set<String> EVENTS = Set.of(
			"user_registered", "user_connected", "user_disconnected",
			"session_heartbeat", "message_sent", "feature_used");
	private static final Set<String> FEATURES = Set.of(
			"feed", "jobs", "store", "profile", "messaging", "events", "search");
	private static final int MAX_EVENTS_PER_MINUTE = 60;
	private static final long WINDOW_MILLIS = 60_000;

	private final UserRepo users;
	private final RiseAnalyticsService analytics;
	private final ConcurrentHashMap<UUID, EventWindow> eventWindows = new ConcurrentHashMap<>();

	public AnalyticsController(UserRepo users, RiseAnalyticsService analytics) {
		this.users = users;
		this.analytics = analytics;
	}

	@PostMapping("/events")
	public void track(@Valid @RequestBody TrackAnalyticsRequest request) {
		if (!EVENTS.contains(request.eventName())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported analytics event");
		}
		if (!users.existsById(request.userId())) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
		}
		if ("feature_used".equals(request.eventName())
				&& !FEATURES.contains(request.feature())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported feature");
		}
		if (!allowEvent(request.userId())) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Too many analytics events");
		}
		analytics.track(
				request.userId(), request.eventName(), request.feature(), request.sessionId());
	}

	private boolean allowEvent(UUID userId) {
		long now = System.currentTimeMillis();
		EventWindow window = eventWindows.computeIfAbsent(userId, ignored -> new EventWindow(now));
		synchronized (window) {
			if (now - window.startedAt >= WINDOW_MILLIS) {
				window.startedAt = now;
				window.count = 0;
			}
			if (window.count >= MAX_EVENTS_PER_MINUTE) {
				return false;
			}
			window.count++;
		}
		if (eventWindows.size() > 10_000) {
			eventWindows.entrySet().removeIf(entry -> {
				EventWindow oldWindow = entry.getValue();
				synchronized (oldWindow) {
					return now - oldWindow.startedAt >= WINDOW_MILLIS;
				}
			});
		}
		return true;
	}

	public record TrackAnalyticsRequest(
			@NotNull UUID userId,
			@NotBlank @Pattern(regexp = "[a-z_]{1,40}") String eventName,
			@Size(max = 32) String feature,
			@Size(max = 128) String sessionId) {
	}

	private static final class EventWindow {
		private long startedAt;
		private int count;

		private EventWindow(long startedAt) {
			this.startedAt = startedAt;
		}
	}
}
