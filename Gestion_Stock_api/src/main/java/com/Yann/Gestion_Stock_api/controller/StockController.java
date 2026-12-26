package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.ApercuApprovisionnement;
import com.Yann.Gestion_Stock_api.Dto.ApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.NouvelleEntreeProduitRequest;
import com.Yann.Gestion_Stock_api.service.StockService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

	private final StockService stockService;

	public StockController(StockService stockService) {
		this.stockService = stockService;
	}

	// Retourne toutes les entrées de stock.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return stockService.lister();
	}

	@PostMapping("/approvisionnements/apercu")
	public ApercuApprovisionnement apercu(@RequestBody ApprovisionnementRequest request) {
		return stockService.apercu(request);
	}

	@PostMapping("/approvisionnements")
	public ResponseEntity<Map<String, Object>> enregistrer(@RequestBody ApprovisionnementRequest request) {
		int nombreLignes = stockService.enregistrer(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
				"message", "Approvisionnement enregistré et stock mis à jour.",
				"nombreLignes", nombreLignes));
	}

	@PostMapping("/nouveau-produit")
	public ResponseEntity<Map<String, Object>> creerProduitAvecApprovisionnement(
			@RequestBody NouvelleEntreeProduitRequest request) {
		Integer idProduit = stockService.creerProduitAvecApprovisionnement(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
				"message", "Nouvel article créé et première entrée de stock enregistrée.",
				"idProduit", idProduit));
	}
}