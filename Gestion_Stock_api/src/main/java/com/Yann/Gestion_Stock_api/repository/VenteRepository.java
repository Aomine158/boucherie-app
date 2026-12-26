package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class VenteRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public VenteRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"EXEC dbo.sp_Vente_Lister",
				new MapSqlParameterSource());
	}

	public Integer ajouter(LocalDate dateVente, Integer quantiteVente) {
		return jdbcTemplate.queryForObject(
				"EXEC dbo.sp_Vente_Ajouter @DateVente = :dateVente, @QuantiteVente = :quantiteVente",
				new MapSqlParameterSource()
						.addValue("dateVente", dateVente)
						.addValue("quantiteVente", quantiteVente),
				Integer.class);
	}

	public void modifier(Integer idVente, LocalDate dateVente, Integer quantiteVente) {
		jdbcTemplate.update(
				"EXEC dbo.sp_Vente_Modifier @IdVente = :idVente, @DateVente = :dateVente, @QuantiteVente = :quantiteVente",
				new MapSqlParameterSource()
						.addValue("idVente", idVente)
						.addValue("dateVente", dateVente)
						.addValue("quantiteVente", quantiteVente));
	}

	public void supprimer(Integer idVente) {
		jdbcTemplate.update(
				"EXEC dbo.sp_Vente_Supprimer @IdVente = :idVente",
				new MapSqlParameterSource("idVente", idVente));
	}
}
