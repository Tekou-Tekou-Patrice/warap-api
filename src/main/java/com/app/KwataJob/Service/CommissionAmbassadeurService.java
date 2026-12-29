package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.CommissionAmbassadeur;
import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Repository.AchatProduitRepo;
import com.app.KwataJob.Repository.CommissionAmbassadeurRepo;
import com.app.KwataJob.Repository.EntrepriseAmbassadeurRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CommissionAmbassadeurService {
    private final CommissionAmbassadeurRepo commissionRepo;
    private final EntrepriseAmbassadeurRepo associationRepo;
    private final AchatProduitRepo purchaseRepo;
    private final EntrepriseRepo companyRepo;
    private final ProfilRepo profileRepo;
    private final UserRepo userRepo;
    private final AppNotificationService notificationService;

    @Transactional
    public void record(
            EntrepriseAmbassadeur association,
            String sourceType,
            UUID sourceId,
            String sourceTitle,
            String promoCode,
            BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) return;
        CommissionAmbassadeur commission = new CommissionAmbassadeur();
        commission.setAssociation(association);
        commission.setSourceType(sourceType);
        commission.setSourceId(sourceId);
        String title = sourceTitle == null || sourceTitle.isBlank()
                ? "Vente"
                : sourceTitle;
        commission.setSourceTitre(title.length() <= 180
                ? title
                : title.substring(0, 180));
        commission.setCodePromo(promoCode);
        commission.setMontant(amount);
        CommissionAmbassadeur saved = commissionRepo.save(commission);
        notificationService.create(
                association.getAmbassadeur().getId(),
                "AMBASSADOR_COMMISSION",
                "Commission reçue",
                "Une commission de " + amount.stripTrailingZeros().toPlainString()
                        + " FCFA a été versée.",
                Map.of(
                        "associationId", association.getId().toString(),
                        "commissionId", saved.getId().toString()));
    }

    @Transactional
    public List<AssociationSummary> forAmbassador(UUID userId) {
        requireAmbassador(userId);
        return associationRepo.findByAmbassadeurIdAndStatutInOrderByModifieLeDesc(
                        userId,
                        List.of(
                                EntrepriseAmbassadeur.Statut.ACCEPTEE,
                                EntrepriseAmbassadeur.Statut.REVOQUEE))
                .stream()
                .map(this::summary)
                .toList();
    }

    @Transactional
    public List<AssociationSummary> forCompany(UUID companyUserId) {
        requireCompany(companyUserId);
        return associationRepo.findByEntrepriseUserIdOrderByModifieLeDesc(companyUserId)
                .stream()
                .map(this::summary)
                .toList();
    }

    @Transactional
    public List<CommissionView> ambassadorDetails(UUID associationId, UUID userId) {
        requireAmbassador(userId);
        EntrepriseAmbassadeur association = findAssociation(associationId);
        if (!association.getAmbassadeur().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette collaboration ne vous appartient pas");
        }
        return entries(association);
    }

    @Transactional
    public List<CommissionView> companyDetails(UUID associationId, UUID companyUserId) {
        requireCompany(companyUserId);
        EntrepriseAmbassadeur association = findAssociation(associationId);
        if (!association.getEntrepriseUser().getId().equals(companyUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette collaboration ne vous appartient pas");
        }
        return entries(association);
    }

    private AssociationSummary summary(EntrepriseAmbassadeur association) {
        List<CommissionView> commissions = entries(association);
        BigDecimal total = commissions.stream()
                .map(CommissionView::montant)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        Entreprise company = companyRepo.findByUserId(association.getEntrepriseUser().getId())
                .orElse(null);
        Profil ambassadorProfile = profileRepo.findByUserId(association.getAmbassadeur().getId())
                .orElse(null);
        return new AssociationSummary(
                association.getId(),
                association.getEntrepriseUser().getId(),
                company == null ? "Entreprise WARAP" : company.getNom(),
                association.getAmbassadeur().getId(),
                ambassadorProfile == null ? "Ambassadeur" : ambassadorProfile.getNom(),
                association.getStatut().name(),
                association.getCommissionPercent(),
                association.getDiscountPercent(),
                total,
                commissions.size());
    }

    private List<CommissionView> entries(EntrepriseAmbassadeur association) {
        List<CommissionAmbassadeur> recorded =
                commissionRepo.findByAssociationIdOrderByCreeLeDesc(association.getId());
        List<CommissionView> entries = new ArrayList<>(recorded
                .stream()
                .map(commission -> new CommissionView(
                        commission.getId(),
                        commission.getSourceType(),
                        commission.getSourceTitre(),
                        commission.getCodePromo(),
                        commission.getMontant(),
                        commission.getCreeLe()))
                .toList());

        Set<UUID> recordedPurchaseIds = new HashSet<>();
        for (CommissionAmbassadeur commission : recorded) {
            if ("PRODUIT".equals(commission.getSourceType())) {
                recordedPurchaseIds.add(commission.getSourceId());
            }
        }
        String promoCode = association.getAmbassadeur().getPromoCode();
        if (promoCode != null && !promoCode.isBlank()) {
            purchaseRepo.findByVendeurIdAndCodePromoIgnoreCase(
                            association.getEntrepriseUser().getId(), promoCode)
                    .stream()
                    .filter(purchase -> purchase.getCommissionAmbassadeur() != null
                            && purchase.getCommissionAmbassadeur().signum() > 0
                            && !recordedPurchaseIds.contains(purchase.getId()))
                    .map(purchase -> new CommissionView(
                            purchase.getId(),
                            "PRODUIT",
                            purchase.getProduit().getTitre(),
                            purchase.getCodePromo(),
                            purchase.getCommissionAmbassadeur(),
                            purchase.getCreeLe()))
                    .forEach(entries::add);
        }
        entries.sort(Comparator.comparing(
                commission -> commission.creeLe() == null
                        ? LocalDateTime.MIN
                        : commission.creeLe(),
                Comparator.reverseOrder()));
        return entries;
    }

    private EntrepriseAmbassadeur findAssociation(UUID associationId) {
        return associationRepo.findById(associationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Collaboration introuvable"));
    }

    private void requireAmbassador(UUID userId) {
        var user = userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        if (user.getRole() != com.app.KwataJob.Entity.User.Role.USER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Cette fonction est réservée aux ambassadeurs particuliers");
        }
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

    public record AssociationSummary(
            UUID id,
            UUID entrepriseUserId,
            String entreprise,
            UUID ambassadeurId,
            String ambassadeur,
            String statut,
            BigDecimal commissionPercent,
            BigDecimal discountPercent,
            BigDecimal totalCommission,
            int nombreCommissions) {}

    public record CommissionView(
            UUID id,
            String type,
            String activite,
            String codePromo,
            BigDecimal montant,
            java.time.LocalDateTime creeLe) {}
}
