package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Candidature;
import com.app.KwataJob.Entity.RecruitmentInterview;
import com.app.KwataJob.Service.EntrepriseRecruitmentService;
import com.app.KwataJob.Service.PasswordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/entreprises/utilisateur/{userId}")
@RequiredArgsConstructor
public class EntrepriseRecruitmentController {
    private final EntrepriseRecruitmentService recruitmentService;
    private final PasswordService passwordService;

    @GetMapping("/dashboard")
    public EntrepriseRecruitmentService.EntrepriseDashboard dashboard(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(userId, password);
        return recruitmentService.dashboard(userId);
    }

    @GetMapping("/candidatures")
    public List<EntrepriseRecruitmentService.ApplicationCard> applications(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @RequestParam(required = false) Candidature.EtapeRecrutement etape) {
        authenticate(userId, password);
        return recruitmentService.applications(userId, etape);
    }

    @PutMapping("/candidatures/{candidatureId}/etape")
    public EntrepriseRecruitmentService.ApplicationCard updateStage(
            @PathVariable UUID userId,
            @PathVariable UUID candidatureId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody StageRequest request) {
        authenticate(userId, password);
        return recruitmentService.updateStage(userId, candidatureId, request.etape());
    }

    @GetMapping("/talents")
    public List<EntrepriseRecruitmentService.TalentCard> talents(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(userId, password);
        return recruitmentService.talents(userId);
    }

    @PostMapping("/talents")
    public EntrepriseRecruitmentService.TalentCard addTalent(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody TalentRequest request) {
        authenticate(userId, password);
        return recruitmentService.addTalent(userId, request.talentId(), request.note());
    }

    @DeleteMapping("/talents/{bookmarkId}")
    public void removeTalent(
            @PathVariable UUID userId,
            @PathVariable UUID bookmarkId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(userId, password);
        recruitmentService.removeTalent(userId, bookmarkId);
    }

    @GetMapping("/entretiens")
    public List<EntrepriseRecruitmentService.InterviewCard> interviews(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password) {
        authenticate(userId, password);
        return recruitmentService.interviews(userId);
    }

    @PostMapping("/entretiens")
    public EntrepriseRecruitmentService.InterviewCard scheduleInterview(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody InterviewRequest request) {
        authenticate(userId, password);
        return recruitmentService.scheduleInterview(userId, new EntrepriseRecruitmentService.InterviewRequest(
                request.candidatureId(), request.dateHeure(), request.mode(), request.lieuLien(), request.notes()));
    }

    @PutMapping("/entretiens/{interviewId}/statut")
    public EntrepriseRecruitmentService.InterviewCard updateInterviewStatus(
            @PathVariable UUID userId,
            @PathVariable UUID interviewId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody InterviewStatusRequest request) {
        authenticate(userId, password);
        return recruitmentService.updateInterviewStatus(userId, interviewId, request.statut());
    }

    private void authenticate(UUID userId, String password) {
        passwordService.verifyWalletPassword(userId, password);
    }

    public record StageRequest(@NotNull Candidature.EtapeRecrutement etape) {}

    public record TalentRequest(
            @NotNull UUID talentId,
            @Size(max = 2000) String note) {}

    public record InterviewRequest(
            @NotNull UUID candidatureId,
            @NotNull @Future LocalDateTime dateHeure,
            @NotNull RecruitmentInterview.ModeEntretien mode,
            @Size(max = 500) String lieuLien,
            @Size(max = 4000) String notes) {}

    public record InterviewStatusRequest(@NotNull RecruitmentInterview.StatutEntretien statut) {}
}
