package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Repository.EntrepriseRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/entreprises")
@RequiredArgsConstructor
public class EntrepriseController {
    private final EntrepriseRepo entrepriseRepo;

    @GetMapping
    public List<Entreprise> search(@RequestParam(defaultValue = "") String query) {
        List<Entreprise> entreprises = entrepriseRepo.findAll();
        if (query.isBlank()) return entreprises;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        return entreprises.stream()
                .filter(entreprise -> contains(needle, entreprise.getNom(), entreprise.getDescription(),
                        entreprise.getVille(), entreprise.getSecteur(), entreprise.getSlogan(),
                        entreprise.getSpecialites(), entreprise.getTaille()))
                .toList();
    }

    @GetMapping("/utilisateur/{userId}")
    public ResponseEntity<Entreprise> byUser(@PathVariable UUID userId) {
        return entrepriseRepo.findByUserId(userId).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/utilisateur/{userId}")
    public ResponseEntity<Entreprise> upsert(@PathVariable UUID userId, @RequestBody Entreprise input) {
        Entreprise existing = entrepriseRepo.findByUserId(userId).orElseGet(Entreprise::new);
        existing.setUserId(userId);
        if (input.getNom() != null) existing.setNom(input.getNom());
        if (input.getDescription() != null) existing.setDescription(input.getDescription());
        if (input.getVille() != null) existing.setVille(input.getVille());
        if (input.getSecteur() != null) existing.setSecteur(input.getSecteur());
        if (input.getLogoUrl() != null) existing.setLogoUrl(input.getLogoUrl());
        if (input.getSlogan() != null) existing.setSlogan(input.getSlogan());
        if (input.getTaille() != null) existing.setTaille(input.getTaille());
        if (input.getSiteWeb() != null) existing.setSiteWeb(input.getSiteWeb());
        if (input.getAnneeCreation() != null) existing.setAnneeCreation(input.getAnneeCreation());
        if (input.getSpecialites() != null) existing.setSpecialites(input.getSpecialites());
        return ResponseEntity.ok(entrepriseRepo.save(existing));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Entreprise> get(@PathVariable UUID id) {
        return entrepriseRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean contains(String needle, String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }
        return false;
    }
}
