package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Conversation;
import com.app.KwataJob.Repository.ConversationRepo;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conversations")
@RequiredArgsConstructor
public class ConversationController {
    private final ConversationRepo conversationRepo;
    private final UserRepo userRepo;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID expediteurId, @RequestParam UUID destinataireId,
                                    @RequestBody Conversation conversation) {
        return userRepo.findById(expediteurId).flatMap(expediteur ->
                userRepo.findById(destinataireId).map(destinataire -> {
                    conversation.setId(null);
                    conversation.setExpediteur(expediteur);
                    conversation.setDestinataire(destinataire);
                    return ResponseEntity.ok(conversationRepo.save(conversation));
                })).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/utilisateur/{userId}")
    public List<Conversation> byUser(@PathVariable UUID userId) {
        return conversationRepo.findByExpediteurIdOrDestinataireIdOrderByCreeLeDesc(userId, userId);
    }
}
