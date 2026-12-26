package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.LivraisonRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class LivraisonService {

	private final LivraisonRepository livraisonRepository;

	public LivraisonService(LivraisonRepository livraisonRepository) {
		this.livraisonRepository = livraisonRepository;
	}

	public List<Map<String, Object>> lister() {
		return livraisonRepository.lister();
	}

	public Integer ajouter(LocalDate dateLivraison, String statut, Integer idCommande) {
		return livraisonRepository.ajouter(dateLivraison, statut, idCommande);
	}

	public void modifier(Integer idLivraison, LocalDate dateLivraison, String statut, Integer idCommande) {
		livraisonRepository.modifier(idLivraison, dateLivraison, statut, idCommande);
	}

	public void supprimer(Integer idLivraison) {
		livraisonRepository.supprimer(idLivraison);
	}
}
