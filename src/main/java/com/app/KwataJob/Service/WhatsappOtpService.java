package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Entity.WhatsappOtpChallenge;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.WhatsappOtpChallengeRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class WhatsappOtpService {
    private static final int OTP_TTL_MINUTES = 5;
    private static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final int MAX_SENDS_PER_HOUR = 5;
    private static final int MAX_VERIFY_ATTEMPTS = 5;

    private final WhatsappOtpChallengeRepo challengeRepo;
    private final UserRepo userRepo;
    private final PasswordService passwordService;
    private final PromoCodeService promoCodeService;
    private final WalletService walletService;
    private final EvolutionApiClient evolutionApiClient;
    private final SecureRandom random = new SecureRandom();

    @Value("${kwatajob.whatsapp-otp.enabled:false}")
    private boolean enabled;

    @Value("${kwatajob.whatsapp-otp.hash-secret:}")
    private String hashSecret;

    public WhatsappOtpService(
            WhatsappOtpChallengeRepo challengeRepo,
            UserRepo userRepo,
            PasswordService passwordService,
            PromoCodeService promoCodeService,
            WalletService walletService,
            EvolutionApiClient evolutionApiClient) {
        this.challengeRepo = challengeRepo;
        this.userRepo = userRepo;
        this.passwordService = passwordService;
        this.promoCodeService = promoCodeService;
        this.walletService = walletService;
        this.evolutionApiClient = evolutionApiClient;
    }

    @Transactional
    public void requestRegistrationCode(String telephone) {
        requireEnabled();
        if (userRepo.existsByTelephone(telephone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro est déjà utilisé.");
        }
        issueCode(telephone, WhatsappOtpChallenge.Purpose.REGISTRATION);
    }

    @Transactional
    public void requestPasswordResetCode(String telephone) {
        requireEnabled();
        if (userRepo.existsByTelephone(telephone)) {
            issueCode(telephone, WhatsappOtpChallenge.Purpose.PASSWORD_RESET);
        }
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public User verifyRegistration(String telephone, String code, String password) {
        requireEnabled();
        consumeCode(telephone, code, WhatsappOtpChallenge.Purpose.REGISTRATION);
        if (userRepo.existsByTelephone(telephone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce numéro est déjà utilisé.");
        }

        User user = new User();
        user.setTelephone(telephone);
        user.setMotDePasseHash(passwordService.encode(password));
        user.setRole(User.Role.USER);
        user.setPromoCode(promoCodeService.generateUniqueCode());
        user.setTelephoneVerifie(true);
        User saved = userRepo.save(user);
        walletService.createForUser(saved);
        return saved;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public void resetPassword(String telephone, String code, String newPassword) {
        requireEnabled();
        consumeCode(telephone, code, WhatsappOtpChallenge.Purpose.PASSWORD_RESET);
        User user = userRepo.findByTelephone(telephone)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Le code est invalide ou expiré."));
        user.setMotDePasseHash(passwordService.encode(newPassword));
        userRepo.save(user);
    }

    @Scheduled(cron = "0 17 * * * *")
    @Transactional
    public void removeExpiredChallenges() {
        challengeRepo.deleteByExpiresAtBefore(LocalDateTime.now());
    }

    private void issueCode(String telephone, WhatsappOtpChallenge.Purpose purpose) {
        LocalDateTime now = LocalDateTime.now();
        WhatsappOtpChallenge challenge = challengeRepo
                .findByTelephoneAndPurpose(telephone, purpose)
                .orElseGet(() -> {
                    WhatsappOtpChallenge created = new WhatsappOtpChallenge();
                    created.setTelephone(telephone);
                    created.setPurpose(purpose);
                    created.setWindowStartedAt(now);
                    return created;
                });

        if (challenge.getLastSentAt() != null
                && challenge.getLastSentAt().plusSeconds(RESEND_COOLDOWN_SECONDS).isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Attendez une minute avant de redemander un code.");
        }
        if (challenge.getWindowStartedAt().plusHours(1).isBefore(now)) {
            challenge.setWindowStartedAt(now);
            challenge.setSendCount(0);
        }
        if (challenge.getSendCount() >= MAX_SENDS_PER_HOUR) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS, "Trop de codes demandés. Réessayez dans une heure.");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        challenge.setCodeHash(hashCode(telephone, purpose, code));
        challenge.setLastSentAt(now);
        challenge.setExpiresAt(now.plusMinutes(OTP_TTL_MINUTES));
        challenge.setSendCount(challenge.getSendCount() + 1);
        challenge.setFailedAttempts(0);

        String message = purpose == WhatsappOtpChallenge.Purpose.REGISTRATION
                ? "Votre code WARAP pour vérifier votre numéro est " + code
                    + ". Il expire dans 5 minutes. Ne le partagez avec personne."
                : "Votre code WARAP pour réinitialiser votre mot de passe est " + code
                    + ". Il expire dans 5 minutes. Ne le partagez avec personne.";
        evolutionApiClient.sendText(telephone, message);
        challengeRepo.save(challenge);
    }

    private void consumeCode(
            String telephone, String code, WhatsappOtpChallenge.Purpose purpose) {
        WhatsappOtpChallenge challenge = challengeRepo
                .findByTelephoneAndPurpose(telephone, purpose)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Le code est invalide ou expiré."));
        LocalDateTime now = LocalDateTime.now();
        if (!challenge.getExpiresAt().isAfter(now)
                || challenge.getFailedAttempts() >= MAX_VERIFY_ATTEMPTS) {
            challengeRepo.delete(challenge);
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le code est invalide ou expiré. Demandez-en un nouveau.");
        }

        byte[] expected = challenge.getCodeHash().getBytes(StandardCharsets.US_ASCII);
        byte[] actual = hashCode(telephone, purpose, code).getBytes(StandardCharsets.US_ASCII);
        if (!MessageDigest.isEqual(expected, actual)) {
            challenge.setFailedAttempts(challenge.getFailedAttempts() + 1);
            challengeRepo.save(challenge);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le code saisi est incorrect.");
        }
        challengeRepo.delete(challenge);
    }

    private void requireEnabled() {
        if (!enabled || hashSecret == null || hashSecret.length() < 32) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "La vérification WhatsApp n’est pas configurée.");
        }
    }

    private String hashCode(
            String telephone, WhatsappOtpChallenge.Purpose purpose, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(hashSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(
                    (purpose.name() + ":" + telephone + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 n’est pas disponible", exception);
        }
    }
}
