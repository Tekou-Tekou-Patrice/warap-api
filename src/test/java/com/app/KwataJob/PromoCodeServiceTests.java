package com.app.KwataJob;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.PromoCodeService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PromoCodeServiceTests {
    private final UserRepo userRepo = mock(UserRepo.class);
    private final PromoCodeService promoCodeService = new PromoCodeService(userRepo);

    @Test
    void generatesUniqueHumanReadablePromoCodes() {
        when(userRepo.existsByPromoCode(anyString())).thenReturn(true, false);

        String code = promoCodeService.generateUniqueCode();

        assertTrue(code.matches("KW[A-HJ-NP-Z2-9]{8}"));
        verify(userRepo, times(2)).existsByPromoCode(anyString());
    }

    @Test
    void backfillsExistingNonAdminUsersWithoutChangingExistingCodes() {
        User user = new User();
        when(userRepo.findByRoleAndPromoCodeIsNull(User.Role.USER))
                .thenReturn(List.of(user));
        when(userRepo.existsByPromoCode(anyString())).thenReturn(false);

        promoCodeService.backfillExistingUsers();

        assertNotNull(user.getPromoCode());
        verify(userRepo).save(user);
    }
}
