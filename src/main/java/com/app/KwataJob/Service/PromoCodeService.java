package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class PromoCodeService {
    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int RANDOM_LENGTH = 8;
    private static final int MAX_ATTEMPTS = 100;

    private final UserRepo userRepo;
    private final SecureRandom random = new SecureRandom();

    public String generateUniqueCode() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            StringBuilder code = new StringBuilder("KW");
            for (int index = 0; index < RANDOM_LENGTH; index++) {
                code.append(ALPHABET[random.nextInt(ALPHABET.length)]);
            }
            String candidate = code.toString();
            if (!userRepo.existsByPromoCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "Impossible de générer un code promo unique après plusieurs tentatives.");
    }

    public void backfillExistingUsers() {
        userRepo.findByRoleAndPromoCodeIsNull(User.Role.USER).forEach(user -> {
            user.setPromoCode(generateUniqueCode());
            userRepo.save(user);
        });
    }
}
