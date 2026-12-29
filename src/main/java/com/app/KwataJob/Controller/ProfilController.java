package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Repository.EntrepriseRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/profils")
@RequiredArgsConstructor
public class ProfilController {
    private final ProfilRepo profilRepo;
    private final UserRepo userRepo;
    private final EntrepriseRepo entrepriseRepo;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID userId, @RequestBody Profil profil) {
        return userRepo.findById(userId).map(user -> {
            profil.setId(null);
            profil.setUser(user);
            user.setProfil(profil);
            userRepo.save(user);
            if (profil.getType() == Profil.TypeProfil.ENTREPRISE) {
                Entreprise entreprise = entrepriseRepo.findByUserId(userId).orElseGet(Entreprise::new);
                entreprise.setUserId(userId);
                entreprise.setNom(profil.getNom());
                entreprise.setDescription(profil.getBio());
                entreprise.setVille(profil.getVille());
                entreprise.setSecteur(profil.getSecteur());
                entreprise.setLogoUrl(profil.getPhotoUrl());
                entrepriseRepo.save(entreprise);
            }
            return ResponseEntity.ok(profil);
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Profil> search(@RequestParam(required = false) String ville,
                               @RequestParam(required = false) Double noteMin,
                               @RequestParam(required = false) String query,
                               @RequestParam(required = false) Profil.TypeProfil type) {
        if (query != null && !query.isBlank()) {
            String needle = query.trim().toLowerCase(Locale.ROOT);
            List<Profil> source = type != null ? profilRepo.findByType(type) : profilRepo.findAll();
            return source.stream()
                    .filter(profil -> contains(needle, profil.getNom(), profil.getBio(), profil.getVille(),
                            profil.getQuartier(), profil.getSecteur(), profil.getTelephone(),
                            profil.getTitre(), profil.getCompetences(), profil.getExperience(),
                            profil.getFormation()))
                    .toList();
        }
        if (type != null) return profilRepo.findByType(type);
        if (ville != null && noteMin != null) return profilRepo.findByVilleIgnoreCaseAndNoteMoyenneGreaterThanEqual(ville, noteMin);
        if (ville != null) return profilRepo.findByVilleIgnoreCase(ville);
        return profilRepo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Profil> getById(@PathVariable UUID id) {
        return profilRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/utilisateur/{userId}")
    public ResponseEntity<Profil> byUser(@PathVariable UUID userId) {
        return profilRepo.findByUserId(userId).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Profil> update(@PathVariable UUID id, @RequestBody Profil input) {
        return profilRepo.findById(id).map(existing -> {
            existing.setNom(input.getNom());
            existing.setPhotoUrl(input.getPhotoUrl());
            existing.setBio(input.getBio());
            existing.setVille(input.getVille());
            existing.setQuartier(input.getQuartier());
            if (input.getType() != null) existing.setType(input.getType());
            if (input.getSecteur() != null) existing.setSecteur(input.getSecteur());
            if (input.getTitre() != null) existing.setTitre(input.getTitre());
            if (input.getCompetences() != null) existing.setCompetences(input.getCompetences());
            if (input.getExperience() != null) existing.setExperience(input.getExperience());
            if (input.getFormation() != null) existing.setFormation(input.getFormation());
            if (input.getOuvertAuxMissions() != null) existing.setOuvertAuxMissions(input.getOuvertAuxMissions());
            if (input.getDisponible() != null) existing.setDisponible(input.getDisponible());
            Profil saved = profilRepo.save(existing);
            syncEntreprise(saved);
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    private void syncEntreprise(Profil profil) {
        if (profil.getType() != Profil.TypeProfil.ENTREPRISE || profil.getUser() == null) return;
        UUID userId = profil.getUser().getId();
        Entreprise entreprise = entrepriseRepo.findByUserId(userId).orElseGet(Entreprise::new);
        entreprise.setUserId(userId);
        entreprise.setNom(profil.getNom());
        entreprise.setDescription(profil.getBio());
        entreprise.setVille(profil.getVille());
        entreprise.setSecteur(profil.getSecteur());
        entreprise.setLogoUrl(profil.getPhotoUrl());
        entrepriseRepo.save(entreprise);
    }

    private boolean contains(String needle, String... values) {
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(needle)) return true;
        }
        return false;
    }
}
