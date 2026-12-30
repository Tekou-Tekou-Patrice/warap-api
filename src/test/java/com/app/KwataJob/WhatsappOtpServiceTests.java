package com.app.KwataJob;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Entity.WhatsappOtpChallenge;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.WhatsappOtpChallengeRepo;
import com.app.KwataJob.Service.EvolutionApiClient;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.PromoCodeService;
import com.app.KwataJob.Service.WalletService;
import com.app.KwataJob.Service.WhatsappOtpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class WhatsappOtpServiceTests {
    private static final String PHONE = "690000000";
    private static final Pattern CODE_IN_MESSAGE = Pattern.compile("\\b(\\d{6})\\b");

    private final WhatsappOtpChallengeRepo challengeRepo = mock(WhatsappOtpChallengeRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final PasswordService passwordService = mock(PasswordService.class);
    private final PromoCodeService promoCodeService = mock(PromoCodeService.class);
    private final WalletService walletService = mock(WalletService.class);
    private final EvolutionApiClient evolutionApiClient = mock(EvolutionApiClient.class);
    private final WhatsappOtpService service = new WhatsappOtpService(
            challengeRepo,
            userRepo,
            passwordService,
            promoCodeService,
            walletService,
            evolutionApiClient);

    @BeforeEach
    void enableOtp() {
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(
                service, "hashSecret", "test-secret-with-more-than-thirty-two-characters");
    }

    @Test
    void registrationCodeIsHashedAndCreatesVerifiedAccountWhenAccepted() {
        when(userRepo.existsByTelephone(PHONE)).thenReturn(false);
        when(challengeRepo.findByTelephoneAndPurpose(
                PHONE, WhatsappOtpChallenge.Purpose.REGISTRATION))
                .thenReturn(Optional.empty());
        when(passwordService.encode("password123")).thenReturn("encoded-password");
        when(promoCodeService.generateUniqueCode()).thenReturn("KWTEST1234");
        when(userRepo.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.requestRegistrationCode(PHONE);

        var message = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(evolutionApiClient).sendText(eq(PHONE), message.capture());
        Matcher matcher = CODE_IN_MESSAGE.matcher(message.getValue());
        assertTrue(matcher.find());
        String code = matcher.group(1);

        var savedChallenge = org.mockito.ArgumentCaptor.forClass(WhatsappOtpChallenge.class);
        verify(challengeRepo).save(savedChallenge.capture());
        assertNotEquals(code, savedChallenge.getValue().getCodeHash());

        when(challengeRepo.findByTelephoneAndPurpose(
                PHONE, WhatsappOtpChallenge.Purpose.REGISTRATION))
                .thenReturn(Optional.of(savedChallenge.getValue()));

        User user = service.verifyRegistration(PHONE, code, "password123");

        assertEquals(PHONE, user.getTelephone());
        assertEquals("encoded-password", user.getMotDePasseHash());
        assertTrue(user.isTelephoneVerifie());
        verify(challengeRepo).delete(savedChallenge.getValue());
        verify(walletService).createForUser(user);
    }

    @Test
    void invalidCodeIncrementsFailedAttempts() {
        when(userRepo.existsByTelephone(PHONE)).thenReturn(false);
        when(challengeRepo.findByTelephoneAndPurpose(
                PHONE, WhatsappOtpChallenge.Purpose.REGISTRATION))
                .thenReturn(Optional.empty());

        service.requestRegistrationCode(PHONE);

        var message = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(evolutionApiClient).sendText(eq(PHONE), message.capture());
        Matcher matcher = CODE_IN_MESSAGE.matcher(message.getValue());
        assertTrue(matcher.find());
        String invalidCode = matcher.group(1).equals("000000") ? "000001" : "000000";

        var savedChallenge = org.mockito.ArgumentCaptor.forClass(WhatsappOtpChallenge.class);
        verify(challengeRepo).save(savedChallenge.capture());
        when(challengeRepo.findByTelephoneAndPurpose(
                PHONE, WhatsappOtpChallenge.Purpose.REGISTRATION))
                .thenReturn(Optional.of(savedChallenge.getValue()));

        assertThrows(
                ResponseStatusException.class,
                () -> service.verifyRegistration(PHONE, invalidCode, "password123"));

        assertEquals(1, savedChallenge.getValue().getFailedAttempts());
        verify(challengeRepo, times(2)).save(savedChallenge.getValue());
        verifyNoInteractions(walletService);
    }
}
