package com.app.KwataJob.Config;

import com.app.KwataJob.Entity.PlatformSettings;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.PasswordService;
import com.app.KwataJob.Service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Configuration
@RequiredArgsConstructor
public class AdminBootstrapConfig {
    private final UserRepo userRepo;
    private final PlatformSettingsRepo settingsRepo;
    private final PasswordService passwordService;
    private final WalletService walletService;

    @Value("${kwatajob.admin.telephone:}")
    private String adminTelephone;

    @Value("${kwatajob.admin.password:}")
    private String adminPassword;

    @Bean
    CommandLineRunner bootstrapAdmin() {
        return args -> {
            if (adminTelephone == null || adminTelephone.isBlank()
                    || adminPassword == null || adminPassword.isBlank()) {
                return;
            }

            User admin = userRepo.findByTelephone(adminTelephone.trim()).orElseGet(() -> {
                User created = new User();
                created.setTelephone(adminTelephone.trim());
                created.setMotDePasseHash(passwordService.encode(adminPassword));
                created.setRole(User.Role.ADMIN);
                return userRepo.save(created);
            });

            final UUID adminId = admin.getId();
            userRepo.findAll().stream()
                    .filter(user -> user.getId() != null && !user.getId().equals(adminId))
                    .filter(user -> user.getRole() == User.Role.ADMIN)
                    .forEach(user -> {
                        user.setRole(User.Role.USER);
                        userRepo.save(user);
                    });

            if (admin.getRole() != User.Role.ADMIN) {
                admin.setRole(User.Role.ADMIN);
                admin = userRepo.save(admin);
            }
            walletService.createForUser(admin);

            PlatformSettings settings = settingsRepo.findById(1L)
                    .orElseGet(() -> {
                        PlatformSettings created = new PlatformSettings();
                        created.setId(1L);
                        return created;
                    });
            if (admin.getId() != null && !admin.getId().equals(settings.getAdminUserId())) {
                settings.setAdminUserId(admin.getId());
                settingsRepo.save(settings);
            }

            System.out.println("Compte ADMIN prêt.");
        };
    }
}
