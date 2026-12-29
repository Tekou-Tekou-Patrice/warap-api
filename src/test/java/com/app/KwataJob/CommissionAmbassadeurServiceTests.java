package com.app.KwataJob;

import com.app.KwataJob.Entity.AchatProduit;
import com.app.KwataJob.Entity.CommissionAmbassadeur;
import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.AchatProduitRepo;
import com.app.KwataJob.Repository.CommissionAmbassadeurRepo;
import com.app.KwataJob.Repository.EntrepriseAmbassadeurRepo;
import com.app.KwataJob.Repository.EntrepriseRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.CommissionAmbassadeurService;
import com.app.KwataJob.Service.AppNotificationService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommissionAmbassadeurServiceTests {
    private final CommissionAmbassadeurRepo commissionRepo =
            mock(CommissionAmbassadeurRepo.class);
    private final EntrepriseAmbassadeurRepo associationRepo =
            mock(EntrepriseAmbassadeurRepo.class);
    private final AchatProduitRepo purchaseRepo = mock(AchatProduitRepo.class);
    private final EntrepriseRepo companyRepo = mock(EntrepriseRepo.class);
    private final ProfilRepo profileRepo = mock(ProfilRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final AppNotificationService notificationService =
            mock(AppNotificationService.class);
    private final CommissionAmbassadeurService service = new CommissionAmbassadeurService(
            commissionRepo, associationRepo, purchaseRepo, companyRepo, profileRepo, userRepo,
            notificationService);

    @Test
    void companyReportIncludesHistoricalPurchaseCommissionsWithoutDuplicatingNewLedgerRows() {
        UUID companyId = UUID.randomUUID();
        UUID ambassadorId = UUID.randomUUID();
        UUID associationId = UUID.randomUUID();
        UUID recordedPurchaseId = UUID.randomUUID();
        UUID historicalPurchaseId = UUID.randomUUID();
        User companyUser = user(companyId, "Company");
        User ambassador = user(ambassadorId, "Ambassador");
        ambassador.setPromoCode("KWABC1234");

        EntrepriseAmbassadeur association = new EntrepriseAmbassadeur();
        association.setId(associationId);
        association.setEntrepriseUser(companyUser);
        association.setAmbassadeur(ambassador);
        association.setStatut(EntrepriseAmbassadeur.Statut.ACCEPTEE);
        association.setCommissionPercent(new BigDecimal("15.00"));
        association.setDiscountPercent(new BigDecimal("5.00"));

        CommissionAmbassadeur newCommission = new CommissionAmbassadeur();
        newCommission.setId(UUID.randomUUID());
        newCommission.setAssociation(association);
        newCommission.setSourceType("PRODUIT");
        newCommission.setSourceId(recordedPurchaseId);
        newCommission.setSourceTitre("Nouveau produit");
        newCommission.setCodePromo("KWABC1234");
        newCommission.setMontant(new BigDecimal("10.00"));

        when(userRepo.findById(ambassadorId)).thenReturn(Optional.of(ambassador));
        when(associationRepo.findByAmbassadeurIdAndStatutInOrderByModifieLeDesc(
                eq(ambassadorId), anyList())).thenReturn(List.of(association));
        when(commissionRepo.findByAssociationIdOrderByCreeLeDesc(associationId))
                .thenReturn(List.of(newCommission));
        when(purchaseRepo.findByVendeurIdAndCodePromoIgnoreCase(companyId, "KWABC1234"))
                .thenReturn(List.of(
                        purchase(recordedPurchaseId, companyUser, "Nouveau produit", "10.00"),
                        purchase(historicalPurchaseId, companyUser, "Ancien produit", "5.00")));
        Entreprise company = new Entreprise();
        company.setNom("Entreprise");
        when(companyRepo.findByUserId(companyId)).thenReturn(Optional.of(company));
        Profil profile = new Profil();
        profile.setNom("Ambassadeur");
        when(profileRepo.findByUserId(ambassadorId)).thenReturn(Optional.of(profile));

        List<CommissionAmbassadeurService.AssociationSummary> report =
                service.forAmbassador(ambassadorId);

        assertEquals(1, report.size());
        assertEquals(new BigDecimal("15.00"), report.get(0).totalCommission());
        assertEquals(2, report.get(0).nombreCommissions());
    }

    private AchatProduit purchase(
            UUID id, User company, String title, String commissionAmount) {
        Produit product = new Produit();
        product.setTitre(title);
        AchatProduit purchase = new AchatProduit();
        purchase.setId(id);
        purchase.setVendeur(company);
        purchase.setProduit(product);
        purchase.setCodePromo("KWABC1234");
        purchase.setCommissionAmbassadeur(new BigDecimal(commissionAmount));
        purchase.setCreeLe(LocalDateTime.now());
        return purchase;
    }

    private User user(UUID id, String telephone) {
        User user = new User();
        user.setId(id);
        user.setTelephone(telephone);
        return user;
    }
}
