package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.WalletService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserRepo userRepo;
    private final WalletService walletService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        if (userRepo.existsByTelephone(request.telephone())) {
            return ResponseEntity.badRequest().body("Ce numéro est déjà utilisé");
        }

        User user = new User();
        user.setTelephone(request.telephone());
        user.setMotDePasseHash(request.motDePasse());
        user.setRole(User.Role.USER);
        User saved = userRepo.save(user);
        walletService.createForUser(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody RegisterRequest request) {
        return userRepo.findByTelephone(request.telephone()).map(user -> {
            if (!user.getMotDePasseHash().equals(request.motDePasse())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Téléphone ou mot de passe incorrect");
            }
            return ResponseEntity.ok(user);
        }).orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Téléphone ou mot de passe incorrect"));
    }

    @GetMapping
    public List<User> getAll() {
        return userRepo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getById(@PathVariable UUID id) {
        return userRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<User> update(@PathVariable UUID id, @RequestBody User input) {
        return userRepo.findById(id).map(existing -> {
            existing.setTelephoneVerifie(input.isTelephoneVerifie());
            existing.setCompetences(input.getCompetences());
            return ResponseEntity.ok(userRepo.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        if (!userRepo.existsById(id)) return ResponseEntity.notFound().build();
        userRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    public record RegisterRequest(@NotBlank String telephone, @NotBlank String motDePasse) {}
}
