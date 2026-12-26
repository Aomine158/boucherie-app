package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record StatistiquesRapportDto(
		BigDecimal chiffreAffaires,
		int nombreVentes,
		BigDecimal quantiteVendueKg,
		BigDecimal quantiteVenduePieces,
		BigDecimal depenses,
		BigDecimal beneficeEstime,
		boolean beneficeComplet,
		int lignesSansCoutAchat,
		int nombreClients,
		int ventesAnonymes,
		int ventesAnnulees) {
}
