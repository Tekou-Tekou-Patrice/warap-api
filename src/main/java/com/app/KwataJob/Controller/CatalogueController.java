package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/produits")
@RequiredArgsConstructor
public class CatalogueController {
    private final CatalogueRepo catalogueRepo;
    private final UserRepo userRepo;
    private final com.app.KwataJob.Service.FeatureAccessService featureAccessService;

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
        if (ville != null) return catalogueRepo.findByVilleIgnoreCase(ville);
        if (categorie != null) return catalogueRepo.findByCategorieIgnoreCase(categorie);
        return catalogueRepo.findByStatut(Produit.StatutProduit.ACTIF);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Produit> getById(@PathVariable UUID id) {
        return catalogueRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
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
}
