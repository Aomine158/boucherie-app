package com.Yann.Gestion_Stock_api.controller;

import com.Yann.Gestion_Stock_api.Dto.DepenseDto;
import com.Yann.Gestion_Stock_api.Dto.DepenseRequest;
import com.Yann.Gestion_Stock_api.Dto.JourCalendrierDto;
import com.Yann.Gestion_Stock_api.Dto.RapportJournalierDto;
import com.Yann.Gestion_Stock_api.service.RapportJournalierService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rapports")
public class RapportJournalierController {
	private final RapportJournalierService rapportService;

	public RapportJournalierController(RapportJournalierService rapportService) {
		this.rapportService = rapportService;
	}

	@GetMapping("/calendrier")
	public List<JourCalendrierDto> calendrier(
			@RequestParam int annee,
			@RequestParam int mois) {
		return rapportService.calendrier(annee, mois);
	}

	@GetMapping("/journalier")
	public RapportJournalierDto rapportJournalier(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam(required = false) String statut,
			@RequestParam(required = false) String caissier,
			@RequestParam(required = false) String modePaiement,
			@RequestParam(required = false) String recherche) {
		return rapportService.rapport(date, statut, caissier, modePaiement, recherche);
	}

	@PostMapping("/depenses")
	@ResponseStatus(HttpStatus.CREATED)
	public DepenseDto ajouterDepense(@RequestBody DepenseRequest request) {
		return rapportService.ajouterDepense(request);
	}
}
