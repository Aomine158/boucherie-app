package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.CommandeDto;
import com.Yann.Gestion_Stock_api.service.CommandeService;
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
@RequestMapping("/api/commandes")
public class CommandeController {

	private final CommandeService commandeService;

	public CommandeController(CommandeService commandeService) {
		this.commandeService = commandeService;
	}

	// Retourne toutes les commandes.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return commandeService.lister();
	}

	// Crée une commande et retourne son identifiant.
	@PostMapping
	public ResponseEntity<Map<String, Object>> ajouter(@RequestBody CommandeDto commande) {
		Integer idCommande = commandeService.ajouter(commande.getDateCommande());
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(Map.of("message", "Commande ajoutée avec succès.", "idCommande", idCommande));
	}

	// Modifie la date de la commande indiquée.
	@PutMapping("/{idCommande}")
	public ResponseEntity<Map<String, String>> modifier(
			@PathVariable("idCommande") Integer idCommande,
			@RequestBody CommandeDto commande) {
		commandeService.modifier(idCommande, commande.getDateCommande());
		return ResponseEntity.ok(Map.of("message", "Commande modifiée avec succès."));
	}

	// Supprime la commande indiquée.
	@DeleteMapping("/{idCommande}")
	public ResponseEntity<Map<String, String>> supprimer(@PathVariable("idCommande") Integer idCommande) {
		commandeService.supprimer(idCommande);
		return ResponseEntity.ok(Map.of("message", "Commande supprimée avec succès."));
	}
}
