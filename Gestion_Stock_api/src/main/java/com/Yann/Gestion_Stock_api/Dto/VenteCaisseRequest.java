package com.Yann.Gestion_Stock_api.Dto;

import java.util.List;
import java.math.BigDecimal;

public record VenteCaisseRequest(
		List<LigneVenteCaisseRequest> lignes,
		String caissier,
		String client,
		String modePaiement,
		BigDecimal montantRecu) {
}
