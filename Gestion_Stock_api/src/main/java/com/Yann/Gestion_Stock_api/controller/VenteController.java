package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.RecuVenteDto;
import com.Yann.Gestion_Stock_api.Dto.AnnulationVenteRequest;
import com.Yann.Gestion_Stock_api.Dto.VenteCaisseRequest;
import com.Yann.Gestion_Stock_api.service.CaisseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ventes")
public class VenteController {

	private final CaisseService caisseService;

	public VenteController(CaisseService caisseService) {
		this.caisseService = caisseService;
	}

	// Retourne toutes les ventes.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return caisseService.lister();
	}

	@GetMapping("/{idVente}")
	public RecuVenteDto lireRecu(@PathVariable("idVente") Integer idVente) {
		return caisseService.lireRecu(idVente);
	}

	@PostMapping
	public ResponseEntity<RecuVenteDto> ajouter(@RequestBody VenteCaisseRequest vente) {
		RecuVenteDto recu = caisseService.enregistrer(vente);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(recu);
	}

	@PostMapping("/{idVente}/annulation")
	public ResponseEntity<Void> annuler(
			@PathVariable("idVente") Integer idVente,
			@RequestBody(required = false) AnnulationVenteRequest request) {
		caisseService.annuler(idVente, request == null ? null : request.motif());
		return ResponseEntity.noContent().build();
	}
}
