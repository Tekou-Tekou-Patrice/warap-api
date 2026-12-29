package com.app.KwataJob.Controller;

import com.app.KwataJob.Entity.AchatProduit;
import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.Publication;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.AchatProduitRepo;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.PublicationRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Service.AdminAccessService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class AdminAnalyticsController {
	private final AdminAccessService adminAccess;
	private final UserRepo users;
	private final CatalogueRepo products;
	private final AchatProduitRepo purchases;
	private final PublicationRepo publications;
	@Value("${kwatajob.integration.rise-api-key:}")
	private String riseIntegrationKey;

	public AdminAnalyticsController(
			AdminAccessService adminAccess,
			UserRepo users,
			CatalogueRepo products,
			AchatProduitRepo purchases,
			PublicationRepo publications) {
		this.adminAccess = adminAccess;
		this.users = users;
		this.products = products;
		this.purchases = purchases;
		this.publications = publications;
	}

	@GetMapping("/analytics")
	@Transactional(readOnly = true)
	public AdminAnalytics analytics(
			@RequestHeader("X-Admin-User-Id") UUID adminUserId,
			@RequestHeader("X-Admin-Password") String adminPassword) {
		adminAccess.requireAdmin(adminUserId, adminPassword);
		return analyticsData();
	}

	@GetMapping("/integration/analytics")
	@Transactional(readOnly = true)
	public AdminAnalytics analyticsForRise(
			@RequestHeader("X-Integration-Key") String integrationKey) {
		if (riseIntegrationKey == null || riseIntegrationKey.isBlank()) {
			throw new ResponseStatusException(
					HttpStatus.SERVICE_UNAVAILABLE, "Integration RiseSaas non configurée");
		}
		if (integrationKey == null || !MessageDigest.isEqual(
				riseIntegrationKey.getBytes(StandardCharsets.UTF_8),
				integrationKey.getBytes(StandardCharsets.UTF_8))) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
		}
		return analyticsData();
	}

	private AdminAnalytics analyticsData() {
		List<AchatProduit> purchaseRows = purchases.findAll();
		Map<UUID, Long> purchasesByProduct = purchaseRows.stream()
				.collect(Collectors.groupingBy(
						purchase -> purchase.getProduit().getId(), Collectors.counting()));
		List<AdminUser> userRows = users.findAll().stream()
				.map(user -> new AdminUser(
						displayName(user),
						user.getTelephone(),
						user.getEmail(),
						user.getCreeLe()))
				.toList();
		List<AdminProduct> productRows = products.findAllByOrderByVuesCountDesc().stream()
				.map(product -> new AdminProduct(
						product.getTitre(),
						displayName(product.getUser()),
						product.getCategorie(),
						product.getPrix() == null ? null : BigDecimal.valueOf(product.getPrix()),
						product.getVuesCount(),
						purchasesByProduct.getOrDefault(product.getId(), 0L),
						product.getStatut().name(),
						product.getCreeLe()))
				.toList();
		List<AdminPublication> publicationRows = publications.findAll().stream()
				.sorted((left, right) -> Long.compare(right.getVuesCount(), left.getVuesCount()))
				.map(publication -> new AdminPublication(
						publication.getType().name(),
						publication.getDescription(),
						displayName(publication.getAuteur()),
						publication.getVuesCount(),
						publication.getLikesCount(),
						publication.getPartagesCount(),
						publication.getCreeLe()))
				.toList();
		return new AdminAnalytics(userRows, productRows, publicationRows, purchaseRows.size());
	}

	private String displayName(User user) {
		if (user.getProfil() != null && user.getProfil().getNom() != null
				&& !user.getProfil().getNom().isBlank()) {
			return user.getProfil().getNom();
		}
		return "Utilisateur";
	}

	public record AdminAnalytics(
			List<AdminUser> users,
			List<AdminProduct> products,
			List<AdminPublication> publications,
			long purchases) {}

	public record AdminUser(
			String name,
			String phone,
			String email,
			LocalDateTime registeredAt) {}

	public record AdminProduct(
			String title,
			String seller,
			String category,
			BigDecimal price,
			long views,
			long purchases,
			String status,
			LocalDateTime createdAt) {}

	public record AdminPublication(
			String type,
			String description,
			String author,
			long views,
			long likes,
			long shares,
			LocalDateTime createdAt) {}
}
