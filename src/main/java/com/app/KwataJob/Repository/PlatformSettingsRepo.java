package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.PlatformSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformSettingsRepo extends JpaRepository<PlatformSettings, Long> {
}
