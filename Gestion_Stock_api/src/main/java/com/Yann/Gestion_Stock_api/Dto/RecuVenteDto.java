package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RecuVenteDto(
		Integer idVente,
		String numeroVente,
		LocalDateTime dateVente,
		BigDecimal montantTotal,
		BigDecimal montantRecu,
		BigDecimal monnaieRendue,
		String caissier,
		String client,
		String modePaiement,
		String statut,
		List<LigneRecuDto> lignes) {
}
