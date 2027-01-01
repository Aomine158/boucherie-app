package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.ProduitRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProduitServiceTest {
	@Mock
	private ProduitRepository produitRepository;

	@InjectMocks
	private ProduitService produitService;

	@Test
	void ajouterRefuseUnArticleDejaEnregistreEtExpliquePourquoi() {
		when(produitRepository.existeParDesignation("Bœuf - filet")).thenReturn(true);

		ResponseStatusException erreur = assertThrows(ResponseStatusException.class,
				() -> produitService.ajouter(
						" Bœuf - filet ", new BigDecimal("5500"), BigDecimal.ZERO, "KG"));

		assertEquals("Cet article existe déjà. Sélectionnez-le dans la liste des articles existants.",
				erreur.getReason());
		verify(produitRepository, never()).ajouter(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.any(),
				org.mockito.ArgumentMatchers.anyString());
	}

	@Test
	void supprimerDemandeLeRetraitDuProduitDuCatalogue() {
		produitService.supprimer(42);

		verify(produitRepository).supprimer(42);
	}
}
