package com.app.KwataJob;

import com.app.KwataJob.Entity.*;
import com.app.KwataJob.Controller.EntrepriseController;
import com.app.KwataJob.Controller.EntrepriseRecruitmentController;
import com.app.KwataJob.Repository.*;
import com.app.KwataJob.Service.EntrepriseRecruitmentService;
import com.app.KwataJob.Service.SubscriptionService;
import com.app.KwataJob.Service.PasswordService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EntrepriseRecruitmentServiceTests {
    private final EntrepriseRepo entrepriseRepo = mock(EntrepriseRepo.class);
    private final CandidatureRepo candidatureRepo = mock(CandidatureRepo.class);
    private final AnnounceRepo announceRepo = mock(AnnounceRepo.class);
    private final RecruitmentInterviewRepo interviewRepo = mock(RecruitmentInterviewRepo.class);
    private final TalentBookmarkRepo talentBookmarkRepo = mock(TalentBookmarkRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final SubscriptionService subscriptionService = mock(SubscriptionService.class);
    private final EntrepriseRecruitmentService service = new EntrepriseRecruitmentService(
            entrepriseRepo, candidatureRepo, announceRepo, interviewRepo,
            talentBookmarkRepo, userRepo, subscriptionService);

    @Test
    void premiumCompanyFeaturesRequireAnActiveSubscription() {
        UUID userId = UUID.randomUUID();
        Entreprise company = new Entreprise();
        company.setId(UUID.randomUUID());
        company.setUserId(userId);
        when(entrepriseRepo.findByUserId(userId)).thenReturn(Optional.of(company));
        when(subscriptionService.hasActiveSubscription(userId)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> service.dashboard(userId));

        assertEquals(HttpStatus.PAYMENT_REQUIRED, exception.getStatusCode());
        verifyNoInteractions(candidatureRepo, announceRepo, interviewRepo, talentBookmarkRepo);
    }

    @Test
    void companyCanAdvanceOnlyItsOwnApplication() {
        UUID userId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        Entreprise company = new Entreprise();
        company.setId(UUID.randomUUID());
        company.setUserId(userId);
        User talent = new User();
        talent.setId(UUID.randomUUID());
        Candidature application = new Candidature();
        application.setId(applicationId);
        application.setTravailleur(talent);
        application.setEtapeRecrutement(Candidature.EtapeRecrutement.NOUVELLE);
        when(entrepriseRepo.findByUserId(userId)).thenReturn(Optional.of(company));
        when(subscriptionService.hasActiveSubscription(userId)).thenReturn(true);
        when(candidatureRepo.findCompanyCandidature(applicationId, userId))
                .thenReturn(Optional.of(application));
        when(candidatureRepo.save(application)).thenReturn(application);

        EntrepriseRecruitmentService.ApplicationCard result = service.updateStage(
                userId, applicationId, Candidature.EtapeRecrutement.PRESELECTIONNEE);

        assertEquals(Candidature.EtapeRecrutement.PRESELECTIONNEE, result.etapeRecrutement());
        assertEquals(Candidature.StatutCandidature.EN_ATTENTE, application.getStatut());
        verify(candidatureRepo).findCompanyCandidature(applicationId, userId);
        verify(candidatureRepo).save(application);
    }

    @Test
    void cannotScheduleInterviewForAnApplicationOutsideCompany() {
        UUID userId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();
        Entreprise company = new Entreprise();
        company.setId(UUID.randomUUID());
        company.setUserId(userId);
        when(entrepriseRepo.findByUserId(userId)).thenReturn(Optional.of(company));
        when(subscriptionService.hasActiveSubscription(userId)).thenReturn(true);
        when(candidatureRepo.findCompanyCandidature(applicationId, userId)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.scheduleInterview(userId,
                        new EntrepriseRecruitmentService.InterviewRequest(
                                applicationId, java.time.LocalDateTime.now().plusDays(1),
                                RecruitmentInterview.ModeEntretien.VIDEO, null, null)));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(interviewRepo);
    }

    @Test
    void companyRoutesVerifyTheAccountPasswordBeforeReturningRecruitmentData() {
        UUID userId = UUID.randomUUID();
        PasswordService passwordService = mock(PasswordService.class);
        doThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Mot de passe incorrect"))
                .when(passwordService).verifyWalletPassword(userId, null);
        EntrepriseRecruitmentController controller =
                new EntrepriseRecruitmentController(service, passwordService);

        assertThrows(ResponseStatusException.class, () -> controller.dashboard(userId, null));

        verifyNoInteractions(entrepriseRepo, candidatureRepo, announceRepo, interviewRepo, talentBookmarkRepo);
    }

    @Test
    void savingCompanyProfileDoesNotRequireASecondPasswordPrompt() {
        UUID userId = UUID.randomUUID();
        Entreprise company = new Entreprise();
        company.setNom("Kwata");
        when(entrepriseRepo.findByUserId(userId)).thenReturn(Optional.empty());
        when(entrepriseRepo.save(any(Entreprise.class))).thenAnswer(invocation -> invocation.getArgument(0));
        EntrepriseController controller = new EntrepriseController(entrepriseRepo);

        var response = controller.upsert(userId, company);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(userId, response.getBody().getUserId());
        verify(entrepriseRepo).save(any(Entreprise.class));
    }
}
