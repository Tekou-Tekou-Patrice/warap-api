package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur.Statut;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.EntrepriseAmbassadeurRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import java.util.Map;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EntrepriseAmbassadeurService {
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal MAX_PERCENT = new BigDecimal("100.00");
    private static final BigDecimal MAX_DISCOUNT = new BigDecimal("99.99");

    private final EntrepriseAmbassadeurRepo associationRepo;
    private final EntrepriseRepo entrepriseRepo;
    private final ProfilRepo profilRepo;
    private final UserRepo userRepo;
    private final PromoCodeService promoCodeService;
    private final AppNotificationService notificationService;

    @Transactional
    public CompanyAmbassadorView invite(
            UUID entrepriseUserId,
            String telephone,
            BigDecimal commissionPercent,
            BigDecimal discountPercent) {
        requireCompany(entrepriseUserId);
        validatePercentages(commissionPercent, discountPercent);

        User ambassador = userRepo.findByTelephone(normalizeTelephone(telephone))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucun utilisateur ne possède ce numéro"));
        if (ambassador.getId().equals(entrepriseUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Une entreprise ne peut pas être son propre ambassadeur");
        }
        Profil ambassadorProfile = profilRepo.findByUserId(ambassador.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "L’utilisateur doit d’abord compléter son profil particulier"));
        if (ambassador.getRole() != User.Role.USER
                || ambassadorProfile.getType() != Profil.TypeProfil.PARTICULIER) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Seul un compte particulier peut devenir ambassadeur");
        }
        if (ambassador.getPromoCode() == null || ambassador.getPromoCode().isBlank()) {
            ambassador.setPromoCode(promoCodeService.generateUniqueCode());
            userRepo.save(ambassador);
        }

        EntrepriseAmbassadeur association = associationRepo
                .findByEntrepriseUserIdAndAmbassadeurId(entrepriseUserId, ambassador.getId())
                .orElseGet(EntrepriseAmbassadeur::new);
        if (association.getId() != null
                && (association.getStatut() == Statut.EN_ATTENTE
                || association.getStatut() == Statut.ACCEPTEE)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Une invitation ou une collaboration existe déjà");
        }

        association.setEntrepriseUser(userRepo.getReferenceById(entrepriseUserId));
        association.setAmbassadeur(ambassador);
        association.setCommissionPercent(commissionPercent.setScale(2));
        association.setDiscountPercent(discountPercent.setScale(2));
        association.setStatut(Statut.EN_ATTENTE);
        EntrepriseAmbassadeur saved = associationRepo.save(association);
        Entreprise company = entrepriseRepo.findByUserId(entrepriseUserId).orElse(null);
        notificationService.create(
                ambassador.getId(),
                "AMBASSADOR_INVITATION",
                "Invitation ambassadeur",
                (company == null ? "Une entreprise" : company.getNom())
                        + " vous invite à rejoindre son programme ambassadeur.",
                Map.of("associationId", saved.getId().toString()));
        return companyView(saved);
    }

    @Transactional
    public List<CompanyAmbassadorView> companyAmbassadors(UUID entrepriseUserId) {
        requireCompany(entrepriseUserId);
        return associationRepo.findByEntrepriseUserIdOrderByModifieLeDesc(entrepriseUserId)
                .stream()
                .map(this::companyView)
                .toList();
    }

    @Transactional
    public List<UserAmbassadorView> userInvitations(UUID userId) {
        requireUser(userId);
        return associationRepo
                .findByAmbassadeurIdAndStatutInOrderByModifieLeDesc(
                        userId, List.of(Statut.EN_ATTENTE, Statut.ACCEPTEE))
                .stream()
                .map(this::userView)
                .toList();
    }

    @Transactional
    public UserAmbassadorView respond(UUID associationId, UUID userId, boolean accept) {
        requireUser(userId);
        EntrepriseAmbassadeur association = associationRepo.findById(associationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Invitation introuvable"));
        if (!association.getAmbassadeur().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette invitation ne vous appartient pas");
        }
        if (association.getStatut() != Statut.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette invitation n’est plus en attente");
        }
        association.setStatut(accept ? Statut.ACCEPTEE : Statut.REFUSEE);
        EntrepriseAmbassadeur saved = associationRepo.save(association);
        notificationService.create(
                saved.getEntrepriseUser().getId(),
                "AMBASSADOR_RESPONSE",
                accept ? "Invitation acceptée" : "Invitation refusée",
                (saved.getAmbassadeur().getProfil() == null
                        ? "Un membre"
                        : saved.getAmbassadeur().getProfil().getNom())
                        + (accept
                        ? " a rejoint votre programme ambassadeur."
                        : " a refusé votre invitation."),
                Map.of("associationId", saved.getId().toString()));
        return userView(saved);
    }

    @Transactional
    public void revoke(UUID entrepriseUserId, UUID associationId) {
        requireCompany(entrepriseUserId);
        EntrepriseAmbassadeur association = associationRepo.findById(associationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Collaboration introuvable"));
        if (!association.getEntrepriseUser().getId().equals(entrepriseUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette collaboration ne vous appartient pas");
        }
        if (association.getStatut() != Statut.ACCEPTEE
                && association.getStatut() != Statut.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette collaboration est déjà terminée");
        }
        association.setStatut(Statut.REVOQUEE);
        associationRepo.save(association);
    }

    @Transactional
    public EntrepriseAmbassadeur requireActiveCode(UUID entrepriseUserId, String code) {
        return associationRepo.findByEntrepriseAndPromoCodeAndStatut(
                        entrepriseUserId, normalizeCode(code), Statut.ACCEPTEE)
                .filter(association -> association.getAmbassadeur().getRole() == User.Role.USER)
                .filter(association -> profilRepo.findByUserId(association.getAmbassadeur().getId())
                        .map(profile -> profile.getType() == Profil.TypeProfil.PARTICULIER)
                        .orElse(false))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Ce code promo n’est pas valide pour cette entreprise"));
    }

    private CompanyAmbassadorView companyView(EntrepriseAmbassadeur association) {
        Profil profile = profilRepo.findByUserId(association.getAmbassadeur().getId()).orElse(null);
        return new CompanyAmbassadorView(
                association.getId(),
                association.getAmbassadeur().getId(),
                profile == null ? null : profile.getNom(),
                association.getAmbassadeur().getTelephone(),
                association.getStatut().name(),
                association.getCommissionPercent(),
                association.getDiscountPercent(),
                association.getStatut() == Statut.ACCEPTEE
                        ? association.getAmbassadeur().getPromoCode()
                        : null);
    }

    private UserAmbassadorView userView(EntrepriseAmbassadeur association) {
        Entreprise company = entrepriseRepo.findByUserId(association.getEntrepriseUser().getId())
                .orElse(null);
        String companyName = company == null ? null : company.getNom();
        if (companyName == null || companyName.isBlank() || isUuid(companyName)) {
            companyName = profilRepo.findByUserId(association.getEntrepriseUser().getId())
                    .map(Profil::getNom)
                    .orElse(null);
        }
        if (companyName == null || companyName.isBlank()) {
            companyName = "Entreprise WARAP";
        }
        return new UserAmbassadorView(
                association.getId(),
                association.getEntrepriseUser().getId(),
                companyName,
                association.getStatut().name(),
                association.getCommissionPercent(),
                association.getDiscountPercent());
    }

    private boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void requireCompany(UUID userId) {
        Profil profile = profilRepo.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Profil entreprise introuvable"));
        if (profile.getType() != Profil.TypeProfil.ENTREPRISE
                || entrepriseRepo.findByUserId(userId).isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Cette fonction est réservée aux entreprises");
        }
    }

    private void requireUser(UUID userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        if (user.getRole() != User.Role.USER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Cette fonction est réservée aux utilisateurs");
        }
    }

    private void validatePercentages(BigDecimal commission, BigDecimal discount) {
        if (commission == null || commission.compareTo(ZERO) < 0
                || commission.compareTo(MAX_PERCENT) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La commission doit être comprise entre 0 et 100 %");
        }
        if (discount == null || discount.compareTo(ZERO) < 0
                || discount.compareTo(MAX_DISCOUNT) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La réduction doit être comprise entre 0 et 99,99 %");
        }
    }

    private String normalizeTelephone(String value) {
        String telephone = value == null ? "" : value.replaceAll("[\\s().-]", "");
        if (telephone.startsWith("+237")) telephone = telephone.substring(4);
        else if (telephone.startsWith("237")) telephone = telephone.substring(3);
        if (!telephone.matches("6\\d{8}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Saisissez un numéro camerounais valide");
        }
        return telephone;
    }

    private String normalizeCode(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    public record CompanyAmbassadorView(
            UUID id,
            UUID userId,
            String nom,
            String telephone,
            String statut,
            BigDecimal commissionPercent,
            BigDecimal discountPercent,
            String codePromo) {}

    public record UserAmbassadorView(
            UUID id,
            UUID entrepriseUserId,
            String entreprise,
            String statut,
            BigDecimal commissionPercent,
            BigDecimal discountPercent) {}
}
