package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DepenseDto(
		Integer idDepense,
		LocalDate date,
		String libelle,
		String categorie,
		BigDecimal montant,
		LocalDateTime enregistreeLe) {
}
