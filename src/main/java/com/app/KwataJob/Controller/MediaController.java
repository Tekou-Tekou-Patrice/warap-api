package com.app.KwataJob.Controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.app.KwataJob.Service.VideoDurationValidator;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.ProfilRepo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/media")
public class MediaController {
    private final Path uploadDirectory;
    private final VideoDurationValidator videoDurationValidator;
    private final UserRepo userRepo;
    private final ProfilRepo profilRepo;

    public MediaController(@Value("${kwatajob.upload-dir:uploads}") String uploadDir,
                           VideoDurationValidator videoDurationValidator,
                           UserRepo userRepo,
                           ProfilRepo profilRepo) {
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.videoDurationValidator = videoDurationValidator;
        this.userRepo = userRepo;
        this.profilRepo = profilRepo;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestPart("file") MultipartFile file,
                                    @RequestParam String type,
                                    @RequestParam(required = false) UUID userId) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("Le fichier est vide");
        }
        type = type.trim().toUpperCase();
        if (!"PHOTO".equals(type) && !"VIDEO".equals(type)) {
            return ResponseEntity.badRequest().body("Type de média invalide");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType();
        String extension = StringUtils
                .getFilenameExtension(file.getOriginalFilename());
        boolean validByMime = "PHOTO".equals(type)
                ? contentType.startsWith("image/")
                : contentType.startsWith("video/");
        boolean validByExtension = "PHOTO".equals(type)
                ? Set.of("jpg", "jpeg", "png", "gif", "webp", "heic").contains(normalize(extension))
                : Set.of("mp4", "mov", "m4v")
                        .contains(normalize(extension));
        if (!validByMime && !validByExtension) {
            return ResponseEntity.badRequest().body("Le format du fichier ne correspond pas au type choisi");
        }

        String filename = UUID.randomUUID() + (extension == null ? "" : "." + extension.toLowerCase());
        Path savedFile = uploadDirectory.resolve(filename);
        Path publishedFile = savedFile;
        try {
            Files.createDirectories(uploadDirectory);
            Files.copy(file.getInputStream(), savedFile);
            if ("VIDEO".equals(type)) {
                if (userId == null) {
                    Files.deleteIfExists(savedFile);
                    return ResponseEntity.badRequest().body(
                            "Identifiant utilisateur requis pour envoyer une vidéo");
                }
                userRepo.findById(userId)
                        .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
                boolean companyPublisher = profilRepo.findByUserId(userId)
                        .map(profile -> profile.getType()
                                == com.app.KwataJob.Entity.Profil.TypeProfil.ENTREPRISE)
                        .orElse(false);
                long maxDurationSeconds = companyPublisher ? 120 : 60;
                publishedFile = videoDurationValidator.trimIfNeeded(
                        savedFile, maxDurationSeconds);
                if (!publishedFile.equals(savedFile)) Files.deleteIfExists(savedFile);
            }
            boolean videoTrimmed = !publishedFile.equals(savedFile);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "url", "/uploads/" + publishedFile.getFileName(),
                            "videoTrimmed", videoTrimmed));
        } catch (org.springframework.web.server.ResponseStatusException exception) {
            try {
                Files.deleteIfExists(savedFile);
                if (!publishedFile.equals(savedFile)) Files.deleteIfExists(publishedFile);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(savedFile);
                if (!publishedFile.equals(savedFile)) Files.deleteIfExists(publishedFile);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            return ResponseEntity.internalServerError().body("Impossible d'enregistrer le média");
        }
    }

    private String normalize(String extension) {
        return extension == null ? "" : extension.trim().toLowerCase();
    }
}
