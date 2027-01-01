package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Repository
public class StockRepository {

	private final NamedParameterJdbcTemplate jdbcTemplate;

	public StockRepository(NamedParameterJdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"SELECT IdStock AS idStock, IdProduit AS idProduit, DesignationProduit AS designationProduit, " +
						"Quantite AS quantite, UniteMesure AS uniteMesure, DateEntree AS dateEntree, " +
						"Fournisseur AS fournisseur, AncienPrixAchat AS ancienPrixAchat, " +
						"NouveauPrixAchat AS nouveauPrixAchat " +
						"FROM dbo.Stock ORDER BY DateEntree DESC, IdStock DESC",
				new MapSqlParameterSource());
	}

	public Map<Integer, ProduitStock> chargerProduits(Set<Integer> identifiants, boolean verrouiller) {
		if (identifiants.isEmpty()) {
			return Map.of();
		}
		String indiceVerrou = verrouiller ? " WITH (UPDLOCK, ROWLOCK)" : "";
		List<ProduitStock> produits = jdbcTemplate.query(
				"SELECT IdProduit, Designation, QuantiteStock, UniteMesure, PrixAchat " +
						"FROM dbo.Produit" + indiceVerrou +
						" WHERE EstActif = 1 AND IdProduit IN (:identifiants) ORDER BY IdProduit",
				new MapSqlParameterSource("identifiants", new TreeSet<>(identifiants)),
				(result, rowNum) -> new ProduitStock(
						result.getInt("IdProduit"),
						result.getString("Designation"),
						result.getBigDecimal("QuantiteStock"),
						result.getString("UniteMesure"),
						result.getBigDecimal("PrixAchat")));
		Map<Integer, ProduitStock> index = new LinkedHashMap<>();
		for (ProduitStock produit : produits) {
			index.put(produit.idProduit(), produit);
		}
		return index;
	}

	public Integer ajouterApprovisionnement(
			ProduitStock produit,
			BigDecimal quantite,
			String fournisseur,
			BigDecimal nouveauPrixAchat) {
		jdbcTemplate.update(
				"UPDATE dbo.Produit SET QuantiteStock = QuantiteStock + :quantite, " +
						"PrixAchat = COALESCE(:nouveauPrixAchat, PrixAchat) WHERE IdProduit = :idProduit",
				new MapSqlParameterSource()
						.addValue("idProduit", produit.idProduit())
						.addValue("quantite", quantite)
						.addValue("nouveauPrixAchat", nouveauPrixAchat));
		BigDecimal prixHistorique = nouveauPrixAchat == null ? produit.prixAchat() : nouveauPrixAchat;
		return jdbcTemplate.queryForObject(
				"INSERT INTO dbo.Stock " +
						"(IdProduit, Quantite, DateEntree, UniteMesure, DesignationProduit, Fournisseur, AncienPrixAchat, NouveauPrixAchat) " +
						"OUTPUT INSERTED.IdStock " +
						"VALUES (:idProduit, :quantite, CAST(SYSDATETIME() AS DATE), :uniteMesure, :designation, " +
						":fournisseur, :ancienPrixAchat, :nouveauPrixAchat)",
				new MapSqlParameterSource()
						.addValue("idProduit", produit.idProduit())
						.addValue("quantite", quantite)
						.addValue("uniteMesure", produit.uniteMesure())
						.addValue("designation", produit.designation())
						.addValue("fournisseur", fournisseur)
						.addValue("ancienPrixAchat", produit.prixAchat())
						.addValue("nouveauPrixAchat", prixHistorique),
				Integer.class);
	}

	public record ProduitStock(
			Integer idProduit,
			String designation,
			BigDecimal quantiteStock,
			String uniteMesure,
			BigDecimal prixAchat) {
	}
}
