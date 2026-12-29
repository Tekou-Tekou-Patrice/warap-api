package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Announce;
import com.app.KwataJob.Entity.Candidature;
import com.app.KwataJob.Repository.AnnounceRepo;
import com.app.KwataJob.Repository.CandidatureRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.AppNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureController {
    private final CandidatureRepo candidatureRepo;
    private final AnnounceRepo announceRepo;
    private final UserRepo userRepo;
    private final AppNotificationService notificationService;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID besoinId, @RequestParam UUID travailleurId,
                                    @RequestBody Candidature candidature) {
        return announceRepo.findById(besoinId).flatMap(besoin ->
                userRepo.findById(travailleurId).map(travailleur -> {
                    if (besoin.getStatut() != Announce.StatutAnnounce.OUVERT) {
                        return ResponseEntity.badRequest().body("Ce besoin n'est plus ouvert");
                    }
                    candidature.setId(null);
                    candidature.setBesoin(besoin);
                    candidature.setTravailleur(travailleur);
                    Candidature saved = candidatureRepo.save(candidature);
                    notificationService.create(
                            besoin.getUser().getId(),
                            "CANDIDATURE",
                            "Nouvelle candidature",
                            "Un membre a répondu à votre besoin « " + besoin.getTitre() + " ».",
                            Map.of(
                                    "candidatureId", saved.getId().toString(),
                                    "besoinId", besoin.getId().toString()));
                    return ResponseEntity.status(HttpStatus.CREATED).body(saved);
                })).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/besoin/{besoinId}")
    public List<Candidature> byBesoin(@PathVariable UUID besoinId) {
        return candidatureRepo.findByBesoinId(besoinId);
    }

    @GetMapping("/travailleur/{travailleurId}")
    public List<Candidature> byTravailleur(@PathVariable UUID travailleurId) {
        return candidatureRepo.findByTravailleurId(travailleurId);
    }

    @GetMapping("/travailleur/{travailleurId}/resume")
    public List<Map<String, Object>> byTravailleurResume(@PathVariable UUID travailleurId) {
        return candidatureRepo.findByTravailleurId(travailleurId).stream().map(application -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", application.getId());
            item.put("besoinId", application.besoinId());
            item.put("besoinTitre", application.besoinTitre());
            item.put("devis", application.getDevis());
            item.put("message", application.getMessage());
            item.put("statut", application.getStatut());
            item.put("creeLe", application.getCreeLe());
            return item;
        }).toList();
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<Candidature> updateStatus(@PathVariable UUID id,
                                                     @RequestParam Candidature.StatutCandidature statut) {
        return candidatureRepo.findById(id).map(candidature -> {
            candidature.setStatut(statut);
            Candidature saved = candidatureRepo.save(candidature);
            notificationService.create(
                    saved.getTravailleur().getId(),
                    "CANDIDATURE_STATUS",
                    "Mise à jour de candidature",
                    "Le statut de votre candidature pour « "
                            + saved.besoinTitre() + " » a changé : "
                            + statut.name() + ".",
                    Map.of(
                            "candidatureId", saved.getId().toString(),
                            "besoinId", saved.besoinId().toString(),
                            "statut", statut.name()));
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }
}
