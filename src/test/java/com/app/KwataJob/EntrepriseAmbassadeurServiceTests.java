package com.app.KwataJob;

import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.EntrepriseAmbassadeurRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.EntrepriseAmbassadeurService;
import com.app.KwataJob.Service.AppNotificationService;
import com.app.KwataJob.Service.PromoCodeService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EntrepriseAmbassadeurServiceTests {
    private final EntrepriseAmbassadeurRepo associationRepo =
            mock(EntrepriseAmbassadeurRepo.class);
    private final EntrepriseRepo entrepriseRepo = mock(EntrepriseRepo.class);
    private final ProfilRepo profilRepo = mock(ProfilRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final PromoCodeService promoCodeService = mock(PromoCodeService.class);
    private final AppNotificationService notificationService =
            mock(AppNotificationService.class);
    private final EntrepriseAmbassadeurService service =
            new EntrepriseAmbassadeurService(
                    associationRepo, entrepriseRepo, profilRepo, userRepo, promoCodeService,
                    notificationService);

    @Test
    void sendsAnInvitationWithCompanySelectedPercentages() {
        UUID companyUserId = UUID.randomUUID();
        UUID ambassadorId = UUID.randomUUID();
        User ambassador = user(ambassadorId, "699000000");
        ambassador.setPromoCode("KWABC2345");
        Profil companyProfile = profile(Profil.TypeProfil.ENTREPRISE, "Société");
        Profil ambassadorProfile = profile(Profil.TypeProfil.PARTICULIER, "Amina");
        Entreprise company = new Entreprise();
        company.setUserId(companyUserId);
        when(profilRepo.findByUserId(companyUserId)).thenReturn(Optional.of(companyProfile));
        when(entrepriseRepo.findByUserId(companyUserId)).thenReturn(Optional.of(company));
        when(userRepo.findByTelephone("699000000")).thenReturn(Optional.of(ambassador));
        when(profilRepo.findByUserId(ambassadorId)).thenReturn(Optional.of(ambassadorProfile));
        when(associationRepo.findByEntrepriseUserIdAndAmbassadeurId(companyUserId, ambassadorId))
                .thenReturn(Optional.empty());
        when(userRepo.getReferenceById(companyUserId)).thenReturn(user(companyUserId, "Entreprise"));
        when(associationRepo.save(any(EntrepriseAmbassadeur.class)))
                .thenAnswer(invocation -> {
                    EntrepriseAmbassadeur association = invocation.getArgument(0);
                    association.setId(UUID.randomUUID());
                    return association;
                });

        EntrepriseAmbassadeurService.CompanyAmbassadorView invitation = service.invite(
                companyUserId,
                "699000000",
                new BigDecimal("15"),
                new BigDecimal("5"));

        assertEquals("EN_ATTENTE", invitation.statut());
        assertEquals(new BigDecimal("15.00"), invitation.commissionPercent());
        assertEquals(new BigDecimal("5.00"), invitation.discountPercent());
        assertNull(invitation.codePromo());
    }

    @Test
    void onlyTheInvitedMemberCanAcceptAnInvitation() {
        UUID memberId = UUID.randomUUID();
        User member = user(memberId, "699000000");
        UUID otherId = UUID.randomUUID();
        EntrepriseAmbassadeur association = new EntrepriseAmbassadeur();
        association.setAmbassadeur(member);
        when(userRepo.findById(otherId)).thenReturn(Optional.of(user(otherId, "699111111")));
        when(associationRepo.findById(any())).thenReturn(Optional.of(association));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.respond(UUID.randomUUID(), otherId, true));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
        verify(associationRepo, never()).save(any());
    }

    @Test
    void usesCompanyProfileNameWhenCompanyNameIsAnIdentifier() {
        UUID ambassadorId = UUID.randomUUID();
        UUID companyUserId = UUID.randomUUID();
        User ambassador = user(ambassadorId, "699000000");
        User companyUser = user(companyUserId, "677000000");
        EntrepriseAmbassadeur association = new EntrepriseAmbassadeur();
        association.setAmbassadeur(ambassador);
        association.setEntrepriseUser(companyUser);
        association.setStatut(EntrepriseAmbassadeur.Statut.EN_ATTENTE);
        association.setCommissionPercent(new BigDecimal("15.00"));
        association.setDiscountPercent(new BigDecimal("5.00"));
        Entreprise company = new Entreprise();
        company.setNom(companyUserId.toString());
        Profil companyProfile = profile(Profil.TypeProfil.ENTREPRISE, "Entreprise Exemple");

        when(userRepo.findById(ambassadorId)).thenReturn(Optional.of(ambassador));
        when(associationRepo.findByAmbassadeurIdAndStatutInOrderByModifieLeDesc(
                eq(ambassadorId), anyList())).thenReturn(java.util.List.of(association));
        when(entrepriseRepo.findByUserId(companyUserId)).thenReturn(Optional.of(company));
        when(profilRepo.findByUserId(companyUserId)).thenReturn(Optional.of(companyProfile));

        var invitations = service.userInvitations(ambassadorId);

        assertEquals(1, invitations.size());
        assertEquals("Entreprise Exemple", invitations.get(0).entreprise());
    }

    private User user(UUID id, String telephone) {
        User user = new User();
        user.setId(id);
        user.setTelephone(telephone);
        return user;
    }

    private Profil profile(Profil.TypeProfil type, String name) {
        Profil profile = new Profil();
        profile.setType(type);
        profile.setNom(name);
        return profile;
    }
}
