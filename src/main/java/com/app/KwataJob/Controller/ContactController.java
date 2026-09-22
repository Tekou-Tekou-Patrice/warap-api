package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.ContactMessage;
import com.app.KwataJob.Repository.ContactMessageRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contact")
@RequiredArgsConstructor
public class ContactController {
    private final ContactMessageRepo contactMessageRepo;

    @PostMapping
    public ResponseEntity<ContactMessage> create(@RequestBody ContactMessage message) {
        message.setId(null);
        return ResponseEntity.ok(contactMessageRepo.save(message));
    }
}
