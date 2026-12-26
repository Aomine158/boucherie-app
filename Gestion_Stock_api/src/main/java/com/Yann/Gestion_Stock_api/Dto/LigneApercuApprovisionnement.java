package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.util.List;

public record LigneApercuApprovisionnement(
		int numeroLigne,
		Integer idProduit,
		String designation,
		String uniteMesure,
		BigDecimal quantite,
		BigDecimal stockActuel,
		BigDecimal stockApres,
		BigDecimal ancienPrixAchat,
		BigDecimal nouveauPrixAchat,
		String fournisseur,
		List<String> erreurs) {
	public boolean valide() {
		return erreurs.isEmpty();
	}
}
