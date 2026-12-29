package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.Publication;
import com.app.KwataJob.Entity.PublicationLike;
import com.app.KwataJob.Repository.PublicationLikeRepo;
import com.app.KwataJob.Repository.PublicationRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import lombok.RequiredArgsConstructor;
import com.app.KwataJob.Service.SubscriptionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/publications")
@RequiredArgsConstructor
public class PublicationController {
    private final PublicationRepo publicationRepo;
    private final SubscriptionService subscriptionService;
    private final PublicationLikeRepo publicationLikeRepo;
    private final UserRepo userRepo;
    private final ProfilRepo profilRepo;
    private final com.app.KwataJob.Service.FeatureAccessService featureAccessService;
    private final com.app.KwataJob.Service.VideoDurationValidator videoDurationValidator;

    @PostMapping
    public ResponseEntity<?> create(@RequestParam UUID auteurId, @RequestBody Publication publication) {
        return userRepo.findById(auteurId).map(auteur -> {
            if (publication.getType() == Publication.TypePublication.VIDEO) {
                boolean companyPublisher = profilRepo.findByUserId(auteurId)
                        .map(profile -> profile.getType()
                                == com.app.KwataJob.Entity.Profil.TypeProfil.ENTREPRISE)
                        .orElse(false);
                videoDurationValidator.validatePublicationUrl(
                        publication.getMediaUrl(), companyPublisher);
            }
            featureAccessService.checkPublication(auteurId, publication.getType().name());
            publication.setId(null);
            publication.setAuteur(auteur);
            Publication saved = publicationRepo.save(publication);
            if (publication.getType() == Publication.TypePublication.VIDEO) {
                subscriptionService.consumeVideo(auteurId);
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/feed")
    public List<Publication> feed() {
        publicationRepo.findAll().stream()
                .map(publication -> publication.getAuteur().getId())
                .distinct()
                .forEach(subscriptionService::deactivateExpiredVideos);
        return publicationRepo.findByStatutOrderByCreeLeDesc(Publication.StatutPublication.VISIBLE);
    }

    @GetMapping("/quota")
    public VideoQuota quota(@RequestParam UUID userId) {
        long used = publicationRepo.countByAuteurIdAndType(
                userId, Publication.TypePublication.VIDEO);
        long remaining = Math.max(0, 5 - used);
        return new VideoQuota(used, remaining, remaining > 0 || subscriptionService.canPublishVideo(userId));
    }

    @GetMapping("/auteur/{auteurId}")
    public List<Publication> byAuteur(@PathVariable UUID auteurId) {
        subscriptionService.deactivateExpiredVideos(auteurId);
        return publicationRepo.findByAuteurIdOrderByCreeLeDesc(auteurId);
    }

    @GetMapping("/auteur/{auteurId}/videos/actives")
    public List<Publication> activeVideos(@PathVariable UUID auteurId) {
        subscriptionService.deactivateExpiredVideos(auteurId);
        return publicationRepo.findByAuteurIdAndTypeAndStatutOrderByCreeLeDesc(
                auteurId, Publication.TypePublication.VIDEO,
                Publication.StatutPublication.VISIBLE);
    }

    @GetMapping("/auteur/{auteurId}/videos/inactives")
    public List<Publication> inactiveVideos(@PathVariable UUID auteurId) {
        subscriptionService.deactivateExpiredVideos(auteurId);
        return publicationRepo.findByAuteurIdAndTypeAndStatutOrderByCreeLeDesc(
                auteurId, Publication.TypePublication.VIDEO,
                Publication.StatutPublication.MASQUEE);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Publication> getById(@PathVariable UUID id) {
        return publicationRepo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @RequestParam UUID userId) {
        return publicationRepo.findById(id).map(publication -> {
            if (!publication.getAuteur().getId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).<Void>build();
            }
            publicationRepo.delete(publication);
            return ResponseEntity.noContent().<Void>build();
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/like")
    public ResponseEntity<?> toggleLike(@PathVariable UUID id, @RequestParam UUID userId) {
        var publication = publicationRepo.findById(id);
        var user = userRepo.findById(userId);
        if (publication.isEmpty() || user.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        var existing = publicationLikeRepo.findByPublicationIdAndUserId(id, userId);
        boolean liked;
        if (existing == null) {
            PublicationLike like = new PublicationLike();
            like.setPublication(publication.get());
            like.setUser(user.get());
            publicationLikeRepo.save(like);
            liked = true;
        } else {
            publicationLikeRepo.delete(existing);
            liked = false;
        }

        long count = publicationLikeRepo.countByPublicationId(id);
        publication.get().setLikesCount(count);
        publicationRepo.save(publication.get());
        return ResponseEntity.ok(new LikeResponse(liked, count));
    }

    @PostMapping("/{id}/vue")
    public ResponseEntity<Map<String, Long>> view(@PathVariable UUID id) {
        return publicationRepo.findById(id).map(publication -> {
            publication.setVuesCount(publication.getVuesCount() + 1);
            publicationRepo.save(publication);
            return ResponseEntity.ok(Map.of("vuesCount", publication.getVuesCount()));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/partage")
    public ResponseEntity<Map<String, Long>> share(@PathVariable UUID id) {
        return publicationRepo.findById(id).map(publication -> {
            publication.setPartagesCount(publication.getPartagesCount() + 1);
            publicationRepo.save(publication);
            return ResponseEntity.ok(Map.of("partagesCount", publication.getPartagesCount()));
        }).orElse(ResponseEntity.notFound().build());
    }

    public record LikeResponse(boolean liked, long likesCount) {}
    public record VideoQuota(long used, long remaining, boolean allowed) {}

}
