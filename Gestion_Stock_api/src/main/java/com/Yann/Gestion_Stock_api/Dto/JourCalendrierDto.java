package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record JourCalendrierDto(
		LocalDate date,
		int ventesValidees,
		int ventesAnnulees,
		BigDecimal chiffreAffaires,
		BigDecimal depenses) {
}
