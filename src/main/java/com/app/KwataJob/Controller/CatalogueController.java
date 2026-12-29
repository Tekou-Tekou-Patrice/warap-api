package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.ProductPurchaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/produits")
@RequiredArgsConstructor
public class CatalogueController {
    private final CatalogueRepo catalogueRepo;
    private final UserRepo userRepo;
    private final com.app.KwataJob.Service.FeatureAccessService featureAccessService;
    private final ProductPurchaseService productPurchaseService;
    private final PasswordService passwordService;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID userId, @RequestBody Produit produit) {
        return userRepo.findById(userId).map(user -> {
            featureAccessService.checkProduct(userId);
            produit.setId(null);
            produit.setUser(user);
            return ResponseEntity.status(HttpStatus.CREATED).body(catalogueRepo.save(produit));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Produit> getAll(@RequestParam(required = false) String ville,
                                @RequestParam(required = false) String categorie) {
        List<Produit> products = catalogueRepo.findByStatut(Produit.StatutProduit.ACTIF);
        String city = ville == null ? "" : ville.trim().toLowerCase(Locale.ROOT);
        String category = categorie == null ? "" : categorie.trim().toLowerCase(Locale.ROOT);
        if (city.isEmpty() && category.isEmpty()) return products;
        return products.stream().filter(produit ->
                (city.isEmpty() || contains(produit.getVille(), city))
                        && (category.isEmpty() || contains(produit.getCategorie(), category))
        ).toList();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Produit> getById(@PathVariable UUID id) {
        return catalogueRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/vue")
    @Transactional
    public ResponseEntity<Void> view(@PathVariable UUID id) {
        return catalogueRepo.incrementViews(id) == 0
                ? ResponseEntity.notFound().build()
                : ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/acheter")
    public ResponseEntity<?> purchase(@PathVariable UUID id,
                                      @RequestParam UUID userId,
                                      @RequestHeader(value = "X-Wallet-Password", required = false) String password,
                                      @RequestBody PurchaseRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productPurchaseService.purchase(
                        id,
                        userId,
                        request.produitRecu(),
                        request.codePromo(),
                        request.montantAttendu()));
    }

    @PostMapping("/{id}/devis")
    public QuoteResponse quote(
            @PathVariable UUID id,
            @RequestBody PromoQuoteRequest request) {
        ProductPurchaseService.PriceQuote quote =
                productPurchaseService.quote(id, request.codePromo());
        return new QuoteResponse(
                quote.montantInitial(),
                quote.reduction(),
                quote.montantAPayer(),
                quote.codePromo());
    }

    @GetMapping("/utilisateur/{userId}")
    public List<Produit> byUser(@PathVariable UUID userId) {
        return catalogueRepo.findByUserId(userId);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Produit> update(@PathVariable UUID id, @RequestBody Produit input) {
        return catalogueRepo.findById(id).map(existing -> {
            existing.setTitre(input.getTitre());
            existing.setDescription(input.getDescription());
            existing.setPrix(input.getPrix());
            existing.setPhotos(input.getPhotos());
            existing.setCategorie(input.getCategorie());
            existing.setVille(input.getVille());
            existing.setStatut(input.getStatut());
            return ResponseEntity.ok(catalogueRepo.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam UUID userId) {
        return catalogueRepo.findById(id).map(product -> {
            if (!product.getUser().getId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).<Void>build();
            }
            catalogueRepo.delete(product);
            return ResponseEntity.noContent().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    public record PurchaseRequest(
            boolean produitRecu,
            String codePromo,
            java.math.BigDecimal montantAttendu) {}

    public record PromoQuoteRequest(String codePromo) {}

    public record QuoteResponse(
            java.math.BigDecimal montantInitial,
            java.math.BigDecimal reduction,
            java.math.BigDecimal montantAPayer,
            String codePromo) {}
}
