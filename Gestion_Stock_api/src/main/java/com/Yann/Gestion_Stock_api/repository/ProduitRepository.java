package com.Yann.Gestion_Stock_api.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.List;
import java.util.Map;

@Repository
public class ProduitRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ProduitRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> lister() {
        return jdbcTemplate.queryForList(
                "SELECT IdProduit, Designation, Prix, PrixAchat, QuantiteStock, UniteMesure " +
                        "FROM dbo.Produit WHERE EstActif = 1 ORDER BY Designation",
                new MapSqlParameterSource());
    }

    public List<Map<String, Object>> rechercher(String designation, BigDecimal prixMin, BigDecimal prixMax) {
        return jdbcTemplate.queryForList(
            "SELECT IdProduit, Designation, Prix, PrixAchat, QuantiteStock, UniteMesure " +
            "FROM dbo.Produit WHERE EstActif = 1 " +
                "AND (:designation IS NULL OR Designation LIKE :designation) " +
                "AND (:prixMin IS NULL OR Prix >= :prixMin) " +
                "AND (:prixMax IS NULL OR Prix <= :prixMax) " +
                "ORDER BY Designation",
            new MapSqlParameterSource()
                .addValue("designation", designation == null ? null : designation + "%", Types.NVARCHAR)
                .addValue("prixMin", prixMin, Types.DECIMAL)
                .addValue("prixMax", prixMax, Types.DECIMAL));
    }

    public List<Map<String, Object>> commandes(String saisie) {
        return jdbcTemplate.queryForList(
                "EXEC dbo.sp_Produits_Commandes @Saisie = :saisie",
                new MapSqlParameterSource("saisie", saisie));
    }

    public List<Map<String, Object>> livres() {
        return jdbcTemplate.queryForList(
                "EXEC dbo.sp_Produits_Livres",
                new MapSqlParameterSource());
    }

    public List<Map<String, Object>> nonCommandes() {
        return jdbcTemplate.queryForList(
                "EXEC dbo.sp_Produits_NonCommandes",
                new MapSqlParameterSource());
    }

    public Integer ajouter(String designation, BigDecimal prix, BigDecimal quantiteStock, String uniteMesure) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO dbo.Produit (Designation, Prix, QuantiteStock, UniteMesure) " +
                        "OUTPUT INSERTED.IdProduit VALUES (:designation, :prix, :quantiteStock, :uniteMesure)",
                new MapSqlParameterSource()
                        .addValue("designation", designation)
                        .addValue("prix", prix)
                        .addValue("quantiteStock", quantiteStock)
                        .addValue("uniteMesure", uniteMesure),
                Integer.class);
    }

    public boolean existeParDesignation(String designation) {
        Integer existe = jdbcTemplate.queryForObject(
                "SELECT CASE WHEN EXISTS (" +
                        "SELECT 1 FROM dbo.Produit " +
                        "WHERE EstActif = 1 AND UPPER(LTRIM(RTRIM(Designation))) = UPPER(:designation)" +
                        ") THEN 1 ELSE 0 END",
                new MapSqlParameterSource("designation", designation),
                Integer.class);
        return Integer.valueOf(1).equals(existe);
    }

    public int modifier(int id, String designation, BigDecimal prix, String uniteMesure) {
        return jdbcTemplate.update(
                "UPDATE dbo.Produit SET Designation = :designation, Prix = :prix, " +
                        "UniteMesure = COALESCE(:uniteMesure, UniteMesure) " +
                "WHERE IdProduit = :id AND EstActif = 1 " +
                "AND (:uniteMesure IS NULL OR UniteMesure = :uniteMesure OR QuantiteStock = 0)",
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("designation", designation)
                        .addValue("prix", prix)
                        .addValue("uniteMesure", uniteMesure, Types.NVARCHAR));
    }

    public boolean existe(int id) {
        Integer existe = jdbcTemplate.queryForObject(
                "SELECT CASE WHEN EXISTS (SELECT 1 FROM dbo.Produit WHERE IdProduit = :id AND EstActif = 1) THEN 1 ELSE 0 END",
                new MapSqlParameterSource("id", id),
                Integer.class);
        return Integer.valueOf(1).equals(existe);
    }

    public void supprimer(int id) {
        jdbcTemplate.update(
                "EXEC dbo.sp_Produit_Supprimer @IdProduit = :id",
                new MapSqlParameterSource("id", id));
    }
}