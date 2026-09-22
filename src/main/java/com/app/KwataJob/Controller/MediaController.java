package com.app.KwataJob.Controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    public MediaController(@Value("${kwatajob.upload-dir:uploads}") String uploadDir) {
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestPart("file") MultipartFile file,
                                    @RequestParam String type) {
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
                : Set.of("mp4", "mov", "m4v", "webm", "avi", "mkv", "3gp", "mpeg", "mpg")
                        .contains(normalize(extension));
        if (!validByMime && !validByExtension) {
            return ResponseEntity.badRequest().body("Le format du fichier ne correspond pas au type choisi");
        }

        String filename = UUID.randomUUID() + (extension == null ? "" : "." + extension.toLowerCase());
        try {
            Files.createDirectories(uploadDirectory);
            Files.copy(file.getInputStream(), uploadDirectory.resolve(filename));
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("url", "/uploads/" + filename));
        } catch (IOException exception) {
            return ResponseEntity.internalServerError().body("Impossible d'enregistrer le média");
        }
    }

    private String normalize(String extension) {
        return extension == null ? "" : extension.trim().toLowerCase();
    }
}
