package com.app.KwataJob.Repository;

import com.app.KwataJob.Entity.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WalletTransactionRepo extends JpaRepository<WalletTransaction, UUID> {
    List<WalletTransaction> findTop50ByWalletIdOrderByCreeLeDesc(UUID walletId);
    boolean existsByWalletIdAndTypeAndStatut(
            UUID walletId,
            WalletTransaction.Type type,
            WalletTransaction.Statut statut
    );
}
