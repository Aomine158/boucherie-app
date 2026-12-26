package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record NouvelleEntreeProduitRequest(
		String designation,
		BigDecimal prix,
		String uniteMesure,
		BigDecimal quantite,
		BigDecimal nouveauPrixAchat,
		String fournisseur) {
}
