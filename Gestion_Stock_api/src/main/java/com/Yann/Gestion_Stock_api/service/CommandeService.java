package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.CommandeRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class CommandeService {

	private final CommandeRepository commandeRepository;

	public CommandeService(CommandeRepository commandeRepository) {
		this.commandeRepository = commandeRepository;
	}

	public List<Map<String, Object>> lister() {
		return commandeRepository.lister();
	}

	public Integer ajouter(LocalDate dateCommande) {
		return commandeRepository.ajouter(dateCommande);
	}

	public void modifier(Integer idCommande, LocalDate dateCommande) {
		commandeRepository.modifier(idCommande, dateCommande);
	}

	public void supprimer(Integer idCommande) {
		commandeRepository.supprimer(idCommande);
	}
}
