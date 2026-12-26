package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.LigneLivraisonDto;
import com.Yann.Gestion_Stock_api.service.LigneLivraisonService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lignes-livraisons")
public class LigneLivraisonController {

	private final LigneLivraisonService ligneLivraisonService;

	public LigneLivraisonController(LigneLivraisonService ligneLivraisonService) {
		this.ligneLivraisonService = ligneLivraisonService;
	}

	// Retourne toutes les lignes de livraison.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return ligneLivraisonService.lister();
	}

	// Ajoute une ligne de commande à une livraison.
	@PostMapping
	public ResponseEntity<Map<String, Object>> ajouter(@RequestBody LigneLivraisonDto ligneLivraison) {
		Integer id = ligneLivraisonService.ajouter(
				ligneLivraison.getIdLigneCommande(), ligneLivraison.getIdLivraison());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(Map.of("message", "Ligne de livraison ajoutée avec succès.", "idLigneLivraison", id));
	}

	// Modifie la ligne de livraison indiquée.
	@PutMapping("/{idLigneLivraison}")
	public ResponseEntity<Map<String, String>> modifier(
			@PathVariable("idLigneLivraison") Integer idLigneLivraison,
			@RequestBody LigneLivraisonDto ligneLivraison) {
		ligneLivraisonService.modifier(
				idLigneLivraison, ligneLivraison.getIdLigneCommande(), ligneLivraison.getIdLivraison());
		return ResponseEntity.ok(Map.of("message", "Ligne de livraison modifiée avec succès."));
	}

	// Supprime la ligne de livraison indiquée.
	@DeleteMapping("/{idLigneLivraison}")
	public ResponseEntity<Map<String, String>> supprimer(@PathVariable("idLigneLivraison") Integer idLigneLivraison) {
		ligneLivraisonService.supprimer(idLigneLivraison);
		return ResponseEntity.ok(Map.of("message", "Ligne de livraison supprimée avec succès."));
	}
}
