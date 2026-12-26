package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.VenteRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class VenteService {

	private final VenteRepository venteRepository;

	public VenteService(VenteRepository venteRepository) {
		this.venteRepository = venteRepository;
	}

	public List<Map<String, Object>> lister() {
		return venteRepository.lister();
	}

	public Integer ajouter(LocalDate dateVente, Integer quantiteVente) {
		return venteRepository.ajouter(dateVente, quantiteVente);
	}

	public void modifier(Integer idVente, LocalDate dateVente, Integer quantiteVente) {
		venteRepository.modifier(idVente, dateVente, quantiteVente);
	}

	public void supprimer(Integer idVente) {
		venteRepository.supprimer(idVente);
	}
}
