package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Signalement;
import com.app.KwataJob.Repository.SignalementRepo;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/signalements")
@RequiredArgsConstructor
public class SignalementController {
    private final SignalementRepo signalementRepo;
    private final UserRepo userRepo;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID auteurId, @RequestBody Signalement signalement) {
        return userRepo.findById(auteurId).map(auteur -> {
            signalement.setId(null);
            signalement.setAuteur(auteur);
            return ResponseEntity.ok(signalementRepo.save(signalement));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Signalement> open(@RequestParam(defaultValue = "OUVERT") Signalement.StatutSignalement statut) {
        return signalementRepo.findByStatutOrderByCreeLeAsc(statut);
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<Signalement> updateStatus(@PathVariable UUID id,
                                                     @RequestParam Signalement.StatutSignalement statut) {
        return signalementRepo.findById(id).map(signalement -> {
            signalement.setStatut(statut);
            return ResponseEntity.ok(signalementRepo.save(signalement));
        }).orElse(ResponseEntity.notFound().build());
    }
}
