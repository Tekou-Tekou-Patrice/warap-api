package com.app.KwataJob;

import com.app.KwataJob.Entity.Wallet;
import com.app.KwataJob.Entity.WalletTransaction;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.WalletRepo;
import com.app.KwataJob.Repository.WalletTransactionRepo;
import com.app.KwataJob.Service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class SasPayWalletServiceTests {
    @Test
    void confirmsTheSameSasPayDepositOnlyOnce() {
        WalletRepo wallets = mock(WalletRepo.class);
        WalletTransactionRepo transactions = mock(WalletTransactionRepo.class);
        UUID walletId = UUID.randomUUID();

        Wallet wallet = new Wallet();
        wallet.setId(walletId);
        wallet.setSolde(new BigDecimal("1000"));

        WalletTransaction transaction = new WalletTransaction();
        transaction.setWallet(wallet);
        transaction.setType(WalletTransaction.Type.DEPOT);
        transaction.setMontant(new BigDecimal("500"));
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.EN_ATTENTE);
        transaction.setProvider("SASPAY");
        transaction.setReferenceExterne("warap-order");
        transaction.setExternalTransactionId("checkout-id");

        when(transactions.findByReferenceExterneForUpdate("warap-order"))
                .thenReturn(Optional.of(transaction));
        when(wallets.findByIdForUpdate(walletId)).thenReturn(Optional.of(wallet));
        when(wallets.save(wallet)).thenReturn(wallet);
        when(transactions.save(transaction)).thenReturn(transaction);

        WalletService service = new WalletService(
                wallets, transactions, mock(UserRepo.class), mock(PlatformSettingsRepo.class));
        service.confirmSasPayDeposit(
                "warap-order", "checkout-id", new BigDecimal("500"));
        service.confirmSasPayDeposit(
                "warap-order", "checkout-id", new BigDecimal("500"));

        assertEquals(new BigDecimal("1500"), wallet.getSolde());
        assertEquals(WalletTransaction.Statut.COMPLETEE, transaction.getStatut());
        verify(wallets, times(1)).findByIdForUpdate(walletId);
    }

    @Test
    void rejectsSasPayDepositAmountMismatchWithoutCreditingWallet() {
        WalletRepo wallets = mock(WalletRepo.class);
        WalletTransactionRepo transactions = mock(WalletTransactionRepo.class);
        Wallet wallet = new Wallet();
        wallet.setId(UUID.randomUUID());
        wallet.setSolde(new BigDecimal("1000"));

        WalletTransaction transaction = new WalletTransaction();
        transaction.setWallet(wallet);
        transaction.setType(WalletTransaction.Type.DEPOT);
        transaction.setMontant(new BigDecimal("500"));
        transaction.setStatut(WalletTransaction.Statut.EN_ATTENTE);
        transaction.setProvider("SASPAY");
        transaction.setReferenceExterne("warap-order");
        transaction.setExternalTransactionId("checkout-id");
        when(transactions.findByReferenceExterneForUpdate("warap-order"))
                .thenReturn(Optional.of(transaction));

        WalletService service = new WalletService(
                wallets, transactions, mock(UserRepo.class), mock(PlatformSettingsRepo.class));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.confirmSasPayDeposit(
                        "warap-order", "checkout-id", new BigDecimal("499")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals(new BigDecimal("1000"), wallet.getSolde());
        verify(wallets, never()).save(any());
    }
}
