package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.Dto.ActiviteHoraireDto;
import com.Yann.Gestion_Stock_api.Dto.ArticleVenduDto;
import com.Yann.Gestion_Stock_api.Dto.DepenseDto;
import com.Yann.Gestion_Stock_api.Dto.DepenseRequest;
import com.Yann.Gestion_Stock_api.Dto.JourCalendrierDto;
import com.Yann.Gestion_Stock_api.Dto.LigneVenteRapportDto;
import com.Yann.Gestion_Stock_api.Dto.PerformanceCaissierDto;
import com.Yann.Gestion_Stock_api.Dto.RapportJournalierDto;
import com.Yann.Gestion_Stock_api.Dto.RepartitionPaiementDto;
import com.Yann.Gestion_Stock_api.Dto.StatistiquesRapportDto;
import com.Yann.Gestion_Stock_api.Dto.VenteRapportDto;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

@Service
public class RapportJournalierService {
	private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
	private static final Set<String> STATUTS = Set.of("VALIDEE", "ANNULEE");
	private static final Set<String> MODES_PAIEMENT =
			Set.of("ESPECES", "MOBILE_MONEY", "CARTE", "VIREMENT", "AUTRE");

	private final JdbcTemplate jdbcTemplate;
	private final NamedParameterJdbcTemplate namedJdbcTemplate;

	public RapportJournalierService(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedJdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
		this.namedJdbcTemplate = namedJdbcTemplate;
	}

	@Transactional(readOnly = true)
	public List<JourCalendrierDto> calendrier(int annee, int mois) {
		if (mois < 1 || mois > 12 || annee < 1900 || annee > 9998) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le mois ou l’année demandé est invalide.");
		}
		LocalDate debut = LocalDate.of(annee, mois, 1);
		LocalDate fin = debut.plusMonths(1);
		Map<LocalDate, JourCalendrierDto> jours = new LinkedHashMap<>();
		for (LocalDate date = debut; date.isBefore(fin); date = date.plusDays(1)) {
			jours.put(date, new JourCalendrierDto(date, 0, 0, ZERO, ZERO));
		}

		jdbcTemplate.query(
				"SELECT CAST(DateVente AS date) AS Jour, " +
						"SUM(CASE WHEN Statut = 'VALIDEE' THEN 1 ELSE 0 END) AS VentesValidees, " +
						"SUM(CASE WHEN Statut = 'ANNULEE' THEN 1 ELSE 0 END) AS VentesAnnulees, " +
						"SUM(CASE WHEN Statut = 'VALIDEE' THEN MontantTotal ELSE 0 END) AS ChiffreAffaires " +
						"FROM dbo.Vente WHERE DateVente >= ? AND DateVente < ? GROUP BY CAST(DateVente AS date)",
				result -> {
					while (result.next()) {
						LocalDate date = result.getDate("Jour").toLocalDate();
						jours.put(date, new JourCalendrierDto(
								date,
								result.getInt("VentesValidees"),
								result.getInt("VentesAnnulees"),
								zeroIfNull(result.getBigDecimal("ChiffreAffaires")),
								jours.get(date).depenses()));
					}
					return null;
				},
				Date.valueOf(debut), Date.valueOf(fin));

		jdbcTemplate.query(
				"SELECT DateDepense, SUM(Montant) AS Depenses " +
						"FROM dbo.Depense WHERE DateDepense >= ? AND DateDepense < ? GROUP BY DateDepense",
				result -> {
					while (result.next()) {
						LocalDate date = result.getDate("DateDepense").toLocalDate();
						JourCalendrierDto jour = jours.get(date);
						if (jour != null) {
							jours.put(date, new JourCalendrierDto(
									date, jour.ventesValidees(), jour.ventesAnnulees(),
									jour.chiffreAffaires(), zeroIfNull(result.getBigDecimal("Depenses"))));
						}
					}
					return null;
				},
				Date.valueOf(debut), Date.valueOf(fin));
		return List.copyOf(jours.values());
	}

	@Transactional(readOnly = true)
	public RapportJournalierDto rapport(LocalDate date, String statut, String caissier, String modePaiement, String recherche) {
		if (date == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date du rapport est obligatoire.");
		}
		if (date.getYear() > 9998) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La date du rapport est hors plage.");
		}
		String statutFiltre = normaliserFiltre(statut);
		if (statutFiltre != null && !STATUTS.contains(statutFiltre)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le filtre de statut est invalide.");
		}
		String caissierFiltre = normaliserFiltre(caissier);
		String paiementFiltre = normaliserFiltre(modePaiement);
		String rechercheFiltre = normaliserFiltre(recherche);
		if (paiementFiltre != null && !MODES_PAIEMENT.contains(paiementFiltre)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le filtre de mode de paiement est invalide.");
		}

		List<VenteRapportDto> ventes = lireVentes(date);
		List<DepenseDto> depenses = listerDepenses(date);
		BigDecimal montantDepenses = depenses.stream()
				.map(DepenseDto::montant).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
		List<VenteRapportDto> ventesFiltrees = ventes.stream()
				.filter(vente -> statutFiltre == null || statutFiltre.equals(vente.statut()))
				.filter(vente -> caissierFiltre == null || caissierFiltre.equalsIgnoreCase(vente.caissier()))
				.filter(vente -> paiementFiltre == null || paiementFiltre.equals(vente.modePaiement()))
				.filter(vente -> rechercheFiltre == null || correspondRecherche(vente, rechercheFiltre))
				.toList();

		return new RapportJournalierDto(
				date,
				calculerStatistiques(ventes, montantDepenses),
				ventesFiltrees,
				calculerArticles(ventes),
				calculerPaiements(ventes),
				calculerActivite(ventes),
				calculerPerformances(ventes),
				depenses);
	}

	@Transactional
	public DepenseDto ajouterDepense(DepenseRequest request) {
		if (request == null || request.date() == null || request.libelle() == null
				|| request.libelle().isBlank() || request.montant() == null
				|| request.montant().signum() <= 0 || request.montant().stripTrailingZeros().scale() > 2) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La date, le libellé et un montant positif (deux décimales maximum) sont requis.");
		}
		String libelle = request.libelle().trim();
		String categorie = request.categorie() == null || request.categorie().isBlank()
				? null : request.categorie().trim();
		if (libelle.length() > 200 || (categorie != null && categorie.length() > 80)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le libellé ou la catégorie est trop long.");
		}
		Integer id = namedJdbcTemplate.queryForObject(
				"INSERT INTO dbo.Depense (DateDepense, Libelle, Categorie, Montant) " +
						"OUTPUT INSERTED.IdDepense VALUES (:date, :libelle, :categorie, :montant)",
				new MapSqlParameterSource()
						.addValue("date", Date.valueOf(request.date()))
						.addValue("libelle", libelle)
						.addValue("categorie", categorie, Types.NVARCHAR)
						.addValue("montant", request.montant().setScale(2, RoundingMode.UNNECESSARY)),
				Integer.class);
		return listerDepense(id);
	}

	private List<VenteRapportDto> lireVentes(LocalDate date) {
		LocalDateTime debut = date.atStartOfDay();
		LocalDateTime fin = date.plusDays(1).atStartOfDay();
		Map<Integer, VenteAccumulator> ventes = new LinkedHashMap<>();
		jdbcTemplate.query(
				"SELECT V.IdVente, V.DateVente, V.Caissier, V.Client, V.ModePaiement, V.Statut, " +
						"V.MotifAnnulation, V.AnnuleeLe, V.MontantTotal, L.IdProduit, L.DesignationProduit, " +
						"L.Quantite, L.UniteMesure, L.PrixUnitaire, L.PrixAchatUnitaire, L.MontantLigne " +
						"FROM dbo.Vente V LEFT JOIN dbo.LigneVente L ON L.IdVente = V.IdVente " +
						"WHERE V.DateVente >= ? AND V.DateVente < ? ORDER BY V.DateVente, V.IdVente, L.IdLigneVente",
				result -> {
					while (result.next()) {
						int idVente = result.getInt("IdVente");
						VenteAccumulator vente = ventes.get(idVente);
						if (vente == null) {
							vente = new VenteAccumulator(
									idVente,
									lireDateHeure(result, "DateVente"),
									result.getString("Caissier"),
									result.getString("Client"),
									result.getString("ModePaiement"),
									result.getString("Statut"),
									result.getString("MotifAnnulation"),
									lireDateHeure(result, "AnnuleeLe"),
									zeroIfNull(result.getBigDecimal("MontantTotal")));
							ventes.put(idVente, vente);
						}
						int produitId = result.getInt("IdProduit");
						Integer idProduit = result.wasNull() ? null : produitId;
						if (idProduit != null) {
							vente.lignes.add(new LigneVenteRapportDto(
									idProduit,
									result.getString("DesignationProduit"),
									result.getBigDecimal("Quantite"),
									result.getString("UniteMesure"),
									result.getBigDecimal("PrixUnitaire"),
									result.getBigDecimal("PrixAchatUnitaire"),
									result.getBigDecimal("MontantLigne")));
						}
					}
					return null;
				},
				Timestamp.valueOf(debut), Timestamp.valueOf(fin));
		return ventes.values().stream().map(VenteAccumulator::toDto).toList();
	}

	private StatistiquesRapportDto calculerStatistiques(List<VenteRapportDto> ventes, BigDecimal montantDepenses) {
		List<VenteRapportDto> validees = ventes.stream().filter(v -> "VALIDEE".equals(v.statut())).toList();
		BigDecimal chiffreAffaires = validees.stream().map(VenteRapportDto::montantTotal)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal kg = BigDecimal.ZERO;
		BigDecimal pieces = BigDecimal.ZERO;
		BigDecimal coutsConnus = BigDecimal.ZERO;
		int sansCout = 0;
		for (VenteRapportDto vente : validees) {
			for (LigneVenteRapportDto ligne : vente.lignes()) {
				if ("KG".equals(ligne.uniteMesure())) {
					kg = kg.add(zeroIfNull(ligne.quantite()));
				} else if ("PIECE".equals(ligne.uniteMesure())) {
					pieces = pieces.add(zeroIfNull(ligne.quantite()));
				}
				if (ligne.prixAchatUnitaire() == null) {
					sansCout++;
				} else {
					coutsConnus = coutsConnus.add(ligne.prixAchatUnitaire().multiply(ligne.quantite()));
				}
			}
		}
		long clients = validees.stream().map(VenteRapportDto::client)
				.filter(value -> value != null && !value.isBlank()).distinct().count();
		int anonymes = (int) validees.stream().filter(v -> v.client() == null || v.client().isBlank()).count();
		int annulees = (int) ventes.stream().filter(v -> "ANNULEE".equals(v.statut())).count();
		BigDecimal benefice = chiffreAffaires.subtract(coutsConnus).subtract(montantDepenses);
		return new StatistiquesRapportDto(
				monnaie(chiffreAffaires), validees.size(), quantite(kg), quantite(pieces),
				monnaie(montantDepenses), monnaie(benefice), sansCout == 0, sansCout,
				(int) clients, anonymes, annulees);
	}

	private List<ArticleVenduDto> calculerArticles(List<VenteRapportDto> ventes) {
		Map<CleArticle, ArticleAccumulator> articles = new HashMap<>();
		for (VenteRapportDto vente : ventes) {
			if (!"VALIDEE".equals(vente.statut())) {
				continue;
			}
			for (LigneVenteRapportDto ligne : vente.lignes()) {
				String unite = ligne.uniteMesure() == null ? "NON_RENSEIGNEE" : ligne.uniteMesure();
				CleArticle cle = new CleArticle(ligne.idProduit(), ligne.designation(), unite);
				ArticleAccumulator article = articles.computeIfAbsent(cle, ignored -> new ArticleAccumulator());
				article.quantite = article.quantite.add(zeroIfNull(ligne.quantite()));
				article.montant = article.montant.add(zeroIfNull(ligne.montant()));
			}
		}
		return articles.entrySet().stream()
				.map(entry -> new ArticleVenduDto(
						entry.getKey().idProduit(),
						entry.getKey().designation(),
						entry.getKey().unite(),
						quantite(entry.getValue().quantite),
						monnaie(entry.getValue().montant)))
				.sorted(Comparator.comparing(ArticleVenduDto::quantite).reversed()
						.thenComparing(ArticleVenduDto::uniteMesure)
						.thenComparing(article -> Objects.toString(article.designation(), "")))
				.toList();
	}

	private List<RepartitionPaiementDto> calculerPaiements(List<VenteRapportDto> ventes) {
		Map<String, PaiementAccumulator> resultats = new TreeMap<>();
		for (VenteRapportDto vente : ventes) {
			if ("VALIDEE".equals(vente.statut())) {
				String mode = vente.modePaiement() == null ? "NON_RENSEIGNE" : vente.modePaiement();
				PaiementAccumulator resultat = resultats.computeIfAbsent(mode, ignored -> new PaiementAccumulator());
				resultat.nombre++;
				resultat.montant = resultat.montant.add(vente.montantTotal());
			}
		}
		return resultats.entrySet().stream()
				.map(entry -> new RepartitionPaiementDto(entry.getKey(), entry.getValue().nombre, monnaie(entry.getValue().montant)))
				.toList();
	}

	private List<ActiviteHoraireDto> calculerActivite(List<VenteRapportDto> ventes) {
		Map<Integer, PaiementAccumulator> parHeure = new TreeMap<>();
		for (VenteRapportDto vente : ventes) {
			if ("VALIDEE".equals(vente.statut()) && vente.dateVente() != null) {
				PaiementAccumulator resultat = parHeure.computeIfAbsent(vente.dateVente().getHour(), ignored -> new PaiementAccumulator());
				resultat.nombre++;
				resultat.montant = resultat.montant.add(vente.montantTotal());
			}
		}
		return parHeure.entrySet().stream()
				.map(entry -> new ActiviteHoraireDto(entry.getKey(), entry.getValue().nombre, monnaie(entry.getValue().montant)))
				.toList();
	}

	private List<PerformanceCaissierDto> calculerPerformances(List<VenteRapportDto> ventes) {
		Map<String, PaiementAccumulator> resultats = new TreeMap<>();
		for (VenteRapportDto vente : ventes) {
			if ("VALIDEE".equals(vente.statut())) {
				String nom = vente.caissier() == null || vente.caissier().isBlank()
						? "NON_RENSEIGNE" : vente.caissier();
				PaiementAccumulator resultat = resultats.computeIfAbsent(nom, ignored -> new PaiementAccumulator());
				resultat.nombre++;
				resultat.montant = resultat.montant.add(vente.montantTotal());
			}
		}
		return resultats.entrySet().stream()
				.map(entry -> new PerformanceCaissierDto(entry.getKey(), entry.getValue().nombre, monnaie(entry.getValue().montant)))
				.toList();
	}

	private List<DepenseDto> listerDepenses(LocalDate date) {
		return jdbcTemplate.query(
				"SELECT IdDepense, DateDepense, Libelle, Categorie, Montant, EnregistreeLe " +
						"FROM dbo.Depense WHERE DateDepense = ? ORDER BY IdDepense",
				(result, rowNum) -> new DepenseDto(
						result.getInt("IdDepense"),
						result.getDate("DateDepense").toLocalDate(),
						result.getString("Libelle"),
						result.getString("Categorie"),
						result.getBigDecimal("Montant"),
						lireDateHeure(result, "EnregistreeLe")),
				Date.valueOf(date));
	}

	private DepenseDto listerDepense(Integer idDepense) {
		return jdbcTemplate.queryForObject(
				"SELECT IdDepense, DateDepense, Libelle, Categorie, Montant, EnregistreeLe " +
						"FROM dbo.Depense WHERE IdDepense = ?",
				(result, rowNum) -> new DepenseDto(
						result.getInt("IdDepense"),
						result.getDate("DateDepense").toLocalDate(),
						result.getString("Libelle"),
						result.getString("Categorie"),
						result.getBigDecimal("Montant"),
						lireDateHeure(result, "EnregistreeLe")),
				idDepense);
	}

	private static String normaliserFiltre(String valeur) {
		return valeur == null || valeur.isBlank() || "TOUTES".equalsIgnoreCase(valeur.trim())
				? null : valeur.trim();
	}

	private static boolean correspondRecherche(VenteRapportDto vente, String recherche) {
		String aiguille = recherche.toLowerCase();
		return String.valueOf(vente.idVente()).contains(aiguille)
				|| contient(vente.numeroVente(), aiguille)
				|| contient(vente.client(), aiguille)
				|| contient(vente.caissier(), aiguille)
				|| vente.lignes().stream().anyMatch(ligne -> contient(ligne.designation(), aiguille));
	}

	private static boolean contient(String valeur, String fragment) {
		return valeur != null && valeur.toLowerCase().contains(fragment);
	}

	private static LocalDateTime lireDateHeure(java.sql.ResultSet result, String colonne) throws java.sql.SQLException {
		Timestamp timestamp = result.getTimestamp(colonne);
		return timestamp == null ? null : timestamp.toLocalDateTime();
	}

	private static BigDecimal zeroIfNull(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}

	private static BigDecimal monnaie(BigDecimal value) {
		return zeroIfNull(value).setScale(2, RoundingMode.HALF_UP);
	}

	private static BigDecimal quantite(BigDecimal value) {
		return zeroIfNull(value).setScale(3, RoundingMode.HALF_UP);
	}

	private record CleArticle(Integer idProduit, String designation, String unite) {
	}

	private static final class VenteAccumulator {
		private final Integer idVente;
		private final LocalDateTime dateVente;
		private final String caissier;
		private final String client;
		private final String modePaiement;
		private final String statut;
		private final String motifAnnulation;
		private final LocalDateTime annuleeLe;
		private final BigDecimal montantTotal;
		private final List<LigneVenteRapportDto> lignes = new ArrayList<>();

		private VenteAccumulator(
				Integer idVente, LocalDateTime dateVente, String caissier, String client,
				String modePaiement, String statut, String motifAnnulation,
				LocalDateTime annuleeLe, BigDecimal montantTotal) {
			this.idVente = idVente;
			this.dateVente = dateVente;
			this.caissier = caissier;
			this.client = client;
			this.modePaiement = modePaiement;
			this.statut = statut;
			this.motifAnnulation = motifAnnulation;
			this.annuleeLe = annuleeLe;
			this.montantTotal = montantTotal;
		}

		private VenteRapportDto toDto() {
			return new VenteRapportDto(
					idVente, "V-" + String.format("%08d", idVente), dateVente, caissier,
					client, modePaiement, statut, motifAnnulation, annuleeLe, montantTotal, List.copyOf(lignes));
		}
	}

	private static final class ArticleAccumulator {
		private BigDecimal quantite = BigDecimal.ZERO;
		private BigDecimal montant = BigDecimal.ZERO;
	}

	private static final class PaiementAccumulator {
		private int nombre;
		private BigDecimal montant = BigDecimal.ZERO;
	}
}
