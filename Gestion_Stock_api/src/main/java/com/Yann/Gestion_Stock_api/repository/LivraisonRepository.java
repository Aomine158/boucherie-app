package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
public class LivraisonRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public LivraisonRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"EXEC dbo.sp_Livraison_Lister",
				new MapSqlParameterSource());
	}

	public Integer ajouter(LocalDate dateLivraison, String statut, Integer idCommande) {
		return jdbcTemplate.queryForObject(
				"EXEC dbo.sp_Livraison_Ajouter @DateLivraison = :dateLivraison, @Statut = :statut, @IdCommande = :idCommande",
				new MapSqlParameterSource()
						.addValue("dateLivraison", dateLivraison)
						.addValue("statut", statut)
						.addValue("idCommande", idCommande),
				Integer.class);
	}

	public void modifier(Integer idLivraison, LocalDate dateLivraison, String statut, Integer idCommande) {
		jdbcTemplate.update(
				"EXEC dbo.sp_Livraison_Modifier @IdLivraison = :idLivraison, @DateLivraison = :dateLivraison, @Statut = :statut, @IdCommande = :idCommande",
				new MapSqlParameterSource()
						.addValue("idLivraison", idLivraison)
						.addValue("dateLivraison", dateLivraison)
						.addValue("statut", statut)
						.addValue("idCommande", idCommande));
	}

	public void supprimer(Integer idLivraison) {
		jdbcTemplate.update(
				"EXEC dbo.sp_Livraison_Supprimer @IdLivraison = :idLivraison",
				new MapSqlParameterSource("idLivraison", idLivraison));
	}
}
