package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Announce;
import com.app.KwataJob.Repository.AnnounceRepo;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/besoins")
@RequiredArgsConstructor
public class AnnounceController {
    private final AnnounceRepo announceRepo;
    private final UserRepo userRepo;
    private final com.app.KwataJob.Service.FeatureAccessService featureAccessService;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID userId, @RequestBody Announce announce) {
        return userRepo.findById(userId).map(user -> {
            featureAccessService.checkNeed(userId);
            announce.setId(null);
            announce.setUser(user);
            announce.setType(Announce.TypeAnnounce.BESOIN);
            return ResponseEntity.status(HttpStatus.CREATED).body(announceRepo.save(announce));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Announce> search(@RequestParam(required = false) String metier,
                                 @RequestParam(required = false) String ville) {
        List<Announce> announces = new ArrayList<>(announceRepo.findByTypeAndStatut(
                Announce.TypeAnnounce.BESOIN, Announce.StatutAnnounce.OUVERT));
        String job = normalize(metier);
        String city = normalize(ville);
        if (!job.isEmpty() || !city.isEmpty()) {
            announces.removeIf(item -> {
                boolean jobOk = job.isEmpty() || contains(item.getMetier(), job)
                        || contains(item.getTitre(), job)
                        || contains(item.getDescription(), job);
                boolean cityOk = city.isEmpty() || contains(item.getVille(), city)
                        || contains(item.getQuartier(), city);
                return !(jobOk && cityOk);
            });
        }
        announces.sort((left, right) -> {
            int rank = Integer.compare(priority(left), priority(right));
            if (rank != 0) return rank;
            LocalDateTime leftDate = left.getCreeLe();
            LocalDateTime rightDate = right.getCreeLe();
            if (leftDate == null || rightDate == null) return 0;
            return rightDate.compareTo(leftDate);
        });
        return announces;
    }

    private int priority(Announce item) {
        if (item.isBaraDuJour()) return 0;
        if ("HAUTE".equalsIgnoreCase(item.getUrgence())) return 1;
        return 2;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Announce> getById(@PathVariable UUID id) {
        return announceRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/utilisateur/{userId}")
    public List<Announce> byUser(@PathVariable UUID userId) {
        return announceRepo.findByUserId(userId);
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<Announce> updateStatus(@PathVariable UUID id,
                                                  @RequestParam Announce.StatutAnnounce statut) {
        return announceRepo.findById(id).map(announce -> {
            announce.setStatut(statut);
            return ResponseEntity.ok(announceRepo.save(announce));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam UUID userId) {
        return announceRepo.findById(id).map(announce -> {
            if (!announce.getUser().getId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).<Void>build();
            }
            announceRepo.delete(announce);
            return ResponseEntity.noContent().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }
}
