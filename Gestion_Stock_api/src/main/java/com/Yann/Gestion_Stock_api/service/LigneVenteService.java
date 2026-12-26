package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.LigneVenteRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class LigneVenteService {

	private final LigneVenteRepository ligneVenteRepository;

	public LigneVenteService(LigneVenteRepository ligneVenteRepository) {
		this.ligneVenteRepository = ligneVenteRepository;
	}

	public List<Map<String, Object>> lister() {
		return ligneVenteRepository.lister();
	}

	public Integer ajouter(Integer idVente, Integer idProduit, Integer quantite, BigDecimal prixTTC) {
		return ligneVenteRepository.ajouter(idVente, idProduit, quantite, prixTTC);
	}

	public void modifier(Integer idLigneVente, Integer idVente, Integer idProduit,
			Integer quantite, BigDecimal prixTTC) {
		ligneVenteRepository.modifier(idLigneVente, idVente, idProduit, quantite, prixTTC);
	}

	public void supprimer(Integer idLigneVente) {
		ligneVenteRepository.supprimer(idLigneVente);
	}
}
