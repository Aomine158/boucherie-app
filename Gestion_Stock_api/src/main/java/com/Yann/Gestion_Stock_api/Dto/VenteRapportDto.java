package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VenteRapportDto(
		Integer idVente,
		String numeroVente,
		LocalDateTime dateVente,
		String caissier,
		String client,
		String modePaiement,
		String statut,
		String motifAnnulation,
		LocalDateTime annuleeLe,
		BigDecimal montantTotal,
		List<LigneVenteRapportDto> lignes) {
}
