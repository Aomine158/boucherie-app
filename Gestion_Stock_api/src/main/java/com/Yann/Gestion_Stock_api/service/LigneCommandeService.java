package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.LigneCommandeRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class LigneCommandeService {

	private final LigneCommandeRepository ligneCommandeRepository;

	public LigneCommandeService(LigneCommandeRepository ligneCommandeRepository) {
		this.ligneCommandeRepository = ligneCommandeRepository;
	}

	public List<Map<String, Object>> lister() {
		return ligneCommandeRepository.lister();
	}

	public Integer ajouter(Integer idCommande, Integer idProduit, Integer quantite, BigDecimal prixUnitaire) {
		return ligneCommandeRepository.ajouter(idCommande, idProduit, quantite, prixUnitaire);
	}

	public void modifier(Integer idLigneCommande, Integer idCommande, Integer idProduit,
			Integer quantite, BigDecimal prixUnitaire) {
		ligneCommandeRepository.modifier(idLigneCommande, idCommande, idProduit, quantite, prixUnitaire);
	}

	public void supprimer(Integer idLigneCommande) {
		ligneCommandeRepository.supprimer(idLigneCommande);
	}
}
