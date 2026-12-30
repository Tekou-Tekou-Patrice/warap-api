package com.app.KwataJob;

import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.Profil;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.CatalogueRepo;
import com.app.KwataJob.Repository.ProfilRepo;
import com.app.KwataJob.Repository.UserRepo;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class KwataJobApplicationTests {

	@Autowired
	private CatalogueRepo catalogueRepo;

	@Autowired
	private EntityManager entityManager;

	@Autowired
	private UserRepo userRepo;

	@Autowired
	private ProfilRepo profilRepo;

	@Test
	void contextLoads() {
	}

	@Test
	@Transactional
	void findByIdForUpdateLocksAndLoadsProductUsingMariaDbCompatibleSql() {
		User seller = new User();
		seller.setTelephone("test-" + UUID.randomUUID());
		seller.setMotDePasseHash("hash");
		entityManager.persist(seller);

		Produit product = new Produit();
		product.setUser(seller);
		product.setTitre("Produit test");
		product.setPrix(1000.0);
		entityManager.persist(product);
		entityManager.flush();
		entityManager.clear();

		Produit lockedProduct = catalogueRepo.findByIdForUpdate(product.getId()).orElseThrow();

		assertEquals(product.getId(), lockedProduct.getId());
		assertEquals(seller.getId(), lockedProduct.getUser().getId());
	}

	@Test
	void userAndProfileQueriesFetchLazyRelationsBeforeResponses() {
		User savedUser = saveUserWithProfile();

		User loadedUser = userRepo.findById(savedUser.getId()).orElseThrow();
		User loadedByTelephone = userRepo.findByTelephone(savedUser.getTelephone()).orElseThrow();
		User adminUser = userRepo.findAll().stream()
				.filter(candidate -> candidate.getId().equals(savedUser.getId()))
				.findFirst()
				.orElseThrow();
		Profil loadedProfile = profilRepo.findByUserId(savedUser.getId()).orElseThrow();
		Profil loadedById = profilRepo.findById(loadedProfile.getId()).orElseThrow();
		Profil adminProfile = profilRepo.findAll().stream()
				.filter(candidate -> candidate.getId().equals(loadedProfile.getId()))
				.findFirst()
				.orElseThrow();

		assertTrue(Hibernate.isInitialized(loadedUser.getCompetences()));
		assertTrue(Hibernate.isInitialized(loadedUser.getProfil()));
		assertTrue(Hibernate.isInitialized(loadedByTelephone.getCompetences()));
		assertTrue(Hibernate.isInitialized(adminUser.getProfil()));
		assertTrue(Hibernate.isInitialized(loadedProfile.getUser()));
		assertTrue(Hibernate.isInitialized(loadedById.getUser()));
		assertTrue(Hibernate.isInitialized(adminProfile.getUser()));
	}

	@Test
	void productResponsesSerializePhotosAndSellerAfterRepositorySessionCloses() {
		User seller = saveUserWithProfile();
		Produit product = new Produit();
		product.setUser(seller);
		product.setTitre("Produit serialization test");
		product.setPhotos(List.of("photo-test.jpg"));
		Produit savedProduct = catalogueRepo.saveAndFlush(product);

		Produit loadedById = catalogueRepo.findById(savedProduct.getId()).orElseThrow();
		Produit loadedForCatalog = catalogueRepo.findByStatut(Produit.StatutProduit.ACTIF)
				.stream()
				.filter(candidate -> candidate.getId().equals(savedProduct.getId()))
				.findFirst()
				.orElseThrow();
		Produit loadedForAdmin = catalogueRepo.findAll().stream()
				.filter(candidate -> candidate.getId().equals(savedProduct.getId()))
				.findFirst()
				.orElseThrow();

		assertTrue(Hibernate.isInitialized(loadedById.getPhotos()));
		assertTrue(Hibernate.isInitialized(loadedById.getUser()));
		assertTrue(Hibernate.isInitialized(loadedById.getUser().getProfil()));
		assertTrue(Hibernate.isInitialized(loadedForCatalog.getPhotos()));
		assertTrue(Hibernate.isInitialized(loadedForCatalog.getUser().getProfil()));
		assertTrue(Hibernate.isInitialized(loadedForAdmin.getPhotos()));
		assertTrue(Hibernate.isInitialized(loadedForAdmin.getUser().getProfil()));
	}

	private User saveUserWithProfile() {
		User user = new User();
		user.setTelephone("test-" + UUID.randomUUID());
		user.setMotDePasseHash("hash");
		user.setCompetences(List.of("test"));

		Profil profil = new Profil();
		profil.setNom("Profil test");
		profil.setUser(user);
		user.setProfil(profil);

		return userRepo.saveAndFlush(user);
	}

}
