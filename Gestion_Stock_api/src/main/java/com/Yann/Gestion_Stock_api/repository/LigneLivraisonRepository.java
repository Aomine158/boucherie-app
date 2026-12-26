package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class LigneLivraisonRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public LigneLivraisonRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"EXEC dbo.sp_LigneLivraison_Lister",
				new MapSqlParameterSource());
	}

	public Integer ajouter(Integer idLigneCommande, Integer idLivraison) {
		return jdbcTemplate.queryForObject(
				"EXEC dbo.sp_LigneLivraison_Ajouter @IdLigneCommande = :idLigneCommande, @IdLivraison = :idLivraison",
				new MapSqlParameterSource()
						.addValue("idLigneCommande", idLigneCommande)
						.addValue("idLivraison", idLivraison),
				Integer.class);
	}

	public void modifier(Integer idLigneLivraison, Integer idLigneCommande, Integer idLivraison) {
		jdbcTemplate.update(
				"EXEC dbo.sp_LigneLivraison_Modifier @IdLigneLivraison = :idLigneLivraison, @IdLigneCommande = :idLigneCommande, @IdLivraison = :idLivraison",
				new MapSqlParameterSource()
						.addValue("idLigneLivraison", idLigneLivraison)
						.addValue("idLigneCommande", idLigneCommande)
						.addValue("idLivraison", idLivraison));
	}

	public void supprimer(Integer idLigneLivraison) {
		jdbcTemplate.update(
				"EXEC dbo.sp_LigneLivraison_Supprimer @IdLigneLivraison = :idLigneLivraison",
				new MapSqlParameterSource("idLigneLivraison", idLigneLivraison));
	}
}
