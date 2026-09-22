package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.ContactMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ContactMessageRepo extends JpaRepository<ContactMessage, UUID> {}
