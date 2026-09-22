package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Entreprise;
import com.app.KwataJob.Repository.EntrepriseRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/entreprises")
@RequiredArgsConstructor
public class EntrepriseController {
    private final EntrepriseRepo entrepriseRepo;

    @GetMapping
    public List<Entreprise> search(@RequestParam(defaultValue = "") String query) {
        return query.isBlank() ? entrepriseRepo.findAll() : entrepriseRepo.search(query.trim());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Entreprise> get(@PathVariable UUID id) {
        return entrepriseRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
