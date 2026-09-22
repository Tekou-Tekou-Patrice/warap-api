package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConversationRepo extends JpaRepository<Conversation, UUID> {
    List<Conversation> findByExpediteurIdOrDestinataireIdOrderByCreeLeDesc(UUID expediteurId, UUID destinataireId);
}
