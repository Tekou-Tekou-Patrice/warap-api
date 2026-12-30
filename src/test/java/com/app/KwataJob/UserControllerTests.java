package com.app.KwataJob;

import com.app.KwataJob.Controller.UserController;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.PromoCodeService;
import com.app.KwataJob.Service.WhatsappOtpService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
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
    private final WhatsappOtpService whatsappOtpService = mock(WhatsappOtpService.class);
    private final PromoCodeService promoCodeService = mock(PromoCodeService.class);
    private final UserController controller = new UserController(
            userRepo,
            profilRepo,
            passwordService,
            whatsappOtpService,
            promoCodeService);

    @Test
    void registrationStartsByRequestingWhatsAppCodeForNormalizedPhone() {
        var response = controller.requestRegistrationCode(
                new UserController.PhoneRequest("+237 690 00 00 00"));

        assertEquals("Un code de vérification a été envoyé par WhatsApp.", response.message());
        verify(whatsappOtpService).requestRegistrationCode("690000000");
    }

    @Test
    void legacyDirectRegistrationEndpointIsDisabled() {
        ResponseStatusException exception =
                org.junit.jupiter.api.Assertions.assertThrows(
                        ResponseStatusException.class, controller::register);

        assertEquals(HttpStatus.GONE, exception.getStatusCode());
        verifyNoInteractions(whatsappOtpService);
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
