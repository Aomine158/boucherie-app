package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.ProduitDto;
import com.Yann.Gestion_Stock_api.service.ProduitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/produits")
public class ProduitController {

	private static final Pattern PREFIX_AND_PRICE =
			Pattern.compile("^(.+?)\\s+([0-9]+(?:[.,][0-9]+)?)$");

	private final ProduitService produitService;

	public ProduitController(ProduitService produitService) {
		this.produitService = produitService;
	}

	// Retourne la liste de tous les produits.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return produitService.lister();
	}

	// Les filtres de désignation et de prix peuvent être combinés.
	@GetMapping("/recherche")
	public List<Map<String, Object>> rechercher(
			@RequestParam(required = false) String prefixe,
			@RequestParam(required = false) BigDecimal prixMin,
			@RequestParam(required = false) BigDecimal prixMax) {
		String designation = prefixe == null || prefixe.isBlank() ? null : prefixe.trim();
		if (designation != null && prixMin == null && prixMax == null) {
			Matcher matcher = PREFIX_AND_PRICE.matcher(designation);
			if (matcher.matches()) {
				designation = matcher.group(1).trim();
				BigDecimal prixExact = new BigDecimal(matcher.group(2).replace(',', '.'));
				prixMin = prixExact;
				prixMax = prixExact;
			}
		}
		if (designation == null && prixMin == null && prixMax == null) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"Indiquez une désignation ou au moins un critère de prix.");
		}
		if (prixMin != null && prixMax != null && prixMin.compareTo(prixMax) > 0) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST,
					"Le prix minimum ne peut pas être supérieur au prix maximum.");
		}
		return produitService.rechercher(designation, prixMin, prixMax);
	}

	// Recherche les produits correspondant au texte fourni.
	@GetMapping("/commandes")
	public List<Map<String, Object>> commandes(@RequestParam String saisie) {
		return produitService.commandes(saisie);
	}

	// Retourne les produits déjà livrés.
	@GetMapping("/livres")
	public List<Map<String, Object>> livres() {
		return produitService.livres();
	}

	// Retourne les produits qui n'ont pas été commandés.
	@GetMapping("/non-commandes")
	public List<Map<String, Object>> nonCommandes() {
		return produitService.nonCommandes();
	}

	// Crée un produit et retourne son identifiant avec le statut HTTP 201.
	@PostMapping
	public ResponseEntity<Map<String, Object>> ajouter(@RequestBody ProduitDto produit) {
		Integer idProduit = produitService.ajouter(
				produit.getDesignation(),
				produit.getPrix(),
				produit.getQuantiteStock(),
				produit.getUniteMesure());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(Map.of("message", "Produit ajouté avec succès.", "idProduit", idProduit));
	}

	// Modifie les informations du produit identifié par son ID.
	@PutMapping("/{id}")
	public ResponseEntity<Map<String, String>> modifier(@PathVariable("id") int id, @RequestBody ProduitDto produit) {
		produitService.modifier(
				id,
				produit.getDesignation(),
				produit.getPrix(),
				produit.getUniteMesure());
		return ResponseEntity.ok(Map.of("message", "Produit modifié avec succès."));
	}

	// Supprime le produit identifié par son ID.
	@DeleteMapping("/{idProduit}")
	public ResponseEntity<Map<String, String>> supprimerProduit(
			@PathVariable("idProduit") int idProduit) {
		produitService.supprimer(idProduit);
		return ResponseEntity.ok(Map.of(
				"message", "Produit retiré du catalogue. Les ventes et historiques sont conservés."));
	}
}
