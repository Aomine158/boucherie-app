package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record LigneApprovisionnementRequest(
		Integer idProduit,
		String designation,
		BigDecimal quantite,
		BigDecimal nouveauPrixAchat,
		String fournisseur) {
}
