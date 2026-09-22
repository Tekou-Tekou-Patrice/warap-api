package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Mission;
import com.app.KwataJob.Repository.MissionRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/missions")
@RequiredArgsConstructor
public class MissionController {
    private final MissionRepo missionRepo;

    @PostMapping
    public ResponseEntity<Mission> create(@RequestBody Mission mission) {
        mission.setId(null);
        return ResponseEntity.ok(missionRepo.save(mission));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Mission> getById(@PathVariable UUID id) {
        return missionRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/utilisateur/{userId}")
    public List<Mission> byUser(@PathVariable UUID userId) {
        return missionRepo.findByClientIdOrTravailleurId(userId, userId);
    }

    @PutMapping("/{id}/statut")
    public ResponseEntity<Mission> updateStatus(@PathVariable UUID id,
                                                 @RequestParam Mission.StatutMission statut) {
        return missionRepo.findById(id).map(mission -> {
            mission.setStatut(statut);
            return ResponseEntity.ok(missionRepo.save(mission));
        }).orElse(ResponseEntity.notFound().build());
    }
}
