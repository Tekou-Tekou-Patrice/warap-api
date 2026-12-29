package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.PromoCodeService;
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
    private final ProfilRepo profilRepo;
    private final PasswordService passwordService;
    private final WalletService walletService;
    private final PromoCodeService promoCodeService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        String telephone = normalizeTelephone(request.telephone());
        if (userRepo.existsByTelephone(telephone)) {
            return ResponseEntity.badRequest().body("Ce numéro est déjà utilisé");
        }

        User user = new User();
        user.setTelephone(telephone);
        user.setMotDePasseHash(passwordService.encode(request.motDePasse()));
        user.setRole(User.Role.USER);
        user.setPromoCode(promoCodeService.generateUniqueCode());
        User saved = userRepo.save(user);
        walletService.createForUser(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody RegisterRequest request) {
        return userRepo.findByTelephone(normalizeTelephone(request.telephone())).map(user -> {
            if (!passwordService.matchesAndUpgrade(user, request.motDePasse())) {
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

    @GetMapping("/{id}/code-promo")
    public ResponseEntity<PromoCodeResponse> getPromoCode(@PathVariable UUID id) {
        return userRepo.findById(id).map(user -> {
            if (profilRepo.findByUserId(id)
                    .map(profile -> profile.getType() == Profil.TypeProfil.ENTREPRISE)
                    .orElse(false)) {
                return ResponseEntity.ok(new PromoCodeResponse(null));
            }
            if (user.getPromoCode() == null || user.getPromoCode().isBlank()) {
                user.setPromoCode(promoCodeService.generateUniqueCode());
                userRepo.save(user);
            }
            return ResponseEntity.ok(new PromoCodeResponse(user.getPromoCode()));
        }).orElse(ResponseEntity.notFound().build());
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

    private String normalizeTelephone(String input) {
        String value = input == null ? "" : input.replaceAll("[\\s().-]", "");
        if (value.startsWith("+237")) {
            value = value.substring(4);
            if (value.matches("6\\d{8}")) return value;
        } else if (value.startsWith("237")) {
            String nationalNumber = value.substring(3);
            if (nationalNumber.matches("6\\d{8}")) return nationalNumber;
        } else if (value.matches("6\\d{8}")) {
            return value;
        }

        if (!value.matches("\\+[1-9]\\d{7,14}")) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Saisissez un numéro valide avec son indicatif international");
        }
        return value;
    }
    public record RegisterRequest(@NotBlank String telephone, @NotBlank String motDePasse) {}
    public record PromoCodeResponse(String codePromo) {}
}
