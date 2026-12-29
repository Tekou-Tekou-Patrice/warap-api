package com.app.KwataJob;

import com.app.KwataJob.Entity.Produit;
import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Repository.CatalogueRepo;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class KwataJobApplicationTests {

	@Autowired
	private CatalogueRepo catalogueRepo;

	@Autowired
	private EntityManager entityManager;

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

}
