package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
public class LigneVenteRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public LigneVenteRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"SELECT IdLigneVente, IdVente, IdProduit, DesignationProduit, Quantite, " +
						"UniteMesure, PrixUnitaire, MontantLigne FROM dbo.LigneVente ORDER BY IdLigneVente DESC",
				new MapSqlParameterSource());
	}

	public Integer ajouter(Integer idVente, Integer idProduit, Integer quantite, BigDecimal prixTTC) {
		return jdbcTemplate.queryForObject(
				"EXEC dbo.sp_LigneVente_Ajouter @IdVente = :idVente, @IdProduit = :idProduit, @Quantite = :quantite, @PrixTTC = :prixTTC",
				new MapSqlParameterSource()
						.addValue("idVente", idVente)
						.addValue("idProduit", idProduit)
						.addValue("quantite", quantite)
						.addValue("prixTTC", prixTTC),
				Integer.class);
	}

	public void modifier(Integer idLigneVente, Integer idVente, Integer idProduit,
			Integer quantite, BigDecimal prixTTC) {
		jdbcTemplate.update(
				"EXEC dbo.sp_LigneVente_Modifier @IdLigneVente = :idLigneVente, @IdVente = :idVente, @IdProduit = :idProduit, @Quantite = :quantite, @PrixTTC = :prixTTC",
				new MapSqlParameterSource()
						.addValue("idLigneVente", idLigneVente)
						.addValue("idVente", idVente)
						.addValue("idProduit", idProduit)
						.addValue("quantite", quantite)
						.addValue("prixTTC", prixTTC));
	}

	public void supprimer(Integer idLigneVente) {
		jdbcTemplate.update(
				"EXEC dbo.sp_LigneVente_Supprimer @IdLigneVente = :idLigneVente",
				new MapSqlParameterSource("idLigneVente", idLigneVente));
	}
}
