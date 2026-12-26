package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record LigneVenteCaisseRequest(
		Integer idProduit,
		BigDecimal quantite,
		String uniteMesure) {
}
