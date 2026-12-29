package com.app.KwataJob;

import com.app.KwataJob.Entity.AchatProduit;
import com.app.KwataJob.Entity.EntrepriseAmbassadeur;
import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.AchatProduitRepo;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.ProductPurchaseService;
import com.app.KwataJob.Service.EntrepriseAmbassadeurService;
import com.app.KwataJob.Service.CommissionAmbassadeurService;
import com.app.KwataJob.Service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProductPurchaseServiceTests {
    private final CatalogueRepo catalogueRepo = mock(CatalogueRepo.class);
    private final UserRepo userRepo = mock(UserRepo.class);
    private final AchatProduitRepo achatRepo = mock(AchatProduitRepo.class);
    private final WalletService walletService = mock(WalletService.class);
    private final EntrepriseAmbassadeurService ambassadorService =
            mock(EntrepriseAmbassadeurService.class);
    private final CommissionAmbassadeurService commissionService =
            mock(CommissionAmbassadeurService.class);
    private final ProductPurchaseService service =
            new ProductPurchaseService(
                    catalogueRepo, userRepo, achatRepo, walletService, ambassadorService,
                    commissionService);

    @Test
    void purchaseRequiresReceiptConfirmationBeforeLoadingProduct() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.purchase(UUID.randomUUID(), UUID.randomUUID(), false));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(catalogueRepo, userRepo, walletService, achatRepo);
    }

    @Test
    void confirmedPurchaseTransfersFundsAndRecordsReceipt() {
        UUID productId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        User buyer = user(buyerId, "Client");
        User seller = user(UUID.randomUUID(), "Vendeur");
        Produit product = new Produit();
        product.setTitre("Table en bois");
        product.setPrix(12500.0);
        product.setUser(seller);
        when(catalogueRepo.findByIdForUpdate(productId)).thenReturn(Optional.of(product));
        when(userRepo.findById(buyerId)).thenReturn(Optional.of(buyer));
        when(achatRepo.save(any(AchatProduit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AchatProduit purchase = service.purchase(productId, buyerId, true);

        assertEquals(Produit.StatutProduit.VENDU, product.getStatut());
        assertSame(buyer, purchase.getAcheteur());
        assertSame(seller, purchase.getVendeur());
        assertSame(product, purchase.getProduit());
        assertTrue(purchase.isProduitRecu());
        assertEquals(new BigDecimal("12500.00"), purchase.getMontant());
        verify(walletService).transfer(buyerId, seller.getId(),
                new BigDecimal("12500.00"), "Achat du produit: Table en bois");
        verify(catalogueRepo).save(product);
    }

    @Test
    void appliesDiscountAndCreditsAmbassadorCommissionFromThePaidAmount() {
        UUID productId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        UUID ambassadorId = UUID.randomUUID();
        User buyer = user(buyerId, "Client");
        User seller = user(UUID.randomUUID(), "Entreprise");
        User ambassador = user(ambassadorId, "Ambassadeur");
        ambassador.setPromoCode("KWABC2345");
        Produit product = new Produit();
        product.setTitre("Service");
        product.setPrix(10000.0);
        product.setUser(seller);
        EntrepriseAmbassadeur association = new EntrepriseAmbassadeur();
        association.setAmbassadeur(ambassador);
        association.setDiscountPercent(new BigDecimal("10.00"));
        association.setCommissionPercent(new BigDecimal("20.00"));
        when(catalogueRepo.findByIdForUpdate(productId)).thenReturn(Optional.of(product));
        when(userRepo.findById(buyerId)).thenReturn(Optional.of(buyer));
        when(ambassadorService.requireActiveCode(seller.getId(), "kwabc2345"))
                .thenReturn(association);
        when(walletService.getOrCreate(ambassadorId)).thenReturn(new com.app.KwataJob.Entity.Wallet());
        when(achatRepo.save(any(AchatProduit.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AchatProduit purchase = service.purchase(
                productId, buyerId, true, "kwabc2345", new BigDecimal("9000.00"));

        assertEquals(new BigDecimal("10000.00"), purchase.getMontantInitial());
        assertEquals(new BigDecimal("1000.00"), purchase.getReduction());
        assertEquals(new BigDecimal("9000.00"), purchase.getMontant());
        assertEquals(new BigDecimal("1800.00"), purchase.getCommissionAmbassadeur());
        assertEquals("KWABC2345", purchase.getCodePromo());
        verify(walletService).transfer(
                buyerId, seller.getId(), new BigDecimal("9000.00"), "Achat du produit: Service");
        verify(walletService).charge(
                seller.getId(),
                new BigDecimal("1800.00"),
                "Commission ambassadeur pour le produit: Service");
        verify(walletService).creditExisting(
                any(com.app.KwataJob.Entity.Wallet.class),
                eq(new BigDecimal("1800.00")),
                eq("Commission ambassadeur: KWABC2345"));
        verify(commissionService).record(
                association, "PRODUIT", purchase.getId(), "Service", "KWABC2345",
                new BigDecimal("1800.00"));
    }

    @Test
    void doesNotChargeWhenThePromoQuoteChanged() {
        UUID productId = UUID.randomUUID();
        UUID buyerId = UUID.randomUUID();
        User buyer = user(buyerId, "Client");
        User seller = user(UUID.randomUUID(), "Entreprise");
        Produit product = new Produit();
        product.setTitre("Service");
        product.setPrix(10000.0);
        product.setUser(seller);
        when(catalogueRepo.findByIdForUpdate(productId)).thenReturn(Optional.of(product));
        when(userRepo.findById(buyerId)).thenReturn(Optional.of(buyer));
        when(ambassadorService.requireActiveCode(seller.getId(), "KWABC2345"))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST));

        assertThrows(
                ResponseStatusException.class,
                () -> service.purchase(
                        productId, buyerId, true, "KWABC2345", new BigDecimal("9000.00")));
        verifyNoInteractions(walletService);
    }

    @Test
    void preventsBuyerFromBuyingOwnProduct() {
        UUID userId = UUID.randomUUID();
        User seller = user(userId, "Client");
        Produit product = new Produit();
        product.setUser(seller);
        product.setPrix(1000.0);
        when(catalogueRepo.findByIdForUpdate(any())).thenReturn(Optional.of(product));
        when(userRepo.findById(userId)).thenReturn(Optional.of(seller));

        assertThrows(ResponseStatusException.class, () -> service.purchase(UUID.randomUUID(), userId, true));
        verifyNoInteractions(walletService);
    }

    private User user(UUID id, String name) {
        User user = new User();
        user.setId(id);
        user.setTelephone(name);
        return user;
    }
}
