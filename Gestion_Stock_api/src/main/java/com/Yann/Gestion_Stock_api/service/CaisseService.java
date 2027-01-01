package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.Dto.LigneRecuDto;
import com.Yann.Gestion_Stock_api.Dto.LigneVenteCaisseRequest;
import com.Yann.Gestion_Stock_api.Dto.RecuVenteDto;
import com.Yann.Gestion_Stock_api.Dto.VenteCaisseRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CaisseService {
	private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
	private static final BigDecimal MONTANT_MAXIMUM = new BigDecimal("9999999999999999.99");
	private static final Set<String> MODES_PAIEMENT =
			Set.of("ESPECES", "MOBILE_MONEY", "CARTE", "VIREMENT", "AUTRE");

	private final JdbcTemplate jdbcTemplate;
	private final NamedParameterJdbcTemplate namedJdbcTemplate;

	public CaisseService(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
		this.namedJdbcTemplate = namedJdbcTemplate;
	}

	@Transactional
	public RecuVenteDto enregistrer(VenteCaisseRequest request) {
		if (request == null || request.lignes() == null || request.lignes().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le ticket doit contenir au moins un article.");
		}
		String caissier = request.caissier() == null || request.caissier().isBlank()
				? null : request.caissier().trim();
		String client = request.client() == null || request.client().isBlank() ? null : request.client().trim();
		String modePaiement = request.modePaiement() == null || request.modePaiement().isBlank()
				? null : request.modePaiement().trim();
		if (caissier != null && caissier.length() > 120) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom du caissier ne peut pas dépasser 120 caractères.");
		}
		if (client != null && client.length() > 120) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nom du client ne peut pas dépasser 120 caractères.");
		}
		if (modePaiement != null && !MODES_PAIEMENT.contains(modePaiement)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mode de paiement est invalide.");
		}
		BigDecimal montantRecu = request.montantRecu();
		if (montantRecu == null || montantRecu.signum() < 0 || montantRecu.stripTrailingZeros().scale() > 2) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Le montant remis doit être positif ou nul et ne pas dépasser deux décimales.");
		}

		Map<Integer, BigDecimal> quantitesParProduit = new LinkedHashMap<>();
		Set<Integer> identifiantsProduits = new java.util.TreeSet<>();
		for (LigneVenteCaisseRequest ligne : request.lignes()) {
			if (ligne == null || ligne.idProduit() == null || ligne.quantite() == null
					|| ligne.quantite().signum() <= 0
					|| ligne.uniteMesure() == null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chaque ligne doit avoir un produit et une quantité positive.");
			}
			if (ligne.quantite().scale() > 3) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La quantité ne peut pas dépasser trois décimales.");
			}
			if (!Set.of("KG", "PIECE").contains(ligne.uniteMesure())) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L’unité demandée n’est pas valide.");
			}
			if ("PIECE".equals(ligne.uniteMesure())
					&& ligne.quantite().stripTrailingZeros().scale() > 0) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Une vente à la pièce nécessite une quantité entière.");
			}
			identifiantsProduits.add(ligne.idProduit());
		}

		Map<Integer, ProduitCaisse> produits = new LinkedHashMap<>();
		for (Integer idProduit : identifiantsProduits) {
			ProduitCaisse produit = namedJdbcTemplate.query(
					"SELECT IdProduit, Designation, Prix, PrixAchat, QuantiteStock, UniteMesure " +
							"FROM dbo.Produit WITH (UPDLOCK, ROWLOCK) " +
							"WHERE IdProduit = :idProduit AND EstActif = 1",
					new MapSqlParameterSource("idProduit", idProduit),
					result -> result.next()
							? new ProduitCaisse(
									result.getInt("IdProduit"),
									result.getString("Designation"),
									result.getBigDecimal("Prix"),
									result.getBigDecimal("PrixAchat"),
									result.getBigDecimal("QuantiteStock"),
									result.getString("UniteMesure"))
							: null);
			if (produit == null) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Un article du ticket n’existe plus.");
			}
			if (!"KG".equals(produit.uniteMesure()) && !"PIECE".equals(produit.uniteMesure())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "L’unité de mesure de l’article doit être configurée.");
			}
			for (LigneVenteCaisseRequest ligne : request.lignes()) {
				if (!ligne.idProduit().equals(idProduit)) {
					continue;
				}
				if (!produit.uniteMesure().equals(ligne.uniteMesure())) {
					throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
							"L’unité demandée ne correspond pas à celle de l’article.");
				}
				quantitesParProduit.merge(idProduit, ligne.quantite(), BigDecimal::add);
			}
			BigDecimal quantite = quantitesParProduit.get(idProduit);
			if (produit.quantiteStock() == null || produit.quantiteStock().compareTo(quantite) < 0) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Stock insuffisant pour " + produit.designation() + " (disponible : "
								+ (produit.quantiteStock() == null ? BigDecimal.ZERO : produit.quantiteStock())
								+ " " + produit.uniteMesure() + ").");
			}
			produits.put(idProduit, produit);
		}

		List<LigneRecuDto> details = new ArrayList<>();
		BigDecimal total = ZERO;
		for (LigneVenteCaisseRequest ligne : request.lignes()) {
			ProduitCaisse produit = produits.get(ligne.idProduit());
			if (produit.prix() == null || produit.prix().signum() < 0) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Le prix de " + produit.designation() + " n’est pas valide.");
			}
			BigDecimal prix = produit.prix().setScale(2, RoundingMode.HALF_UP);
			if (prix.compareTo(MONTANT_MAXIMUM) > 0) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Le prix calculé pour " + produit.designation() + " dépasse le montant maximal autorisé.");
			}
			BigDecimal montant = prix.multiply(ligne.quantite()).setScale(2, RoundingMode.HALF_UP);
			total = total.add(montant);
			if (montant.compareTo(MONTANT_MAXIMUM) > 0 || total.compareTo(MONTANT_MAXIMUM) > 0) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
						"Le montant total de la vente dépasse le montant maximal autorisé.");
			}
			details.add(new LigneRecuDto(
					produit.idProduit(), produit.designation(), ligne.quantite(),
					ligne.uniteMesure(), prix, montant));
		}
		total = total.setScale(2, RoundingMode.HALF_UP);
		montantRecu = montantRecu.setScale(2, RoundingMode.UNNECESSARY);
		if (montantRecu.compareTo(total) < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Le montant remis est inférieur au total à payer.");
		}
		BigDecimal monnaieRendue = montantRecu.subtract(total).setScale(2, RoundingMode.UNNECESSARY);

		Integer idVente = namedJdbcTemplate.queryForObject(
				"INSERT INTO dbo.Vente " +
						"(DateVente, QuantiteVente, MontantTotal, MontantRecu, MonnaieRendue, Caissier, Client, ModePaiement, Statut) " +
						"OUTPUT INSERTED.IdVente " +
						"VALUES (SYSDATETIME(), :quantiteVente, :montantTotal, :montantRecu, :monnaieRendue, " +
						":caissier, :client, :modePaiement, 'VALIDEE')",
				new MapSqlParameterSource()
						.addValue("quantiteVente", request.lignes().size())
						.addValue("montantTotal", total)
						.addValue("montantRecu", montantRecu)
						.addValue("monnaieRendue", monnaieRendue)
						.addValue("caissier", caissier, Types.NVARCHAR)
						.addValue("client", client, Types.NVARCHAR)
						.addValue("modePaiement", modePaiement, Types.NVARCHAR),
				Integer.class);
		if (idVente == null) {
			throw new IllegalStateException("La base n’a pas retourné le numéro de vente créé.");
		}

		for (int index = 0; index < request.lignes().size(); index++) {
			LigneVenteCaisseRequest ligne = request.lignes().get(index);
			ProduitCaisse produit = produits.get(ligne.idProduit());
			LigneRecuDto detail = details.get(index);
			namedJdbcTemplate.update(
					"INSERT INTO dbo.LigneVente " +
							"(IdVente, IdProduit, Quantite, PrixTTC, PrixUnitaire, PrixAchatUnitaire, " +
							"MontantLigne, UniteMesure, DesignationProduit) " +
							"VALUES (:idVente, :idProduit, :quantite, :prixTtc, :prixUnitaire, :prixAchatUnitaire, " +
							":montantLigne, :uniteMesure, :designation)",
					new MapSqlParameterSource()
							.addValue("idVente", idVente)
							.addValue("idProduit", produit.idProduit())
							.addValue("quantite", ligne.quantite())
							.addValue("prixTtc", detail.prixUnitaire())
							.addValue("prixUnitaire", detail.prixUnitaire())
							.addValue("prixAchatUnitaire", produit.prixAchat(), Types.DECIMAL)
							.addValue("montantLigne", detail.montant())
							.addValue("uniteMesure", detail.uniteMesure(), Types.NVARCHAR)
							.addValue("designation", detail.designation(), Types.NVARCHAR));
		}

		for (Map.Entry<Integer, BigDecimal> entree : quantitesParProduit.entrySet()) {
			jdbcTemplate.update(
					"UPDATE dbo.Produit SET QuantiteStock = QuantiteStock - ? WHERE IdProduit = ?",
					entree.getValue(), entree.getKey());
		}

		return lireRecu(idVente);
	}

	@Transactional(readOnly = true)
	public List<Map<String, Object>> lister() {
		return jdbcTemplate.queryForList(
				"SELECT IdVente, DateVente, QuantiteVente, MontantTotal, Client, Caissier, ModePaiement, Statut " +
						"FROM dbo.Vente ORDER BY DateVente DESC, IdVente DESC");
	}

	@Transactional
	public void annuler(Integer idVente, String motif) {
		VenteAnnulation vente = namedJdbcTemplate.query(
				"SELECT IdVente, Statut FROM dbo.Vente WITH (UPDLOCK, ROWLOCK) WHERE IdVente = :idVente",
				new MapSqlParameterSource("idVente", idVente),
				result -> result.next()
						? new VenteAnnulation(result.getString("Statut"))
						: null);
		if (vente == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable.");
		}
		if (!"VALIDEE".equals(vente.statut())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette vente est déjà annulée.");
		}

		Map<Integer, BigDecimal> quantites = new LinkedHashMap<>();
		namedJdbcTemplate.query(
				"SELECT IdProduit, Quantite FROM dbo.LigneVente WHERE IdVente = :idVente",
				new MapSqlParameterSource("idVente", idVente),
				result -> {
					while (result.next()) {
						quantites.merge(result.getInt("IdProduit"), result.getBigDecimal("Quantite"), BigDecimal::add);
					}
					return null;
				});
		if (quantites.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "La vente ne contient aucune ligne à restituer au stock.");
		}

		List<Integer> idsVerrouilles = namedJdbcTemplate.query(
				"SELECT IdProduit FROM dbo.Produit WITH (UPDLOCK, ROWLOCK) " +
						"WHERE IdProduit IN (:ids) ORDER BY IdProduit",
				new MapSqlParameterSource("ids", quantites.keySet().stream().sorted().toList()),
				(result, rowNum) -> result.getInt("IdProduit"));
		if (idsVerrouilles.size() != quantites.size()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Un article de la vente n’existe plus; stock non modifié.");
		}
		String motifNettoye = motif == null || motif.isBlank() ? null : motif.trim();
		if (motifNettoye != null && motifNettoye.length() > 300) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le motif ne peut pas dépasser 300 caractères.");
		}
		for (Map.Entry<Integer, BigDecimal> entree : quantites.entrySet()) {
			namedJdbcTemplate.update(
					"UPDATE dbo.Produit SET QuantiteStock = QuantiteStock + :quantite WHERE IdProduit = :idProduit",
					new MapSqlParameterSource()
							.addValue("idProduit", entree.getKey())
							.addValue("quantite", entree.getValue()));
		}
		int ventesAnnulees = namedJdbcTemplate.update(
				"UPDATE dbo.Vente SET Statut = 'ANNULEE', AnnuleeLe = SYSDATETIME(), " +
						"MotifAnnulation = :motif WHERE IdVente = :idVente AND Statut = 'VALIDEE'",
				new MapSqlParameterSource()
						.addValue("idVente", idVente)
						.addValue("motif", motifNettoye, Types.NVARCHAR));
		if (ventesAnnulees != 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "La vente a déjà été annulée; le stock n’a pas été modifié.");
		}
	}

	@Transactional(readOnly = true)
	public RecuVenteDto lireRecu(Integer idVente) {
		List<EnteteVente> entetes = jdbcTemplate.query(
				"SELECT IdVente, DateVente, MontantTotal, MontantRecu, MonnaieRendue, Caissier, Client, ModePaiement, Statut " +
						"FROM dbo.Vente WHERE IdVente = ?",
				(result, rowNum) -> new EnteteVente(
						result.getInt("IdVente"),
						result.getTimestamp("DateVente") == null ? null : result.getTimestamp("DateVente").toLocalDateTime(),
						result.getBigDecimal("MontantTotal"),
						result.getBigDecimal("MontantRecu"),
						result.getBigDecimal("MonnaieRendue"),
						result.getString("Caissier"),
						result.getString("Client"),
						result.getString("ModePaiement"),
						result.getString("Statut")),
				idVente);
		if (entetes.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vente introuvable.");
		}
		EnteteVente entete = entetes.get(0);
		List<LigneRecuDto> lignes = jdbcTemplate.query(
				"SELECT IdProduit, DesignationProduit, Quantite, UniteMesure, PrixUnitaire, MontantLigne " +
						"FROM dbo.LigneVente WHERE IdVente = ? ORDER BY IdLigneVente",
				(result, rowNum) -> new LigneRecuDto(
						result.getInt("IdProduit"),
						result.getString("DesignationProduit"),
						result.getBigDecimal("Quantite"),
						result.getString("UniteMesure"),
						result.getBigDecimal("PrixUnitaire"),
						result.getBigDecimal("MontantLigne")),
				idVente);
		return new RecuVenteDto(
				entete.idVente(),
				"V-" + String.format("%08d", idVente),
				entete.dateVente(),
				entete.montantTotal().setScale(2, RoundingMode.HALF_UP),
				entete.montantRecu() == null ? null : entete.montantRecu().setScale(2, RoundingMode.HALF_UP),
				entete.monnaieRendue() == null ? null : entete.monnaieRendue().setScale(2, RoundingMode.HALF_UP),
				entete.caissier(),
				entete.client(),
				entete.modePaiement(),
				entete.statut(),
				lignes);
	}

	private record EnteteVente(
			Integer idVente,
			LocalDateTime dateVente,
			BigDecimal montantTotal,
			BigDecimal montantRecu,
			BigDecimal monnaieRendue,
			String caissier,
			String client,
			String modePaiement,
			String statut) {
	}

	private record VenteAnnulation(String statut) {
	}

	private record ProduitCaisse(
			Integer idProduit,
			String designation,
			BigDecimal prix,
			BigDecimal prixAchat,
			BigDecimal quantiteStock,
			String uniteMesure) {
	}
}
