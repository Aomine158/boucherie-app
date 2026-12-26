package com.Yann.Gestion_Stock_api.Dto;

import java.time.LocalDate;
import java.util.List;

public record RapportJournalierDto(
		LocalDate date,
		StatistiquesRapportDto statistiques,
		List<VenteRapportDto> ventes,
		List<ArticleVenduDto> quantitesParArticle,
		List<RepartitionPaiementDto> modesPaiement,
		List<ActiviteHoraireDto> activiteHoraire,
		List<PerformanceCaissierDto> performancesCaissiers,
		List<DepenseDto> depenses) {
}
