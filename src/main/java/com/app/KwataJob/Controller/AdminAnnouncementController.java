package com.app.KwataJob.Controller;

import com.app.KwataJob.Service.AdminAnnouncementService;
import com.app.KwataJob.Service.AdminAnnouncementService.CampaignResult;
import com.app.KwataJob.Service.AdminAnnouncementService.SendAnnouncementRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/announcements")
public class AdminAnnouncementController {
	private final AdminAnnouncementService announcements;

	public AdminAnnouncementController(AdminAnnouncementService announcements) {
		this.announcements = announcements;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public CampaignResult send(
			@RequestHeader("X-Admin-User-Id") UUID adminUserId,
			@RequestHeader("X-Admin-Password") String password,
			@Valid @RequestBody SendAnnouncementRequest request) {
		return announcements.send(adminUserId, password, request);
	}

	@GetMapping
	public List<CampaignResult> recent(
			@RequestHeader("X-Admin-User-Id") UUID adminUserId,
			@RequestHeader("X-Admin-Password") String password) {
		return announcements.recent(adminUserId, password);
	}
}
