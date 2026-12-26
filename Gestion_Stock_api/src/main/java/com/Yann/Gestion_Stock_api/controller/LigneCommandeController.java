package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.LigneCommandeDto;
import com.Yann.Gestion_Stock_api.service.LigneCommandeService;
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
@RequestMapping("/api/lignes-commandes")
public class LigneCommandeController {

	private final LigneCommandeService ligneCommandeService;

	public LigneCommandeController(LigneCommandeService ligneCommandeService) {
		this.ligneCommandeService = ligneCommandeService;
	}

	// Retourne toutes les lignes de commande.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return ligneCommandeService.lister();
	}

	// Ajoute une ligne à une commande.
	@PostMapping
	public ResponseEntity<Map<String, Object>> ajouter(@RequestBody LigneCommandeDto ligneCommande) {
		Integer id = ligneCommandeService.ajouter(
				ligneCommande.getIdCommande(), ligneCommande.getIdProduit(),
				ligneCommande.getQuantite(), ligneCommande.getPrixUnitaire());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(Map.of("message", "Ligne de commande ajoutée avec succès.", "idLigneCommande", id));
	}

	// Modifie la ligne de commande indiquée.
	@PutMapping("/{idLigneCommande}")
	public ResponseEntity<Map<String, String>> modifier(
			@PathVariable("idLigneCommande") Integer idLigneCommande,
			@RequestBody LigneCommandeDto ligneCommande) {
		ligneCommandeService.modifier(
				idLigneCommande, ligneCommande.getIdCommande(), ligneCommande.getIdProduit(),
				ligneCommande.getQuantite(), ligneCommande.getPrixUnitaire());
		return ResponseEntity.ok(Map.of("message", "Ligne de commande modifiée avec succès."));
	}

	// Supprime la ligne de commande indiquée.
	@DeleteMapping("/{idLigneCommande}")
	public ResponseEntity<Map<String, String>> supprimer(@PathVariable("idLigneCommande") Integer idLigneCommande) {
		ligneCommandeService.supprimer(idLigneCommande);
		return ResponseEntity.ok(Map.of("message", "Ligne de commande supprimée avec succès."));
	}
}
