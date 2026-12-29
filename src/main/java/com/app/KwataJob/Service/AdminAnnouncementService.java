package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.AnnouncementCampaign;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.AnnouncementCampaignRepo;
import com.app.KwataJob.Repository.UserRepo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AdminAnnouncementService {
	private static final Logger logger = LoggerFactory.getLogger(AdminAnnouncementService.class);
	private final AdminAccessService adminAccess;
	private final UserRepo users;
	private final AnnouncementCampaignRepo campaigns;
	private final AppNotificationService notifications;
	private final ObjectProvider<JavaMailSender> mailSenders;

	@Value("${kwatajob.announcements.smtp-enabled:false}")
	private boolean smtpEnabled;

	@Value("${kwatajob.announcements.sender:}")
	private String senderAddress;

	@Transactional
	public CampaignResult send(
			UUID adminUserId, String password, SendAnnouncementRequest request) {
		User admin = adminAccess.requireAdmin(adminUserId, password);
		Channel channel = Channel.parse(request.channel());
		if (channel == Channel.SMS) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE, "Le fournisseur SMS n’est pas encore configuré");
		}
		JavaMailSender mailSender = null;
		if (channel.email) {
			mailSender = configuredMailSender();
		}

		List<User> recipients = users.findAll();
		AnnouncementCampaign campaign = campaigns.saveAndFlush(new AnnouncementCampaign(
				admin, request.title().trim(), request.message().trim(), channel.name()));
		int appSent = 0;
		int emailSent = 0;
		int emailSkipped = 0;
		int emailFailed = 0;

		for (User recipient : recipients) {
			if (channel.app) {
				notifications.create(
						recipient.getId(),
						"ANNOUNCEMENT",
						request.title().trim(),
						request.message().trim(),
						Map.of());
				appSent++;
			}
			if (channel.email) {
				String email = recipient.getEmail();
				if (email == null || email.isBlank()) {
					emailSkipped++;
					continue;
				}
				SimpleMailMessage mail = new SimpleMailMessage();
				mail.setFrom(senderAddress);
				mail.setTo(email.trim());
				mail.setSubject(request.title().trim());
				mail.setText(request.message().trim());
				try {
					mailSender.send(mail);
					emailSent++;
				} catch (MailException exception) {
					emailFailed++;
					logger.warn("Could not send an announcement email to one recipient");
				}
			}
		}

		campaign.setResults(appSent, emailSent, emailSkipped, emailFailed);
		campaigns.save(campaign);
		return new CampaignResult(
				campaign.getTitle(),
				campaign.getChannel(),
				appSent,
				emailSent,
				emailSkipped,
				emailFailed,
				campaign.getCreatedAt());
	}

	@Transactional(readOnly = true)
	public List<CampaignResult> recent(UUID adminUserId, String password) {
		adminAccess.requireAdmin(adminUserId, password);
		return campaigns.findTop20ByOrderByCreatedAtDesc().stream()
				.map(campaign -> new CampaignResult(
						campaign.getTitle(),
						campaign.getChannel(),
						campaign.getAppSent(),
						campaign.getEmailSent(),
						campaign.getEmailSkipped(),
						campaign.getEmailFailed(),
						campaign.getCreatedAt()))
				.toList();
	}

	private JavaMailSender configuredMailSender() {
		if (!smtpEnabled || senderAddress == null || senderAddress.isBlank()) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE, "L’envoi e-mail SMTP n’est pas configuré");
		}
		JavaMailSender mailSender = mailSenders.getIfAvailable();
		if (mailSender == null) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE, "Le fournisseur e-mail SMTP est indisponible");
		}
		return mailSender;
	}

	public record SendAnnouncementRequest(
			@NotBlank @Size(max = 120) String title,
			@NotBlank @Size(max = 4000) String message,
			@NotBlank String channel) {
	}

	public record CampaignResult(
			String title,
			String channel,
			int appSent,
			int emailSent,
			int emailSkipped,
			int emailFailed,
			LocalDateTime createdAt) {
	}

	private enum Channel {
		APP(true, false),
		EMAIL(false, true),
		APP_AND_EMAIL(true, true),
		SMS(false, false);

		private final boolean app;
		private final boolean email;

		Channel(boolean app, boolean email) {
			this.app = app;
			this.email = email;
		}

		private static Channel parse(String value) {
			try {
				return Channel.valueOf(value);
			} catch (IllegalArgumentException | NullPointerException exception) {
				throw new ResponseStatusException(
						HttpStatus.BAD_REQUEST, "Canal d’annonce invalide");
			}
		}
	}
}
