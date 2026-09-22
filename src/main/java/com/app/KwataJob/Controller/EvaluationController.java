package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Evaluation;
import com.app.KwataJob.Repository.EvaluationRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/evaluations")
@RequiredArgsConstructor
public class EvaluationController {
    private final EvaluationRepo evaluationRepo;

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Evaluation evaluation) {
        if (evaluation.getNote() < 1 || evaluation.getNote() > 5) {
            return ResponseEntity.badRequest().body("La note doit être comprise entre 1 et 5");
        }
        if (evaluation.getMission() == null || evaluation.getAuteur() == null) {
            return ResponseEntity.badRequest().body("La mission et l'auteur sont obligatoires");
        }
        UUID missionId = evaluation.getMission().getId();
        UUID auteurId = evaluation.getAuteur().getId();
        if (evaluationRepo.existsByMissionIdAndAuteurId(missionId, auteurId)) {
            return ResponseEntity.badRequest().body("Cette mission a déjà été évaluée par cet utilisateur");
        }
        evaluation.setId(null);
        return ResponseEntity.ok(evaluationRepo.save(evaluation));
    }
}
