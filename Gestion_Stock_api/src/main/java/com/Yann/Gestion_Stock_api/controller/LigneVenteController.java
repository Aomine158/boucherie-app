package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.service.LigneVenteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lignes-ventes")
public class LigneVenteController {

	private final LigneVenteService ligneVenteService;

	public LigneVenteController(LigneVenteService ligneVenteService) {
		this.ligneVenteService = ligneVenteService;
	}

	// Retourne toutes les lignes de vente.
	@GetMapping
	public List<Map<String, Object>> lister() {
		return ligneVenteService.lister();
	}

}
