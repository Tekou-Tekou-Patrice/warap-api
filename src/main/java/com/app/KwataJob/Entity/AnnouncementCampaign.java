package com.app.KwataJob.Entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "announcement_campaigns")
public class AnnouncementCampaign {
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "admin_user_id", nullable = false)
	private User admin;

	@Column(nullable = false, length = 120)
	private String title;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String message;

	@Column(nullable = false, length = 24)
	private String channel;

	@Column(nullable = false)
	private int appSent;

	@Column(nullable = false)
	private int emailSent;

	@Column(nullable = false)
	private int emailSkipped;

	@Column(nullable = false)
	private int emailFailed;

	@CreationTimestamp
	private LocalDateTime createdAt;

	protected AnnouncementCampaign() {
	}

	public AnnouncementCampaign(User admin, String title, String message, String channel) {
		this.admin = admin;
		this.title = title;
		this.message = message;
		this.channel = channel;
	}

	public UUID getId() {
		return id;
	}

	public String getTitle() {
		return title;
	}

	public String getMessage() {
		return message;
	}

	public String getChannel() {
		return channel;
	}

	public int getAppSent() {
		return appSent;
	}

	public int getEmailSent() {
		return emailSent;
	}

	public int getEmailSkipped() {
		return emailSkipped;
	}

	public int getEmailFailed() {
		return emailFailed;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setResults(int appSent, int emailSent, int emailSkipped, int emailFailed) {
		this.appSent = appSent;
		this.emailSent = emailSent;
		this.emailSkipped = emailSkipped;
		this.emailFailed = emailFailed;
	}
}
