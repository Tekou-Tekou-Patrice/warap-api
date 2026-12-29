package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.EntrepriseEvenement;
import com.app.KwataJob.Entity.EvenementInscription;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.EntrepriseEvenementRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.EvenementInscriptionRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntrepriseEvenementService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private final EntrepriseEvenementRepo eventRepo;
    private final EvenementInscriptionRepo registrationRepo;
    private final EntrepriseRepo companyRepo;
    private final ProfilRepo profileRepo;
    private final UserRepo userRepo;
    private final EntrepriseAmbassadeurService ambassadorService;
    private final WalletService walletService;
    private final CommissionAmbassadeurService commissionService;
    private final AppNotificationService notificationService;

    @Transactional
    public EventView create(UUID companyUserId, CreateEventRequest request) {
        requireCompany(companyUserId);
        if (!request.dateDebut().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date doit être dans le futur");
        }
        if (request.mode() == EntrepriseEvenement.Mode.PRESENTIEL
                && (request.lieu() == null || request.lieu().isBlank())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Indiquez le lieu de l’activité en présentiel");
        }

        EntrepriseEvenement event = new EntrepriseEvenement();
        event.setEntrepriseUser(userRepo.getReferenceById(companyUserId));
        event.setType(request.type());
        event.setTitre(request.titre().trim());
        event.setDescription(request.description().trim());
        event.setDateDebut(request.dateDebut());
        event.setMode(request.mode());
        event.setLieu(blankToNull(request.lieu()));
        event.setPrix(money(request.prix()));
        event.setCapacite(request.capacite());
        event.setStatut(EntrepriseEvenement.Statut.OUVERT);
        return view(eventRepo.save(event));
    }

    @Transactional
    public List<EventView> publicEvents() {
        return eventRepo
                .findByStatutAndDateDebutGreaterThanEqualOrderByDateDebutAsc(
                        EntrepriseEvenement.Statut.OUVERT, LocalDateTime.now())
                .stream()
                .map(this::view)
                .toList();
    }

    @Transactional
    public List<EventView> companyEvents(UUID companyUserId) {
        requireCompany(companyUserId);
        return eventRepo.findByEntrepriseUserIdOrderByDateDebutDesc(companyUserId)
                .stream()
                .map(this::view)
                .toList();
    }

    @Transactional
    public PriceQuote quote(UUID eventId, String promoCode) {
        EntrepriseEvenement event = findOpenEvent(eventId);
        return quote(event, promoCode);
    }

    @Transactional
    public RegistrationView register(
            UUID eventId,
            UUID participantId,
            RegistrationRequest request) {
        EntrepriseEvenement event = eventRepo.findByIdForUpdate(eventId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Formation ou séminaire introuvable"));
        if (event.getStatut() != EntrepriseEvenement.Statut.OUVERT
                || !event.getDateDebut().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Les inscriptions sont fermées");
        }
        if (event.getEntrepriseUser().getId().equals(participantId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "L’entreprise ne peut pas s’inscrire à sa propre activité");
        }
        if (registrationRepo.existsByEvenementIdAndParticipantId(eventId, participantId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Vous êtes déjà inscrit à cette activité");
        }
        long registrationCount = registrationRepo.countByEvenementId(eventId);
        if (event.getCapacite() != null && registrationCount >= event.getCapacite()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Il n’y a plus de places disponibles");
        }
        if (request.nom() == null || request.nom().isBlank()
                || request.telephone() == null || request.telephone().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Le nom et le téléphone sont obligatoires");
        }

        PriceQuote quote = quote(event, request.codePromo());
        if (quote.montantAPayer().signum() > 0
                && (request.montantAttendu() == null
                || quote.montantAPayer().compareTo(money(request.montantAttendu())) != 0)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le prix a changé. Vérifiez le nouveau montant avant de vous inscrire.");
        }

        User participant = userRepo.findById(participantId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Participant introuvable"));
        if (quote.montantAPayer().signum() > 0) {
            walletService.transfer(
                    participantId,
                    event.getEntrepriseUser().getId(),
                    quote.montantAPayer(),
                    "Inscription à " + event.getTitre());
            if (quote.commissionAmbassadeur().signum() > 0) {
                EntrepriseAmbassadeur association = quote.association();
                walletService.charge(
                        event.getEntrepriseUser().getId(),
                        quote.commissionAmbassadeur(),
                        "Commission ambassadeur pour " + event.getTitre());
                walletService.creditExisting(
                        walletService.getOrCreate(association.getAmbassadeur().getId()),
                        quote.commissionAmbassadeur(),
                        "Commission ambassadeur: " + quote.codePromo());
            }
        }

        EvenementInscription registration = new EvenementInscription();
        registration.setEvenement(event);
        registration.setParticipant(participant);
        registration.setNom(request.nom().trim());
        registration.setTelephone(request.telephone().trim());
        registration.setEmail(blankToNull(request.email()));
        registration.setMontantInitial(quote.montantInitial());
        registration.setReduction(quote.reduction());
        registration.setMontantPaye(quote.montantAPayer());
        registration.setCommissionAmbassadeur(quote.commissionAmbassadeur());
        registration.setCodePromo(quote.codePromo());
        EvenementInscription savedRegistration = registrationRepo.save(registration);
        if (quote.commissionAmbassadeur().signum() > 0) {
            commissionService.record(
                    quote.association(),
                    event.getType().name(),
                    savedRegistration.getId(),
                    event.getTitre(),
                    quote.codePromo(),
                    quote.commissionAmbassadeur());
        }
        notificationService.create(
                event.getEntrepriseUser().getId(),
                "EVENT_REGISTRATION",
                "Nouvelle inscription",
                "Une personne s’est inscrite à « " + event.getTitre() + " ».",
                Map.of(
                        "eventId", event.getId().toString(),
                        "registrationId", savedRegistration.getId().toString()));
        return registrationView(savedRegistration);
    }

    @Transactional
    public List<RegistrationView> registrations(UUID eventId, UUID companyUserId) {
        requireCompany(companyUserId);
        EntrepriseEvenement event = eventRepo.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Formation ou séminaire introuvable"));
        if (!event.getEntrepriseUser().getId().equals(companyUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette activité ne vous appartient pas");
        }
        return registrationRepo.findByEvenementIdOrderByCreeLeDesc(eventId)
                .stream()
                .map(this::registrationView)
                .toList();
    }

    @Transactional
    public EventView setStatus(
            UUID eventId, UUID companyUserId, EntrepriseEvenement.Statut status) {
        requireCompany(companyUserId);
        EntrepriseEvenement event = eventRepo.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Formation ou séminaire introuvable"));
        if (!event.getEntrepriseUser().getId().equals(companyUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette activité ne vous appartient pas");
        }
        event.setStatut(status);
        return view(eventRepo.save(event));
    }

    private PriceQuote quote(EntrepriseEvenement event, String promoCode) {
        BigDecimal initial = money(event.getPrix());
        if (promoCode == null || promoCode.isBlank()) {
            return new PriceQuote(initial, ZERO, initial, null, ZERO, null);
        }
        EntrepriseAmbassadeur association =
                ambassadorService.requireActiveCode(event.getEntrepriseUser().getId(), promoCode);
        BigDecimal discount = initial.multiply(association.getDiscountPercent())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal amountDue = initial.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        if (initial.signum() > 0 && amountDue.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La réduction ne peut pas rendre le montant nul");
        }
        BigDecimal commission = amountDue.multiply(association.getCommissionPercent())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        return new PriceQuote(
                initial,
                discount,
                amountDue,
                promoCode.trim().toUpperCase(Locale.ROOT),
                commission,
                association);
    }

    private EventView view(EntrepriseEvenement event) {
        Entreprise company = companyRepo.findByUserId(event.getEntrepriseUser().getId())
                .orElse(null);
        return new EventView(
                event.getId(),
                event.getEntrepriseUser().getId(),
                company == null ? "Entreprise WARAP" : company.getNom(),
                event.getType(),
                event.getTitre(),
                event.getDescription(),
                event.getDateDebut(),
                event.getLieu(),
                event.getMode(),
                event.getPrix(),
                event.getCapacite(),
                registrationRepo.countByEvenementId(event.getId()),
                event.getStatut());
    }

    private RegistrationView registrationView(EvenementInscription registration) {
        return new RegistrationView(
                registration.getId(),
                registration.getNom(),
                registration.getTelephone(),
                registration.getEmail(),
                registration.getMontantInitial(),
                registration.getReduction(),
                registration.getMontantPaye(),
                registration.getCodePromo(),
                registration.getCreeLe());
    }

    private EntrepriseEvenement findOpenEvent(UUID eventId) {
        EntrepriseEvenement event = eventRepo.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Formation ou séminaire introuvable"));
        if (event.getStatut() != EntrepriseEvenement.Statut.OUVERT
                || !event.getDateDebut().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Les inscriptions sont fermées");
        }
        if (event.getCapacite() != null
                && registrationRepo.countByEvenementId(eventId) >= event.getCapacite()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Il n’y a plus de places disponibles");
        }
        return event;
    }

    private void requireCompany(UUID userId) {
        Profil profile = profileRepo.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Profil entreprise introuvable"));
        if (profile.getType() != Profil.TypeProfil.ENTREPRISE
                || companyRepo.findByUserId(userId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Cette fonction est réservée aux entreprises");
        }
    }

    private BigDecimal money(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record CreateEventRequest(
            EntrepriseEvenement.Type type,
            String titre,
            String description,
            LocalDateTime dateDebut,
            String lieu,
            EntrepriseEvenement.Mode mode,
            BigDecimal prix,
            Integer capacite) {}

    public record RegistrationRequest(
            String nom,
            String telephone,
            String email,
            String codePromo,
            BigDecimal montantAttendu) {}

    public record PriceQuote(
            BigDecimal montantInitial,
            BigDecimal reduction,
            BigDecimal montantAPayer,
            String codePromo,
            BigDecimal commissionAmbassadeur,
            EntrepriseAmbassadeur association) {}

    public record EventView(
            UUID id,
            UUID entrepriseUserId,
            String entreprise,
            EntrepriseEvenement.Type type,
            String titre,
            String description,
            LocalDateTime dateDebut,
            String lieu,
            EntrepriseEvenement.Mode mode,
            BigDecimal prix,
            Integer capacite,
            long nombreInscriptions,
            EntrepriseEvenement.Statut statut) {}

    public record RegistrationView(
            UUID id,
            String nom,
            String telephone,
            String email,
            BigDecimal montantInitial,
            BigDecimal reduction,
            BigDecimal montantPaye,
            String codePromo,
            LocalDateTime creeLe) {}
}
