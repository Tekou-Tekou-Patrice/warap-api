package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.DevicePushToken;
import com.app.KwataJob.Repository.DevicePushTokenRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.AppNotificationService;
import com.app.KwataJob.Service.PasswordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class AppNotificationController {
    private final AppNotificationService notificationService;
    private final PasswordService passwordService;
    private final DevicePushTokenRepo tokenRepo;
    private final UserRepo userRepo;

    public AppNotificationController(
            AppNotificationService notificationService,
            PasswordService passwordService,
            DevicePushTokenRepo tokenRepo,
            UserRepo userRepo) {
        this.notificationService = notificationService;
        this.passwordService = passwordService;
        this.tokenRepo = tokenRepo;
        this.userRepo = userRepo;
    }

    @GetMapping("/utilisateur/{userId}")
    public List<AppNotificationService.NotificationView> notifications(
            @PathVariable UUID userId) {
        return notificationService.forUser(userId);
    }

    @PutMapping("/utilisateur/{userId}/{notificationId}/lue")
    public AppNotificationService.NotificationView markRead(
            @PathVariable UUID userId, @PathVariable UUID notificationId) {
        return notificationService.markRead(userId, notificationId);
    }

    @PostMapping("/utilisateur/{userId}/appareil")
    @ResponseStatus(HttpStatus.CREATED)
    public void registerDevice(
            @PathVariable UUID userId,
            @RequestHeader(value = "X-Wallet-Password", required = false) String password,
            @Valid @RequestBody DeviceTokenRequest request) {
        passwordService.verifyWalletPassword(userId, password);
        saveToken(userId, request.token(), request.platform());
    }

    @PutMapping("/utilisateur/{userId}/appareil")
    public void refreshDeviceToken(
            @PathVariable UUID userId,
            @Valid @RequestBody RefreshTokenRequest request) {
        DevicePushToken current = tokenRepo.findByToken(request.ancienToken())
                .filter(token -> token.getUser().getId().equals(userId))
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Appareil non enregistré"));
        tokenRepo.delete(current);
        saveToken(userId, request.nouveauToken(), request.platform());
    }

    private void saveToken(UUID userId, String token, String platform) {
        if (!userRepo.existsById(userId)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Utilisateur introuvable");
        }
        DevicePushToken device = tokenRepo.findByToken(token)
                .orElseGet(DevicePushToken::new);
        device.setUser(userRepo.getReferenceById(userId));
        device.setToken(token);
        device.setPlatform(platform.toUpperCase());
        tokenRepo.save(device);
    }

    public record DeviceTokenRequest(
            @NotBlank String token,
            @NotBlank String platform) {}

    public record RefreshTokenRequest(
            @NotBlank String ancienToken,
            @NotBlank String nouveauToken,
            @NotBlank String platform) {}
}
