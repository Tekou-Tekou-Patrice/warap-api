package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.AnnouncementCampaign;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementCampaignRepo
		extends JpaRepository<AnnouncementCampaign, UUID> {
	List<AnnouncementCampaign> findTop20ByOrderByCreatedAtDesc();
}
