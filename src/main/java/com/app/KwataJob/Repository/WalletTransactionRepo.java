package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.WalletTransaction;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletTransactionRepo extends JpaRepository<WalletTransaction, UUID> {
    List<WalletTransaction> findTop50ByWalletIdOrderByCreeLeDesc(UUID walletId);
    List<WalletTransaction> findTop50ByProviderAndTypeAndStatutAndExternalTransactionIdIsNotNullOrderByCreeLeAsc(
            String provider,
            WalletTransaction.Type type,
            WalletTransaction.Statut statut);
    Optional<WalletTransaction> findByReferenceExterne(String referenceExterne);
    Optional<WalletTransaction> findByExternalTransactionId(String externalTransactionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from WalletTransaction t where t.referenceExterne = :reference")
    Optional<WalletTransaction> findByReferenceExterneForUpdate(@Param("reference") String reference);
    List<WalletTransaction> findByWalletIdAndTypeAndStatut(
            UUID walletId,
            WalletTransaction.Type type,
            WalletTransaction.Statut statut);
    boolean existsByWalletIdAndTypeAndStatut(
            UUID walletId,
            WalletTransaction.Type type,
            WalletTransaction.Statut statut
    );
}
