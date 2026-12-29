package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.AchatProduit;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.AchatProduitRepo;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.UserRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductPurchaseService {
    private final CatalogueRepo catalogueRepo;
    private final UserRepo userRepo;
    private final AchatProduitRepo achatProduitRepo;
    private final WalletService walletService;
    private final EntrepriseAmbassadeurService ambassadorService;
    private final CommissionAmbassadeurService commissionService;

    @Transactional
    public AchatProduit purchase(UUID productId, UUID buyerId, boolean confirmedReceived) {
        return purchase(productId, buyerId, confirmedReceived, null, null);
    }

    @Transactional
    public AchatProduit purchase(
            UUID productId,
            UUID buyerId,
            boolean confirmedReceived,
            String promoCode,
            BigDecimal expectedAmount) {
        if (!confirmedReceived) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Confirmez avoir reçu le produit avant le paiement");
        }
        Produit produit = catalogueRepo.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable"));
        if (produit.getStatut() != Produit.StatutProduit.ACTIF) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce produit n'est plus disponible");
        }
        User buyer = userRepo.findById(buyerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Acheteur introuvable"));
        User seller = produit.getUser();
        if (buyer.getId().equals(seller.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas acheter votre propre produit");
        }
        if (produit.getPrix() == null || !Double.isFinite(produit.getPrix()) || produit.getPrix() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prix de ce produit est invalide");
        }

        PriceQuote quote = priceQuote(produit, promoCode);
        if (expectedAmount != null
                && quote.montantAPayer().compareTo(expectedAmount.setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Le prix ou la réduction a changé. Vérifiez le nouveau montant avant de payer.");
        }
        walletService.transfer(
                buyerId,
                seller.getId(),
                quote.montantAPayer(),
                "Achat du produit: " + produit.getTitre());
        if (quote.commissionAmbassadeur().signum() > 0) {
            EntrepriseAmbassadeur association = quote.association();
            UUID ambassadorId = association.getAmbassadeur().getId();
            walletService.charge(
                    seller.getId(),
                    quote.commissionAmbassadeur(),
                    "Commission ambassadeur pour le produit: " + produit.getTitre());
            walletService.creditExisting(
                    walletService.getOrCreate(ambassadorId),
                    quote.commissionAmbassadeur(),
                    "Commission ambassadeur: " + quote.codePromo());
        }
        produit.setStatut(Produit.StatutProduit.VENDU);
        catalogueRepo.save(produit);

        AchatProduit achat = new AchatProduit();
        achat.setProduit(produit);
        achat.setAcheteur(buyer);
        achat.setVendeur(seller);
        achat.setMontant(quote.montantAPayer());
        achat.setMontantInitial(quote.montantInitial());
        achat.setReduction(quote.reduction());
        achat.setCommissionAmbassadeur(quote.commissionAmbassadeur());
        achat.setCodePromo(quote.codePromo());
        achat.setProduitRecu(true);
        AchatProduit savedPurchase = achatProduitRepo.save(achat);
        if (quote.commissionAmbassadeur().signum() > 0) {
            commissionService.record(
                    quote.association(),
                    "PRODUIT",
                    savedPurchase.getId(),
                    produit.getTitre(),
                    quote.codePromo(),
                    quote.commissionAmbassadeur());
        }
        return savedPurchase;
    }

    @Transactional
    public PriceQuote quote(UUID productId, String promoCode) {
        Produit product = catalogueRepo.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable"));
        if (product.getStatut() != Produit.StatutProduit.ACTIF) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce produit n'est plus disponible");
        }
        return priceQuote(product, promoCode);
    }

    private PriceQuote priceQuote(Produit product, String promoCode) {
        if (product.getPrix() == null || !Double.isFinite(product.getPrix()) || product.getPrix() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prix de ce produit est invalide");
        }
        BigDecimal initial = BigDecimal.valueOf(product.getPrix()).setScale(2, RoundingMode.HALF_UP);
        if (promoCode == null || promoCode.isBlank()) {
            return new PriceQuote(initial, BigDecimal.ZERO.setScale(2), initial, null,
                    BigDecimal.ZERO.setScale(2), null);
        }

        EntrepriseAmbassadeur association =
                ambassadorService.requireActiveCode(product.getUser().getId(), promoCode);
        BigDecimal discountRate = association.getDiscountPercent();
        BigDecimal commissionRate = association.getCommissionPercent();
        BigDecimal discount = initial.multiply(discountRate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal amountDue = initial.subtract(discount).setScale(2, RoundingMode.HALF_UP);
        if (amountDue.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "La réduction ne peut pas rendre le montant nul");
        }
        BigDecimal commission = amountDue.multiply(commissionRate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        return new PriceQuote(initial, discount, amountDue, promoCode.trim().toUpperCase(),
                commission, association);
    }

    public record PriceQuote(
            BigDecimal montantInitial,
            BigDecimal reduction,
            BigDecimal montantAPayer,
            String codePromo,
            BigDecimal commissionAmbassadeur,
            EntrepriseAmbassadeur association) {}
}
