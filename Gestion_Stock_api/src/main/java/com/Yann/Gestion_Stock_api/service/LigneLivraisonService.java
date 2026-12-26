package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.LigneLivraisonRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class LigneLivraisonService {

	private final LigneLivraisonRepository ligneLivraisonRepository;

	public LigneLivraisonService(LigneLivraisonRepository ligneLivraisonRepository) {
		this.ligneLivraisonRepository = ligneLivraisonRepository;
	}

	public List<Map<String, Object>> lister() {
		return ligneLivraisonRepository.lister();
	}

	public Integer ajouter(Integer idLigneCommande, Integer idLivraison) {
		return ligneLivraisonRepository.ajouter(idLigneCommande, idLivraison);
	}

	public void modifier(Integer idLigneLivraison, Integer idLigneCommande, Integer idLivraison) {
		ligneLivraisonRepository.modifier(idLigneLivraison, idLigneCommande, idLivraison);
	}

	public void supprimer(Integer idLigneLivraison) {
		ligneLivraisonRepository.supprimer(idLigneLivraison);
	}
}
