package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Commentaire;
import com.app.KwataJob.Repository.CommentaireRepo;
import com.app.KwataJob.Repository.PublicationRepo;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/commentaires")
@RequiredArgsConstructor
public class CommentaireController {
    private final CommentaireRepo commentaireRepo;
    private final PublicationRepo publicationRepo;
    private final UserRepo userRepo;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID publicationId, @RequestParam UUID auteurId,
                                    @RequestBody Commentaire commentaire) {
        return publicationRepo.findById(publicationId).flatMap(publication ->
                userRepo.findById(auteurId).map(auteur -> {
                    commentaire.setId(null);
                    commentaire.setPublication(publication);
                    commentaire.setAuteur(auteur);
                    publication.setCommentairesCount(publication.getCommentairesCount() + 1);
                    publicationRepo.save(publication);
                    return ResponseEntity.ok(commentaireRepo.save(commentaire));
                })).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/publication/{publicationId}")
    public List<Commentaire> byPublication(@PathVariable UUID publicationId) {
        return commentaireRepo.findByPublicationIdOrderByCreeLeAsc(publicationId);
    }
}
