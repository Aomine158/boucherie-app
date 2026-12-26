package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class CommandeRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public CommandeRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"EXEC dbo.sp_Commande_Lister",
				new MapSqlParameterSource());
	}

	public Integer ajouter(LocalDate dateCommande) {
		return jdbcTemplate.queryForObject(
				"EXEC dbo.sp_Commande_Ajouter @DateCommande = :dateCommande",
				new MapSqlParameterSource("dateCommande", dateCommande),
				Integer.class);
	}

	public void modifier(Integer idCommande, LocalDate dateCommande) {
		jdbcTemplate.update(
				"EXEC dbo.sp_Commande_Modifier @IdCommande = :idCommande, @DateCommande = :dateCommande",
				new MapSqlParameterSource()
						.addValue("idCommande", idCommande)
						.addValue("dateCommande", dateCommande));
	}

	public void supprimer(Integer idCommande) {
		jdbcTemplate.update(
				"EXEC dbo.sp_Commande_Supprimer @IdCommande = :idCommande",
				new MapSqlParameterSource("idCommande", idCommande));
	}
}
