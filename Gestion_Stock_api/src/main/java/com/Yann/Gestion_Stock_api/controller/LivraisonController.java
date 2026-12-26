package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.LivraisonDto;
import com.Yann.Gestion_Stock_api.service.LivraisonService;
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
@RequestMapping("/api/livraisons")
public class LivraisonController {

	private final LivraisonService livraisonService;

	public LivraisonController(LivraisonService livraisonService) {
		this.livraisonService = livraisonService;
	}

	// Retourne toutes les livraisons.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return livraisonService.lister();
	}

	// Crée une livraison et retourne son identifiant.
	@PostMapping
	public ResponseEntity<Map<String, Object>> ajouter(@RequestBody LivraisonDto livraison) {
		Integer idLivraison = livraisonService.ajouter(
				livraison.getDateLivraison(), livraison.getStatut(), livraison.getIdCommande());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(Map.of("message", "Livraison ajoutée avec succès.", "idLivraison", idLivraison));
	}

	// Modifie la livraison indiquée.
	@PutMapping("/{idLivraison}")
	public ResponseEntity<Map<String, String>> modifier(
			@PathVariable("idLivraison") Integer idLivraison,
			@RequestBody LivraisonDto livraison) {
		livraisonService.modifier(
				idLivraison, livraison.getDateLivraison(), livraison.getStatut(), livraison.getIdCommande());
		return ResponseEntity.ok(Map.of("message", "Livraison modifiée avec succès."));
	}

	// Supprime la livraison indiquée.
	@DeleteMapping("/{idLivraison}")
	public ResponseEntity<Map<String, String>> supprimer(@PathVariable("idLivraison") Integer idLivraison) {
		livraisonService.supprimer(idLivraison);
		return ResponseEntity.ok(Map.of("message", "Livraison supprimée avec succès."));
	}
}
