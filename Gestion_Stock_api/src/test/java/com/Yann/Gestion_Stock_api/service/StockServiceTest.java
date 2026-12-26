package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.Dto.ApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.LigneApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.NouvelleEntreeProduitRequest;
import com.Yann.Gestion_Stock_api.repository.ProduitRepository;
import com.Yann.Gestion_Stock_api.repository.StockRepository;
import com.Yann.Gestion_Stock_api.repository.StockRepository.ProduitStock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {
	@Mock
	private StockRepository stockRepository;
	@Mock
	private ProduitRepository produitRepository;

	@InjectMocks
	private StockService stockService;

	@Test
	void apercuAdditionneUneQuantiteDecimaleAuStockExistant() {
		ProduitStock produit = new ProduitStock(
				7, "Bœuf", new BigDecimal("4.000"), "KG", new BigDecimal("3500.00"));
		when(stockRepository.chargerProduits(Set.of(7), false)).thenReturn(Map.of(7, produit));

		var apercu = stockService.apercu(new ApprovisionnementRequest(List.of(
				new LigneApprovisionnementRequest(7, "Boeuf", new BigDecimal("1.250"), null, "Fournisseur"))));

		assertTrue(apercu.valide());
		assertEquals(new BigDecimal("5.250"), apercu.lignes().get(0).stockApres());
		assertEquals(new BigDecimal("3500.00"), apercu.lignes().get(0).nouveauPrixAchat());
	}

	@Test
	void apercuRefuseUneQuantiteFractionnairePourUnArticleAlaPiece() {
		ProduitStock produit = new ProduitStock(9, "Saucisse", new BigDecimal("8.000"), "PIECE", null);
		when(stockRepository.chargerProduits(Set.of(9), false)).thenReturn(Map.of(9, produit));

		var apercu = stockService.apercu(new ApprovisionnementRequest(List.of(
				new LigneApprovisionnementRequest(9, "Saucisse", new BigDecimal("1.5"), null, null))));

		assertFalse(apercu.valide());
		assertTrue(apercu.lignes().get(0).erreurs().stream()
				.anyMatch(erreur -> erreur.contains("quantité entière")));
	}

	@Test
	void apercuRefuseUnArticleAbsentDuCatalogue() {
		when(stockRepository.chargerProduits(Set.of(999), false)).thenReturn(Map.of());

		var apercu = stockService.apercu(new ApprovisionnementRequest(List.of(
				new LigneApprovisionnementRequest(999, "Produit inconnu", BigDecimal.ONE, null, null))));

		assertFalse(apercu.valide());
		assertTrue(apercu.lignes().get(0).erreurs().get(0).contains("Article inconnu"));
	}

	@Test
	void confirmationEnregistreLaLigneApresAvoirVerrouilleLeProduit() {
		ProduitStock produit = new ProduitStock(7, "Bœuf", new BigDecimal("4.000"), "KG", null);
		when(stockRepository.chargerProduits(Set.of(7), true)).thenReturn(Map.of(7, produit));
		when(stockRepository.ajouterApprovisionnement(
				produit, new BigDecimal("1.250"), "Fournisseur", null)).thenReturn(31);

		int nombreLignes = stockService.enregistrer(new ApprovisionnementRequest(List.of(
				new LigneApprovisionnementRequest(7, "Boeuf", new BigDecimal("1.250"), null, " Fournisseur "))));

		assertEquals(1, nombreLignes);
		verify(stockRepository).ajouterApprovisionnement(
				produit, new BigDecimal("1.250"), "Fournisseur", null);
	}

	@Test
	void creationArticleEnregistreSonStockInitialEtSonPrixAchat() {
		when(produitRepository.existeParDesignation("Bœuf - jarret")).thenReturn(false);
		when(produitRepository.ajouter(
				"Bœuf - jarret", new BigDecimal("3200"), BigDecimal.ZERO, "KG")).thenReturn(42);

		Integer idProduit = stockService.creerProduitAvecApprovisionnement(new NouvelleEntreeProduitRequest(
				" Bœuf - jarret ", new BigDecimal("3200"), "kg", new BigDecimal("2.500"),
				new BigDecimal("2100"), " Fournisseur "));

		assertEquals(42, idProduit);
		verify(stockRepository).ajouterApprovisionnement(
				new ProduitStock(42, "Bœuf - jarret", BigDecimal.ZERO, "KG", null),
				new BigDecimal("2.500"), "Fournisseur", new BigDecimal("2100"));
	}

	@Test
	void creationArticleRefuseLesQuantitesFractionnairesVenduesALaPiece() {
		assertThrows(ResponseStatusException.class, () -> stockService.creerProduitAvecApprovisionnement(
				new NouvelleEntreeProduitRequest(
						"Saucisse fumée", new BigDecimal("1500"), "PIECE", new BigDecimal("1.5"), null, null)));

		verify(produitRepository, never()).ajouter(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyString());
	}

	@Test
	void creationArticleRefuseUneDesignationDejaUtilisee() {
		when(produitRepository.existeParDesignation("Bœuf - jarret")).thenReturn(true);

		ResponseStatusException erreur = assertThrows(ResponseStatusException.class,
				() -> stockService.creerProduitAvecApprovisionnement(new NouvelleEntreeProduitRequest(
						"Bœuf - jarret", new BigDecimal("3200"), "KG", BigDecimal.ONE, null, null)));

		assertTrue(erreur.getReason().contains("existe"));
		verify(produitRepository, never()).ajouter(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyString());
	}
}
