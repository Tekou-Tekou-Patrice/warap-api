package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.*;
import com.app.KwataJob.Repository.*;
import com.app.KwataJob.Repository.AchatProduitRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final UserRepo userRepo;
    private final ProfilRepo profilRepo;
    private final CatalogueRepo catalogueRepo;
    private final AnnounceRepo announceRepo;
    private final PublicationRepo publicationRepo;
    private final WalletRepo walletRepo;
    private final EntrepriseRepo entrepriseRepo;
    private final AchatProduitRepo achatProduitRepo;

    @GetMapping("/overview")
    public Overview overview() {
        return new Overview(userRepo.count(), profilRepo.count(), catalogueRepo.count(),
                announceRepo.count(), publicationRepo.count(), walletRepo.count());
    }

    @GetMapping("/users")
    public List<AdminUser> users() {
        return userRepo.findAll().stream()
                .map(user -> new AdminUser(user.getId(), user.getTelephone(), user.isTelephoneVerifie(),
                        user.getProfil() == null ? null : user.getProfil().getNom(),
                        walletRepo.findByUserId(user.getId()).map(Wallet::getSolde).orElse(BigDecimal.ZERO)))
                .toList();
    }

    @GetMapping("/profiles")
    public List<Profil> profiles() { return profilRepo.findAll(); }

    @GetMapping("/entreprises")
    public List<EntrepriseSummary> entreprises() {
        return profilRepo.findByType(Profil.TypeProfil.ENTREPRISE).stream()
                .map(profil -> new EntrepriseSummary(
                        profil.getId(),
                        profil.getNom(),
                        profil.getVille(),
                        profil.getSecteur(),
                        profil.getBio(),
                        profil.getTelephone(),
                        profil.getUserId()))
                .toList();
    }

    @GetMapping("/products")
    public List<Produit> products() { return catalogueRepo.findAll(); }

    @GetMapping("/announces")
    public List<Announce> announces() { return announceRepo.findAll(); }

    @GetMapping("/publications")
    public List<Publication> publications() { return publicationRepo.findAll(); }

    @GetMapping("/wallets")
    public List<Wallet> wallets() { return walletRepo.findAll(); }

    @GetMapping("/achats-produits")
    @Transactional
    public List<ProductPurchaseSummary> productPurchases() {
        return achatProduitRepo.findAllByOrderByCreeLeDesc().stream()
                .map(achat -> new ProductPurchaseSummary(
                        achat.getId(),
                        achat.getProduit().getTitre(),
                        displayName(achat.getAcheteur()),
                        achat.getAcheteur().getTelephone(),
                        achat.getMontant(),
                        displayName(achat.getVendeur()),
                        achat.getVendeur().getTelephone(),
                        achat.isProduitRecu(),
                        achat.getCreeLe()))
                .toList();
    }

    private String displayName(User user) {
        return user.getProfil() == null || user.getProfil().getNom() == null
                ? user.getTelephone() : user.getProfil().getNom();
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable UUID id) {
        if (!userRepo.existsById(id)) return ResponseEntity.notFound().build();
        userRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        if (!catalogueRepo.existsById(id)) return ResponseEntity.notFound().build();
        catalogueRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/announces/{id}")
    public ResponseEntity<Void> deleteAnnounce(@PathVariable UUID id) {
        if (!announceRepo.existsById(id)) return ResponseEntity.notFound().build();
        announceRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/publications/{id}/statut")
    public ResponseEntity<Publication> updatePublicationStatus(
            @PathVariable UUID id, @RequestParam Publication.StatutPublication statut) {
        return publicationRepo.findById(id).map(publication -> {
            publication.setStatut(statut);
            return ResponseEntity.ok(publicationRepo.save(publication));
        }).orElse(ResponseEntity.notFound().build());
    }

    public record Overview(long users, long profiles, long products, long announces,
                           long publications, long wallets) {}

    public record AdminUser(UUID id, String telephone, boolean telephoneVerifie,
                            String nomProfil, BigDecimal soldeWallet) {}

    public record EntrepriseSummary(UUID id, String nom, String ville, String secteur,
                                   String description, String telephone, UUID userId) {}

    public record ProductPurchaseSummary(UUID id, String produit, String nomClient,
                                         String telephoneClient, BigDecimal somme,
                                         String nomVendeur, String telephoneVendeur,
                                         boolean produitRecu, java.time.LocalDateTime creeLe) {}
}
