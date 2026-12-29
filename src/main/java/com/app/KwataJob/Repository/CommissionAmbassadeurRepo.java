package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.CommissionAmbassadeur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CommissionAmbassadeurRepo extends JpaRepository<CommissionAmbassadeur, UUID> {
    List<CommissionAmbassadeur> findByAssociationIdOrderByCreeLeDesc(UUID associationId);
}
