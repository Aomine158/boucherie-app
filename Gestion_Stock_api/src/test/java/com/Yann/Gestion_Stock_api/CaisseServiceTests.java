package com.Yann.Gestion_Stock_api;

import com.Yann.Gestion_Stock_api.Dto.LigneVenteCaisseRequest;
import com.Yann.Gestion_Stock_api.Dto.DepenseRequest;
import com.Yann.Gestion_Stock_api.Dto.RecuVenteDto;
import com.Yann.Gestion_Stock_api.Dto.VenteCaisseRequest;
import com.Yann.Gestion_Stock_api.service.CaisseService;
import com.Yann.Gestion_Stock_api.service.RapportJournalierService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class CaisseServiceTests {

	@Autowired
	private CaisseService caisseService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private RapportJournalierService rapportService;

	@Test
	@Transactional
	void enregistreLesUnitesEtDebiteLeStockEnUneVente() {
		List<Integer> idsProduits = jdbcTemplate.query(
				"SELECT TOP 2 IdProduit FROM dbo.Produit ORDER BY IdProduit",
				(result, rowNum) -> result.getInt(1));
		int idViandeAuPoids = idsProduits.get(0);
		int idArticleALaPiece = idsProduits.get(1);
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET UniteMesure = 'KG', QuantiteStock = 1.000, Prix = 2000 WHERE IdProduit = ?",
				idViandeAuPoids);
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET UniteMesure = 'PIECE', QuantiteStock = 10, Prix = 500 WHERE IdProduit = ?",
				idArticleALaPiece);

		RecuVenteDto recu = caisseService.enregistrer(new VenteCaisseRequest(List.of(
				new LigneVenteCaisseRequest(idViandeAuPoids, new BigDecimal("0.250"), "KG"),
				new LigneVenteCaisseRequest(idArticleALaPiece, new BigDecimal("2"), "PIECE")),
				"Test Caissier", "Client Test", "ESPECES", new BigDecimal("2000")));

		assertNotNull(recu.numeroVente());
		assertNotNull(recu.dateVente());
		assertEquals("Test Caissier", recu.caissier());
		assertEquals("Client Test", recu.client());
		assertEquals("ESPECES", recu.modePaiement());
		assertEquals("VALIDEE", recu.statut());
		assertEquals(new BigDecimal("1500.00"), recu.montantTotal());
		assertEquals(new BigDecimal("2000.00"), recu.montantRecu());
		assertEquals(new BigDecimal("500.00"), recu.monnaieRendue());
		assertEquals(2, recu.lignes().size());
		assertEquals("KG", recu.lignes().get(0).uniteMesure());
		assertEquals(new BigDecimal("2000.00"), recu.lignes().get(0).prixUnitaire());
		assertEquals(new BigDecimal("500.00"), recu.lignes().get(0).montant());
		assertEquals("PIECE", recu.lignes().get(1).uniteMesure());
		assertEquals(new BigDecimal("0.750"), jdbcTemplate.queryForObject(
				"SELECT QuantiteStock FROM dbo.Produit WHERE IdProduit = ?", BigDecimal.class, idViandeAuPoids));
		assertEquals(new BigDecimal("8.000"), jdbcTemplate.queryForObject(
				"SELECT QuantiteStock FROM dbo.Produit WHERE IdProduit = ?", BigDecimal.class, idArticleALaPiece));
		RecuVenteDto recuRelu = caisseService.lireRecu(recu.idVente());
		assertEquals(recu.montantRecu(), recuRelu.montantRecu());
		assertEquals(recu.monnaieRendue(), recuRelu.monnaieRendue());
	}

	@Test
	@Transactional
	void enregistreUneVenteSansCaissierClientNiModeDePaiement() {
		Integer idProduit = jdbcTemplate.queryForObject(
				"SELECT TOP 1 IdProduit FROM dbo.Produit ORDER BY IdProduit",
				Integer.class);
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET UniteMesure = 'PIECE', QuantiteStock = 2.000, Prix = 500 WHERE IdProduit = ?",
				idProduit);

		RecuVenteDto recu = caisseService.enregistrer(new VenteCaisseRequest(List.of(
				new LigneVenteCaisseRequest(idProduit, BigDecimal.ONE, "PIECE")),
				null, null, null, new BigDecimal("500")));

		assertNull(recu.caissier());
		assertNull(recu.client());
		assertNull(recu.modePaiement());
	}

	@Test
	@Transactional
	void refuseUneVenteQuiDepasseLeStock() {
		Integer idProduit = jdbcTemplate.queryForObject(
				"SELECT TOP 1 IdProduit FROM dbo.Produit ORDER BY IdProduit",
				Integer.class);
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET UniteMesure = 'PIECE', QuantiteStock = 0 WHERE IdProduit = ?",
				idProduit);

		ResponseStatusException erreur = assertThrows(
				ResponseStatusException.class,
				() -> caisseService.enregistrer(new VenteCaisseRequest(List.of(
						new LigneVenteCaisseRequest(idProduit, BigDecimal.ONE, "PIECE")),
						"Test Caissier", null, "CARTE", new BigDecimal("500"))));

		assertEquals(409, erreur.getStatusCode().value());
		assertEquals(BigDecimal.ZERO.setScale(3), jdbcTemplate.queryForObject(
				"SELECT QuantiteStock FROM dbo.Produit WHERE IdProduit = ?", BigDecimal.class, idProduit));
	}

	@Test
	@Transactional
	void refuseLesNouvellesVentesAuCarton() {
		ResponseStatusException erreur = assertThrows(
				ResponseStatusException.class,
				() -> caisseService.enregistrer(new VenteCaisseRequest(List.of(
						new LigneVenteCaisseRequest(1, BigDecimal.ONE, "CARTON")),
						null, null, null, BigDecimal.ZERO)));

		assertEquals(400, erreur.getStatusCode().value());
	}

	@Test
	@Transactional
	void annuleUneVenteUneSeuleFoisEtRestaureLeStock() {
		Integer idProduit = jdbcTemplate.queryForObject(
				"SELECT TOP 1 IdProduit FROM dbo.Produit ORDER BY IdProduit",
				Integer.class);
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET UniteMesure = 'KG', QuantiteStock = 2.000, Prix = 2000, PrixAchat = 1200 WHERE IdProduit = ?",
				idProduit);
		RecuVenteDto vente = caisseService.enregistrer(new VenteCaisseRequest(List.of(
				new LigneVenteCaisseRequest(idProduit, new BigDecimal("0.250"), "KG")),
				"Test Caissier", null, "MOBILE_MONEY", new BigDecimal("1000")));
		assertEquals(new BigDecimal("500.00"), vente.monnaieRendue());
		assertEquals(new BigDecimal("1200.00"), jdbcTemplate.queryForObject(
				"SELECT PrixAchatUnitaire FROM dbo.LigneVente WHERE IdVente = ?",
				BigDecimal.class, vente.idVente()));
		LocalDate dateVente = vente.dateVente().toLocalDate();
		var avantAnnulation = rapportService.rapport(dateVente, null, null, null, null);
		assertTrue(avantAnnulation.ventes().stream().anyMatch(ligne -> ligne.idVente().equals(vente.idVente())));

		caisseService.annuler(vente.idVente(), "Erreur de saisie");

		var apresAnnulation = rapportService.rapport(dateVente, null, null, null, null);
		assertEquals(avantAnnulation.statistiques().nombreVentes() - 1, apresAnnulation.statistiques().nombreVentes());
		assertEquals(avantAnnulation.statistiques().chiffreAffaires().subtract(vente.montantTotal()),
				apresAnnulation.statistiques().chiffreAffaires());
		assertEquals(avantAnnulation.statistiques().ventesAnnulees() + 1,
				apresAnnulation.statistiques().ventesAnnulees());
		assertEquals(new BigDecimal("2.000"), jdbcTemplate.queryForObject(
				"SELECT QuantiteStock FROM dbo.Produit WHERE IdProduit = ?", BigDecimal.class, idProduit));
		assertEquals("ANNULEE", jdbcTemplate.queryForObject(
				"SELECT Statut FROM dbo.Vente WHERE IdVente = ?", String.class, vente.idVente()));
		assertThrows(ResponseStatusException.class, () -> caisseService.annuler(vente.idVente(), null));
	}

	@Test
	@Transactional
	void refuseUnMontantRecuInferieurAuTotalSansDebiterLeStock() {
		Integer idProduit = jdbcTemplate.queryForObject(
				"SELECT TOP 1 IdProduit FROM dbo.Produit ORDER BY IdProduit",
				Integer.class);
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET UniteMesure = 'PIECE', QuantiteStock = 2.000, Prix = 500 WHERE IdProduit = ?",
				idProduit);
		Integer ventesAvant = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM dbo.Vente", Integer.class);

		ResponseStatusException erreur = assertThrows(
				ResponseStatusException.class,
				() -> caisseService.enregistrer(new VenteCaisseRequest(List.of(
						new LigneVenteCaisseRequest(idProduit, BigDecimal.ONE, "PIECE")),
						null, null, "ESPECES", new BigDecimal("499.99"))));

		assertEquals(400, erreur.getStatusCode().value());
		assertEquals(ventesAvant, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM dbo.Vente", Integer.class));
		assertEquals(new BigDecimal("2.000"), jdbcTemplate.queryForObject(
				"SELECT QuantiteStock FROM dbo.Produit WHERE IdProduit = ?", BigDecimal.class, idProduit));
	}

	@Test
	@Transactional
	void renvoieUnRapportVidePourUneJourneeSansOperation() {
		LocalDate date = LocalDate.of(2099, 1, 1);
		var rapport = rapportService.rapport(date, null, null, null, null);

		assertEquals(date, rapport.date());
		assertEquals(BigDecimal.ZERO.setScale(2), rapport.statistiques().chiffreAffaires());
		assertEquals(0, rapport.statistiques().nombreVentes());
		assertEquals(0, rapport.statistiques().ventesAnnulees());
		assertEquals(31, rapportService.calendrier(2099, 1).size());
	}

	@Test
	@Transactional
	void enregistreEtInclutLesDepensesDansLeRapportEtLeCalendrier() {
		LocalDate date = LocalDate.of(2098, 7, 14);
		rapportService.ajouterDepense(new DepenseRequest(
				date, "Électricité", null, new BigDecimal("1250.50")));

		var rapport = rapportService.rapport(date, null, null, null, null);
		var jour = rapportService.calendrier(2098, 7).stream()
				.filter(donnees -> donnees.date().equals(date))
				.findFirst()
				.orElseThrow();

		assertEquals(new BigDecimal("1250.50"), rapport.statistiques().depenses());
		assertEquals(1, rapport.depenses().size());
		assertNull(rapport.depenses().get(0).categorie());
		assertEquals(new BigDecimal("1250.50"), jour.depenses());
	}
}
