package com.app.KwataJob;

import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.EntrepriseEvenement;
import com.app.KwataJob.Entity.EvenementInscription;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Entity.Wallet;
import com.app.KwataJob.Repository.EntrepriseEvenementRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.EvenementInscriptionRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.EntrepriseAmbassadeurService;
import com.app.KwataJob.Service.EntrepriseEvenementService;
import com.app.KwataJob.Service.CommissionAmbassadeurService;
import com.app.KwataJob.Service.AppNotificationService;
import com.app.KwataJob.Service.WalletService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EntrepriseEvenementServiceTests {
    private final EntrepriseEvenementRepo eventRepo = mock(EntrepriseEvenementRepo.class);
    private final EvenementInscriptionRepo registrationRepo =
            mock(EvenementInscriptionRepo.class);
    private final EntrepriseRepo companyRepo = mock(EntrepriseRepo.class);
    private final ProfilRepo profileRepo = mock(ProfilRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final EntrepriseAmbassadeurService ambassadorService =
            mock(EntrepriseAmbassadeurService.class);
    private final WalletService walletService = mock(WalletService.class);
    private final CommissionAmbassadeurService commissionService =
            mock(CommissionAmbassadeurService.class);
    private final AppNotificationService notificationService =
            mock(AppNotificationService.class);
    private final EntrepriseEvenementService service = new EntrepriseEvenementService(
            eventRepo,
            registrationRepo,
            companyRepo,
            profileRepo,
            userRepo,
            ambassadorService,
            walletService,
            commissionService,
            notificationService);

    @Test
    void promoQuoteAppliesCompanyDiscountAndAmbassadorCommission() {
        UUID companyId = UUID.randomUUID();
        EntrepriseEvenement event = event(companyId, new BigDecimal("100.00"));
        EntrepriseAmbassadeur association = association();
        when(eventRepo.findById(event.getId())).thenReturn(Optional.of(event));
        when(ambassadorService.requireActiveCode(companyId, " kwabcd1234 "))
                .thenReturn(association);

        EntrepriseEvenementService.PriceQuote quote =
                service.quote(event.getId(), " kwabcd1234 ");

        assertEquals(new BigDecimal("10.00"), quote.reduction());
        assertEquals(new BigDecimal("90.00"), quote.montantAPayer());
        assertEquals(new BigDecimal("18.00"), quote.commissionAmbassadeur());
    }

    @Test
    void paidRegistrationTransfersDiscountedAmountAndPaysAmbassador() {
        UUID companyId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID ambassadorId = UUID.randomUUID();
        EntrepriseEvenement event = event(companyId, new BigDecimal("100.00"));
        EntrepriseAmbassadeur association = association();
        association.setAmbassadeur(user(ambassadorId));
        Wallet ambassadorWallet = new Wallet();
        when(eventRepo.findByIdForUpdate(event.getId())).thenReturn(Optional.of(event));
        when(registrationRepo.existsByEvenementIdAndParticipantId(event.getId(), participantId))
                .thenReturn(false);
        when(registrationRepo.countByEvenementId(event.getId())).thenReturn(0L);
        when(ambassadorService.requireActiveCode(companyId, "KWABCD1234"))
                .thenReturn(association);
        when(userRepo.findById(participantId)).thenReturn(Optional.of(user(participantId)));
        when(walletService.getOrCreate(ambassadorId)).thenReturn(ambassadorWallet);
        when(registrationRepo.save(any())).thenAnswer(invocation -> {
            EvenementInscription registration = invocation.getArgument(0);
            registration.setId(UUID.randomUUID());
            return registration;
        });

        EntrepriseEvenementService.RegistrationView registration = service.register(
                event.getId(),
                participantId,
                new EntrepriseEvenementService.RegistrationRequest(
                        "Amina", "699000000", null, "KWABCD1234", new BigDecimal("90.00")));

        assertEquals(new BigDecimal("90.00"), registration.montantPaye());
        assertEquals("KWABCD1234", registration.codePromo());
        verify(walletService).transfer(
                participantId, companyId, new BigDecimal("90.00"), "Inscription à Formation sécurité");
        verify(walletService).charge(
                companyId, new BigDecimal("18.00"),
                "Commission ambassadeur pour Formation sécurité");
        verify(walletService).creditExisting(
                ambassadorWallet, new BigDecimal("18.00"), "Commission ambassadeur: KWABCD1234");
        verify(commissionService).record(
                association,
                "FORMATION",
                registration.id(),
                "Formation sécurité",
                "KWABCD1234",
                new BigDecimal("18.00"));
    }

    @Test
    void registrationRejectsChangedPriceBeforeChargingWallet() {
        UUID companyId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        EntrepriseEvenement event = event(companyId, new BigDecimal("100.00"));
        when(eventRepo.findByIdForUpdate(event.getId())).thenReturn(Optional.of(event));
        when(registrationRepo.existsByEvenementIdAndParticipantId(event.getId(), participantId))
                .thenReturn(false);
        when(registrationRepo.countByEvenementId(event.getId())).thenReturn(0L);
        when(userRepo.findById(participantId)).thenReturn(Optional.of(user(participantId)));

        var error = assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.register(
                        event.getId(),
                        participantId,
                        new EntrepriseEvenementService.RegistrationRequest(
                                "Amina", "699000000", null, null, new BigDecimal("90.00"))));

        assertEquals(409, error.getStatusCode().value());
        verifyNoInteractions(walletService);
        verify(registrationRepo, never()).save(any());
    }

    private EntrepriseEvenement event(UUID companyId, BigDecimal price) {
        EntrepriseEvenement event = new EntrepriseEvenement();
        event.setId(UUID.randomUUID());
        event.setEntrepriseUser(user(companyId));
        event.setType(EntrepriseEvenement.Type.FORMATION);
        event.setTitre("Formation sécurité");
        event.setDescription("Formation pratique");
        event.setDateDebut(LocalDateTime.now().plusDays(3));
        event.setMode(EntrepriseEvenement.Mode.PRESENTIEL);
        event.setPrix(price);
        event.setStatut(EntrepriseEvenement.Statut.OUVERT);
        return event;
    }

    private EntrepriseAmbassadeur association() {
        EntrepriseAmbassadeur association = new EntrepriseAmbassadeur();
        association.setDiscountPercent(new BigDecimal("10.00"));
        association.setCommissionPercent(new BigDecimal("20.00"));
        return association;
    }

    private User user(UUID id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}
