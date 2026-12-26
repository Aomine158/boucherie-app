package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
public class LigneCommandeRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public LigneCommandeRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"EXEC dbo.sp_LigneCommande_Lister",
				new MapSqlParameterSource());
	}

	public Integer ajouter(Integer idCommande, Integer idProduit, Integer quantite, BigDecimal prixUnitaire) {
		return jdbcTemplate.queryForObject(
				"EXEC dbo.sp_LigneCommande_Ajouter @IdCommande = :idCommande, @IdProduit = :idProduit, @Quantite = :quantite, @PrixUnitaire = :prixUnitaire",
				new MapSqlParameterSource()
						.addValue("idCommande", idCommande)
						.addValue("idProduit", idProduit)
						.addValue("quantite", quantite)
						.addValue("prixUnitaire", prixUnitaire),
				Integer.class);
	}

	public void modifier(Integer idLigneCommande, Integer idCommande, Integer idProduit,
			Integer quantite, BigDecimal prixUnitaire) {
		jdbcTemplate.update(
				"EXEC dbo.sp_LigneCommande_Modifier @IdLigneCommande = :idLigneCommande, @IdCommande = :idCommande, @IdProduit = :idProduit, @Quantite = :quantite, @PrixUnitaire = :prixUnitaire",
				new MapSqlParameterSource()
						.addValue("idLigneCommande", idLigneCommande)
						.addValue("idCommande", idCommande)
						.addValue("idProduit", idProduit)
						.addValue("quantite", quantite)
						.addValue("prixUnitaire", prixUnitaire));
	}

	public void supprimer(Integer idLigneCommande) {
		jdbcTemplate.update(
				"EXEC dbo.sp_LigneCommande_Supprimer @IdLigneCommande = :idLigneCommande",
				new MapSqlParameterSource("idLigneCommande", idLigneCommande));
	}
}
