package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record ArticleVenduDto(
		Integer idProduit,
		String designation,
		String uniteMesure,
		BigDecimal quantite,
		BigDecimal montant) {
}
