package com.app.KwataJob;

import com.app.KwataJob.Controller.UserController;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.PromoCodeService;
import com.app.KwataJob.Service.WalletService;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

class UserControllerTests {
    private final UserRepo userRepo = mock(UserRepo.class);
    private final ProfilRepo profilRepo = mock(ProfilRepo.class);
    private final PasswordService passwordService = mock(PasswordService.class);
    private final PromoCodeService promoCodeService = mock(PromoCodeService.class);
    private final UserController controller = new UserController(
            userRepo,
            profilRepo,
            passwordService,
            mock(WalletService.class),
            promoCodeService);

    @Test
    void registersInternationalPhoneWhileKeepingCameroonStorageCompatible() {
        when(userRepo.existsByTelephone(anyString())).thenReturn(false);
        when(passwordService.encode(anyString())).thenReturn("encoded");
        when(promoCodeService.generateUniqueCode()).thenReturn("KWABC1234");
        when(userRepo.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.register(new UserController.RegisterRequest(
                "+225 07 00 00 00 00", "password"));

        assertEquals("+2250700000000", ((User) response.getBody()).getTelephone());
        verify(userRepo).existsByTelephone("+2250700000000");
    }

    @Test
    void keepsCameroonNumbersInTheirExistingNationalFormat() {
        when(userRepo.existsByTelephone(anyString())).thenReturn(false);
        when(passwordService.encode(anyString())).thenReturn("encoded");
        when(promoCodeService.generateUniqueCode()).thenReturn("KWABC1234");
        when(userRepo.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.register(new UserController.RegisterRequest(
                "+237 690 00 00 00", "password"));

        assertEquals("690000000", ((User) response.getBody()).getTelephone());
        verify(userRepo).existsByTelephone("690000000");
    }

    @Test
    void returnsAnExistingPromoCodeWithoutChangingIt() {
        UUID userId = UUID.randomUUID();
        User user = user("KWABC1234");
        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
        when(profilRepo.findByUserId(userId)).thenReturn(Optional.empty());

        var response = controller.getPromoCode(userId);

        assertEquals("KWABC1234", response.getBody().codePromo());
        verify(userRepo, never()).save(any());
        verifyNoInteractions(promoCodeService);
    }

    @Test
    void createsAndPersistsPromoCodeWhenLegacyUserDoesNotHaveOne() {
        UUID userId = UUID.randomUUID();
        User user = user(null);
        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
        when(profilRepo.findByUserId(userId)).thenReturn(Optional.empty());
        when(promoCodeService.generateUniqueCode()).thenReturn("KWXYZ2345");

        var response = controller.getPromoCode(userId);

        assertEquals("KWXYZ2345", response.getBody().codePromo());
        assertEquals("KWXYZ2345", user.getPromoCode());
        verify(userRepo).save(user);
    }

    @Test
    void hidesPromoCodeForEnterpriseAccounts() {
        UUID userId = UUID.randomUUID();
        User user = user("KWABC1234");
        Profil profile = new Profil();
        profile.setType(Profil.TypeProfil.ENTREPRISE);
        when(userRepo.findById(userId)).thenReturn(Optional.of(user));
        when(profilRepo.findByUserId(userId)).thenReturn(Optional.of(profile));

        var response = controller.getPromoCode(userId);

        assertNull(response.getBody().codePromo());
        verifyNoInteractions(promoCodeService);
    }

    @Test
    void returnsNotFoundForUnknownAccount() {
        UUID userId = UUID.randomUUID();
        when(userRepo.findById(userId)).thenReturn(Optional.empty());

        var response = controller.getPromoCode(userId);

        assertFalse(response.hasBody());
        verifyNoInteractions(promoCodeService);
    }

    private User user(String promoCode) {
        User user = new User();
        user.setPromoCode(promoCode);
        return user;
    }
}
