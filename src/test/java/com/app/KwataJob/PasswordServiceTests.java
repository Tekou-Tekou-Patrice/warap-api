package com.app.KwataJob;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Controller.SubscriptionController;
import com.app.KwataJob.Controller.WalletController;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.SubscriptionRequestRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.NotchPayService;
import com.app.KwataJob.Service.PawaPayService;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.SasPayService;
import com.app.KwataJob.Service.SubscriptionService;
import com.app.KwataJob.Service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordServiceTests {
    private final UserRepo userRepo = mock(UserRepo.class);
    private final PasswordService passwordService = new PasswordService(userRepo);

    @Test
    void verifiesHashedPasswordsAndRejectsIncorrectPasswords() {
        User user = new User();
        user.setMotDePasseHash(passwordService.encode("Compte-secret-123"));

        assertTrue(passwordService.matchesAndUpgrade(user, "Compte-secret-123"));
        assertFalse(passwordService.matchesAndUpgrade(user, "mauvais-mot-de-passe"));
    }

    @Test
    void upgradesLegacyPasswordAfterSuccessfulWalletVerification() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setMotDePasseHash("ancien-mot-de-passe");
        when(userRepo.findById(userId)).thenReturn(Optional.of(user));

        passwordService.verifyWalletPassword(userId, "ancien-mot-de-passe");

        assertTrue(user.getMotDePasseHash().startsWith("pbkdf2$"));
        verify(userRepo).save(user);
    }

    @Test
    void rejectsWalletAccessWhenPasswordIsMissingOrIncorrect() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setMotDePasseHash(passwordService.encode("Compte-secret-123"));
        when(userRepo.findById(userId)).thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordService.verifyWalletPassword(userId, null));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(userRepo, never()).save(user);
    }

    @Test
    void walletBalanceEndpointChecksPasswordBeforeLoadingBalance() {
        UUID userId = UUID.randomUUID();
        WalletService walletService = mock(WalletService.class);
        PasswordService passwordVerifier = mock(PasswordService.class);
        WalletController controller = new WalletController(
                walletService,
                passwordVerifier,
                userRepo,
                mock(ProfilRepo.class),
                mock(NotchPayService.class),
                mock(SasPayService.class),
                mock(PawaPayService.class),
                null);
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .when(passwordVerifier).verifyWalletPassword(userId, null);

        assertThrows(ResponseStatusException.class, () -> controller.get(userId, null));
        verify(walletService, never()).getOrCreate(userId);
    }

    @Test
    void walletPaymentEndpointChecksPasswordBeforeTransferringFunds() {
        UUID userId = UUID.randomUUID();
        WalletService walletService = mock(WalletService.class);
        PasswordService passwordVerifier = mock(PasswordService.class);
        WalletController controller = new WalletController(
                walletService,
                passwordVerifier,
                userRepo,
                mock(ProfilRepo.class),
                mock(NotchPayService.class),
                mock(SasPayService.class),
                mock(PawaPayService.class),
                null);
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .when(passwordVerifier).verifyWalletPassword(userId, null);

        assertThrows(
                ResponseStatusException.class,
                () -> controller.payment(userId, null, new WalletController.PaymentRequest(
                        UUID.randomUUID(), java.math.BigDecimal.TEN, "Achat")));
        verify(walletService, never()).transfer(
                any(UUID.class), any(UUID.class), any(java.math.BigDecimal.class), anyString());
    }

    @Test
    void recipientPhoneLookupChecksWalletPasswordBeforeResolvingAccount() {
        UUID senderId = UUID.randomUUID();
        PasswordService passwordVerifier = mock(PasswordService.class);
        UserRepo recipients = mock(UserRepo.class);
        WalletController controller = new WalletController(
                mock(WalletService.class),
                passwordVerifier,
                recipients,
                mock(ProfilRepo.class),
                mock(NotchPayService.class),
                mock(SasPayService.class),
                mock(PawaPayService.class),
                null);
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .when(passwordVerifier).verifyWalletPassword(senderId, null);

        assertThrows(
                ResponseStatusException.class,
                () -> controller.lookupRecipient(senderId, "699000000", null));
        verifyNoInteractions(recipients);
    }

    @Test
    void subscriptionPurchaseChecksPasswordBeforeCreatingSubscription() {
        UUID userId = UUID.randomUUID();
        PasswordService passwordVerifier = mock(PasswordService.class);
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED))
                .when(passwordVerifier).verifyWalletPassword(userId, null);
        SubscriptionService subscriptionService = mock(SubscriptionService.class);
        SubscriptionController controller = new SubscriptionController(
                mock(SubscriptionRequestRepo.class),
                userRepo,
                subscriptionService,
                mock(PlatformSettingsRepo.class),
                mock(EntrepriseRepo.class),
                passwordVerifier);

        assertThrows(
                ResponseStatusException.class,
                () -> controller.request(userId, null, new SubscriptionController.SubscriptionRequestBody(
                        com.app.KwataJob.Entity.SubscriptionRequest.SubscriptionType.MENSUEL,
                        java.math.BigDecimal.TEN)));
        verifyNoInteractions(subscriptionService);
    }
}
