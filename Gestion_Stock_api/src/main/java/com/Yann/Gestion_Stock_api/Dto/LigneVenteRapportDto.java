package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record LigneVenteRapportDto(
		Integer idProduit,
		String designation,
		BigDecimal quantite,
		String uniteMesure,
		BigDecimal prixUnitaire,
		BigDecimal prixAchatUnitaire,
		BigDecimal montant) {
}
