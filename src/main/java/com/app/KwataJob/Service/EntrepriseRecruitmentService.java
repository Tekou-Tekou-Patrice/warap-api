package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.*;
import com.app.KwataJob.Repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntrepriseRecruitmentService {
    private final EntrepriseRepo entrepriseRepo;
    private final CandidatureRepo candidatureRepo;
    private final AnnounceRepo announceRepo;
    private final RecruitmentInterviewRepo interviewRepo;
    private final TalentBookmarkRepo talentBookmarkRepo;
    private final UserRepo userRepo;
    private final SubscriptionService subscriptionService;

    @Transactional
    public EntrepriseDashboard dashboard(UUID userId) {
        Entreprise entreprise = activeEntreprise(userId);
        Map<Candidature.EtapeRecrutement, Long> pipeline =
                new EnumMap<>(Candidature.EtapeRecrutement.class);
        for (Candidature.EtapeRecrutement stage : Candidature.EtapeRecrutement.values()) {
            pipeline.put(stage, candidatureRepo.countForCompanyByStage(userId, stage));
        }
        List<Announce> annonces = announceRepo.findByUserId(userId);
        long embauches = pipeline.get(Candidature.EtapeRecrutement.EMBAUCHEE);
        long totalCandidatures = candidatureRepo.countForCompany(userId);
        return new EntrepriseDashboard(
                entreprise.getId(),
                entreprise.getNom(),
                annonces.size(),
                annonces.stream().filter(a -> a.getStatut() == Announce.StatutAnnounce.OUVERT).count(),
                totalCandidatures,
                pipeline,
                interviewRepo.countByEntrepriseIdAndStatutAndDateHeureAfter(
                        entreprise.getId(), RecruitmentInterview.StatutEntretien.PLANIFIE, LocalDateTime.now()),
                talentBookmarkRepo.countByEntrepriseId(entreprise.getId()),
                totalCandidatures == 0 ? 0.0 : (double) embauches / totalCandidatures);
    }

    @Transactional
    public List<ApplicationCard> applications(UUID userId, Candidature.EtapeRecrutement stage) {
        activeEntreprise(userId);
        return candidatureRepo.findForCompany(userId).stream()
                .filter(application -> stage == null || application.getEtapeRecrutement() == stage)
                .map(this::applicationCard)
                .toList();
    }

    @Transactional
    public ApplicationCard updateStage(
            UUID userId, UUID candidatureId, Candidature.EtapeRecrutement stage) {
        activeEntreprise(userId);
        Candidature candidature = candidatureRepo.findCompanyCandidature(candidatureId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Candidature introuvable pour cette entreprise"));
        if (candidature.getStatut() == Candidature.StatutCandidature.RETIREE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette candidature a été retirée");
        }
        candidature.setEtapeRecrutement(stage);
        if (stage == Candidature.EtapeRecrutement.EMBAUCHEE) {
            candidature.setStatut(Candidature.StatutCandidature.ACCEPTEE);
        } else if (stage == Candidature.EtapeRecrutement.REFUSEE) {
            candidature.setStatut(Candidature.StatutCandidature.REFUSEE);
        } else if (candidature.getStatut() == Candidature.StatutCandidature.ACCEPTEE
                || candidature.getStatut() == Candidature.StatutCandidature.REFUSEE) {
            candidature.setStatut(Candidature.StatutCandidature.EN_ATTENTE);
        }
        return applicationCard(candidatureRepo.save(candidature));
    }

    @Transactional
    public List<TalentCard> talents(UUID userId) {
        Entreprise entreprise = activeEntreprise(userId);
        return talentBookmarkRepo.findByEntrepriseIdOrderByCreeLeDesc(entreprise.getId())
                .stream().map(this::talentCard).toList();
    }

    @Transactional
    public TalentCard addTalent(UUID userId, UUID talentId, String note) {
        Entreprise entreprise = activeEntreprise(userId);
        if (userId.equals(talentId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas vous ajouter au vivier");
        }
        if (talentBookmarkRepo.existsByEntrepriseIdAndTalentId(entreprise.getId(), talentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce talent est déjà dans votre vivier");
        }
        User talent = userRepo.findById(talentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talent introuvable"));
        TalentBookmark bookmark = new TalentBookmark();
        bookmark.setEntreprise(entreprise);
        bookmark.setTalent(talent);
        bookmark.setNote(note == null || note.isBlank() ? null : note.trim());
        return talentCard(talentBookmarkRepo.save(bookmark));
    }

    @Transactional
    public void removeTalent(UUID userId, UUID bookmarkId) {
        Entreprise entreprise = activeEntreprise(userId);
        TalentBookmark bookmark = talentBookmarkRepo.findByIdAndEntrepriseId(bookmarkId, entreprise.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Talent introuvable"));
        talentBookmarkRepo.delete(bookmark);
    }

    @Transactional
    public List<InterviewCard> interviews(UUID userId) {
        Entreprise entreprise = activeEntreprise(userId);
        return interviewRepo.findByEntrepriseIdOrderByDateHeureAsc(entreprise.getId())
                .stream().map(this::interviewCard).toList();
    }

    @Transactional
    public InterviewCard scheduleInterview(UUID userId, InterviewRequest request) {
        Entreprise entreprise = activeEntreprise(userId);
        Candidature candidature = candidatureRepo.findCompanyCandidature(request.candidatureId(), userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Candidature introuvable pour cette entreprise"));
        if (candidature.getStatut() == Candidature.StatutCandidature.RETIREE
                || candidature.getStatut() == Candidature.StatutCandidature.REFUSEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un entretien ne peut pas être planifié pour cette candidature");
        }
        if (interviewRepo.existsByEntrepriseIdAndCandidatureIdAndStatut(
                entreprise.getId(), candidature.getId(), RecruitmentInterview.StatutEntretien.PLANIFIE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Un entretien actif existe déjà pour cette candidature");
        }
        RecruitmentInterview interview = new RecruitmentInterview();
        interview.setEntreprise(entreprise);
        interview.setCandidature(candidature);
        interview.setDateHeure(request.dateHeure());
        interview.setMode(request.mode());
        interview.setLieuLien(clean(request.lieuLien()));
        interview.setNotes(clean(request.notes()));
        candidature.setEtapeRecrutement(Candidature.EtapeRecrutement.ENTRETIEN_PLANIFIE);
        candidatureRepo.save(candidature);
        return interviewCard(interviewRepo.save(interview));
    }

    @Transactional
    public InterviewCard updateInterviewStatus(
            UUID userId, UUID interviewId, RecruitmentInterview.StatutEntretien status) {
        Entreprise entreprise = activeEntreprise(userId);
        RecruitmentInterview interview = interviewRepo.findById(interviewId)
                .filter(existing -> existing.getEntreprise().getId().equals(entreprise.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entretien introuvable"));
        interview.setStatut(status);
        return interviewCard(interviewRepo.save(interview));
    }

    private Entreprise activeEntreprise(UUID userId) {
        Entreprise entreprise = entrepriseRepo.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Créez d'abord le profil de votre entreprise"));
        if (!subscriptionService.hasActiveSubscription(userId)) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Cette fonctionnalité premium nécessite un abonnement mensuel ou annuel actif.");
        }
        return entreprise;
    }

    private ApplicationCard applicationCard(Candidature candidature) {
        User talent = candidature.getTravailleur();
        Profil profile = talent.getProfil();
        return new ApplicationCard(
                candidature.getId(),
                candidature.besoinId(),
                candidature.besoinTitre(),
                talent.getId(),
                profile == null ? null : profile.getNom(),
                profile == null ? null : profile.getPhotoUrl(),
                profile == null ? null : profile.getTitre(),
                profile == null ? null : profile.getVille(),
                profile == null ? null : profile.getCompetences(),
                candidature.getDevis(),
                candidature.getMessage(),
                candidature.getStatut(),
                candidature.getEtapeRecrutement(),
                candidature.getCreeLe());
    }

    private TalentCard talentCard(TalentBookmark bookmark) {
        User user = bookmark.getTalent();
        Profil profile = user.getProfil();
        return new TalentCard(
                bookmark.getId(),
                user.getId(),
                profile == null ? null : profile.getNom(),
                profile == null ? null : profile.getPhotoUrl(),
                profile == null ? null : profile.getTitre(),
                profile == null ? null : profile.getVille(),
                profile == null ? null : profile.getNoteMoyenne(),
                bookmark.getNote(),
                bookmark.getCreeLe());
    }

    private InterviewCard interviewCard(RecruitmentInterview interview) {
        Candidature application = interview.getCandidature();
        Profil profile = application.getTravailleur().getProfil();
        return new InterviewCard(
                interview.getId(),
                application.getId(),
                profile == null ? null : profile.getNom(),
                application.besoinTitre(),
                interview.getDateHeure(),
                interview.getMode(),
                interview.getLieuLien(),
                interview.getNotes(),
                interview.getStatut());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record EntrepriseDashboard(
            UUID entrepriseId,
            String nom,
            long offresTotal,
            long offresOuvertes,
            long candidaturesTotal,
            Map<Candidature.EtapeRecrutement, Long> pipeline,
            long entretiensAvenir,
            long talentsSauvegardes,
            double tauxEmbauche) {}

    public record ApplicationCard(
            UUID id,
            UUID besoinId,
            String besoinTitre,
            UUID talentId,
            String talentNom,
            String photoUrl,
            String titreProfil,
            String ville,
            String competences,
            Double devis,
            String message,
            Candidature.StatutCandidature statut,
            Candidature.EtapeRecrutement etapeRecrutement,
            LocalDateTime creeLe) {}

    public record TalentCard(
            UUID id,
            UUID talentId,
            String nom,
            String photoUrl,
            String titre,
            String ville,
            Double noteMoyenne,
            String note,
            LocalDateTime ajouteLe) {}

    public record InterviewRequest(
            UUID candidatureId,
            LocalDateTime dateHeure,
            RecruitmentInterview.ModeEntretien mode,
            String lieuLien,
            String notes) {}

    public record InterviewCard(
            UUID id,
            UUID candidatureId,
            String talentNom,
            String besoinTitre,
            LocalDateTime dateHeure,
            RecruitmentInterview.ModeEntretien mode,
            String lieuLien,
            String notes,
            RecruitmentInterview.StatutEntretien statut) {}
}
