package com.Yann.Gestion_Stock_api;

import com.Yann.Gestion_Stock_api.Dto.ApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.LigneApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.NouvelleEntreeProduitRequest;
import com.Yann.Gestion_Stock_api.service.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class StockApprovisionnementIntegrationTests {
	@Autowired
	private StockService stockService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void confirmationAugmenteLeStockEtArchiveLeNouveauPrix() {
		Map<String, Object> produit = jdbcTemplate.queryForMap(
				"SELECT TOP (1) IdProduit, Designation, QuantiteStock, PrixAchat " +
						"FROM dbo.Produit WHERE UniteMesure = N'KG' ORDER BY IdProduit");
		Integer idProduit = (Integer) produit.get("IdProduit");
		String designation = (String) produit.get("Designation");
		BigDecimal stockInitial = (BigDecimal) produit.get("QuantiteStock");
		BigDecimal prixInitial = (BigDecimal) produit.get("PrixAchat");
		BigDecimal quantite = new BigDecimal("0.125");
		BigDecimal nouveauPrix = new BigDecimal("1234.56");

		int lignesEnregistrees = stockService.enregistrer(new ApprovisionnementRequest(List.of(
				new LigneApprovisionnementRequest(
						idProduit, designation, quantite, nouveauPrix, "Fournisseur integration"))));

		assertEquals(1, lignesEnregistrees);
		BigDecimal stockApres = jdbcTemplate.queryForObject(
				"SELECT QuantiteStock FROM dbo.Produit WHERE IdProduit = ?",
				BigDecimal.class,
				idProduit);
		BigDecimal prixApres = jdbcTemplate.queryForObject(
				"SELECT PrixAchat FROM dbo.Produit WHERE IdProduit = ?",
				BigDecimal.class,
				idProduit);
		Map<String, Object> mouvement = jdbcTemplate.queryForMap(
				"SELECT TOP (1) Quantite, AncienPrixAchat, NouveauPrixAchat, Fournisseur " +
						"FROM dbo.Stock WHERE IdProduit = ? ORDER BY IdStock DESC",
				idProduit);

		assertEquals(0, stockApres.compareTo(stockInitial.add(quantite)));
		assertEquals(0, nouveauPrix.compareTo(prixApres));
		assertEquals(0, quantite.compareTo((BigDecimal) mouvement.get("Quantite")));
		assertEquals(prixInitial, mouvement.get("AncienPrixAchat"));
		assertEquals(0, nouveauPrix.compareTo((BigDecimal) mouvement.get("NouveauPrixAchat")));
		assertEquals("Fournisseur integration", mouvement.get("Fournisseur"));
		assertTrue(stockApres.compareTo(stockInitial) > 0);
	}

	@Test
	void creationNouvelArticleEnregistreLeProduitLeStockEtLeMouvement() {
		String designation = "Test boucherie " + UUID.randomUUID();
		BigDecimal quantite = new BigDecimal("3.250");
		BigDecimal prixAchat = new BigDecimal("1800.00");

		Integer idProduit = stockService.creerProduitAvecApprovisionnement(new NouvelleEntreeProduitRequest(
				designation, new BigDecimal("2500.00"), "KG", quantite, prixAchat, "Fournisseur test"));

		assertNotNull(idProduit);
		Map<String, Object> produit = jdbcTemplate.queryForMap(
				"SELECT Designation, Prix, QuantiteStock, UniteMesure, PrixAchat " +
						"FROM dbo.Produit WHERE IdProduit = ?",
				idProduit);
		Map<String, Object> mouvement = jdbcTemplate.queryForMap(
				"SELECT IdProduit, Quantite, UniteMesure, DesignationProduit, AncienPrixAchat, " +
						"NouveauPrixAchat, Fournisseur FROM dbo.Stock WHERE IdProduit = ?",
				idProduit);

		assertEquals(designation, produit.get("Designation"));
		assertEquals(0, new BigDecimal("2500.00").compareTo((BigDecimal) produit.get("Prix")));
		assertEquals(0, quantite.compareTo((BigDecimal) produit.get("QuantiteStock")));
		assertEquals("KG", produit.get("UniteMesure"));
		assertEquals(0, prixAchat.compareTo((BigDecimal) produit.get("PrixAchat")));
		assertEquals(idProduit, mouvement.get("IdProduit"));
		assertEquals(0, quantite.compareTo((BigDecimal) mouvement.get("Quantite")));
		assertEquals("KG", mouvement.get("UniteMesure"));
		assertEquals(designation, mouvement.get("DesignationProduit"));
		assertNull(mouvement.get("AncienPrixAchat"));
		assertEquals(0, prixAchat.compareTo((BigDecimal) mouvement.get("NouveauPrixAchat")));
		assertEquals("Fournisseur test", mouvement.get("Fournisseur"));
	}
}
