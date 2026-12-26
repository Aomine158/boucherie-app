package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.Dto.ApercuApprovisionnement;
import com.Yann.Gestion_Stock_api.Dto.LigneApercuApprovisionnement;
import com.Yann.Gestion_Stock_api.Dto.ApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.LigneApprovisionnementRequest;
import com.Yann.Gestion_Stock_api.Dto.NouvelleEntreeProduitRequest;
import com.Yann.Gestion_Stock_api.repository.ProduitRepository;
import com.Yann.Gestion_Stock_api.repository.StockRepository;
import com.Yann.Gestion_Stock_api.repository.StockRepository.ProduitStock;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
public class StockService {
	private static final int MAXIMUM_LIGNES = 500;
	private static final BigDecimal STOCK_MAXIMUM = new BigDecimal("999999999999999.999");
	private static final BigDecimal PRIX_MAXIMUM = new BigDecimal("9999999999999999.99");

	private final StockRepository stockRepository;
	private final ProduitRepository produitRepository;

	public StockService(StockRepository stockRepository, ProduitRepository produitRepository) {
		this.stockRepository = stockRepository;
		this.produitRepository = produitRepository;
	}

	public List<Map<String, Object>> lister() {
		return stockRepository.lister();
	}

	@Transactional(readOnly = true)
	public ApercuApprovisionnement apercu(ApprovisionnementRequest request) {
		List<LigneApprovisionnementRequest> lignes = validerEnveloppe(request);
		return verifier(lignes, false);
	}

	@Transactional
	public int enregistrer(ApprovisionnementRequest request) {
		List<LigneApprovisionnementRequest> lignes = validerEnveloppe(request);
		ApercuApprovisionnement apercu = verifier(lignes, true);
		if (!apercu.valide()) {
			String erreurs = apercu.lignes().stream()
					.filter(ligne -> !ligne.valide())
					.map(ligne -> "Ligne " + ligne.numeroLigne() + " : " + String.join(", ", ligne.erreurs()))
					.reduce((gauche, droite) -> gauche + " ; " + droite)
					.orElse("Approvisionnement invalide.");
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, erreurs);
		}

		Map<Integer, ProduitStock> produits = chargerProduits(lignes, true);
		for (LigneApprovisionnementRequest ligne : lignes) {
			ProduitStock produit = produits.get(ligne.idProduit());
			String fournisseur = ligne.fournisseur() == null || ligne.fournisseur().isBlank()
					? null
					: ligne.fournisseur().trim();
			stockRepository.ajouterApprovisionnement(
					produit, ligne.quantite(), fournisseur, ligne.nouveauPrixAchat());
		}
		return lignes.size();
	}

	@Transactional
	public Integer creerProduitAvecApprovisionnement(NouvelleEntreeProduitRequest request) {
		if (request == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les informations du nouvel article sont obligatoires.");
		}

		String designation = request.designation() == null ? null : request.designation().trim();
		String uniteMesure = request.uniteMesure() == null
				? null
				: request.uniteMesure().trim().toUpperCase(Locale.ROOT);
		BigDecimal prix = request.prix();
		BigDecimal quantite = request.quantite();
		BigDecimal nouveauPrixAchat = request.nouveauPrixAchat();
		String fournisseur = request.fournisseur() == null || request.fournisseur().isBlank()
				? null
				: request.fournisseur().trim();

		if (designation == null || designation.isBlank() || designation.length() > 100) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La désignation est obligatoire et ne peut pas dépasser 100 caractères.");
		}
		if (prix == null || prix.signum() < 0 || prix.scale() > 2 || !estRepresentable(prix, PRIX_MAXIMUM)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Le prix de vente doit être positif ou nul et comporter au plus 2 décimales.");
		}
		if (!"KG".equals(uniteMesure) && !"PIECE".equals(uniteMesure)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L’unité de mesure doit être KG ou PIECE.");
		}
		if (quantite == null || quantite.signum() <= 0 || quantite.scale() > 3
				|| !estRepresentable(quantite, STOCK_MAXIMUM)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La quantité reçue doit être supérieure à zéro et comporter au plus 3 décimales.");
		}
		if ("PIECE".equals(uniteMesure) && quantite.stripTrailingZeros().scale() > 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Un article vendu à la pièce nécessite une quantité entière.");
		}
		if (nouveauPrixAchat != null && (nouveauPrixAchat.signum() < 0 || nouveauPrixAchat.scale() > 2
				|| !estRepresentable(nouveauPrixAchat, PRIX_MAXIMUM))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Le prix d’achat doit être positif ou nul et comporter au plus 2 décimales.");
		}
		if (fournisseur != null && fournisseur.length() > 200) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le fournisseur ne peut pas dépasser 200 caractères.");
		}
		if (produitRepository.existeParDesignation(designation)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Cet article existe déjà. Sélectionnez-le dans la liste des articles existants.");
		}

		Integer idProduit = produitRepository.ajouter(designation, prix, BigDecimal.ZERO, uniteMesure);
		ProduitStock produit = new ProduitStock(idProduit, designation, BigDecimal.ZERO, uniteMesure, null);
		stockRepository.ajouterApprovisionnement(produit, quantite, fournisseur, nouveauPrixAchat);
		return idProduit;
	}

	private List<LigneApprovisionnementRequest> validerEnveloppe(ApprovisionnementRequest request) {
		if (request == null || request.lignes() == null || request.lignes().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ajoutez au moins un article à l’approvisionnement.");
		}
		if (request.lignes().size() > MAXIMUM_LIGNES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Un approvisionnement ne peut pas dépasser " + MAXIMUM_LIGNES + " articles.");
		}
		return request.lignes();
	}

	private ApercuApprovisionnement verifier(List<LigneApprovisionnementRequest> lignes, boolean verrouiller) {
		Map<Integer, ProduitStock> produits = chargerProduits(lignes, verrouiller);
		Map<Integer, Integer> occurrences = new HashMap<>();
		for (LigneApprovisionnementRequest ligne : lignes) {
			if (ligne != null && ligne.idProduit() != null) {
				occurrences.merge(ligne.idProduit(), 1, Integer::sum);
			}
		}

		List<LigneApercuApprovisionnement> resultat = new ArrayList<>();
		for (int index = 0; index < lignes.size(); index++) {
			LigneApprovisionnementRequest ligne = lignes.get(index);
			List<String> erreurs = new ArrayList<>();
			if (ligne == null) {
				erreurs.add("La ligne est vide.");
				resultat.add(new LigneApercuApprovisionnement(
						index + 1, null, null, null, null, null, null, null, null, null, erreurs));
				continue;
			}

			ProduitStock produit = ligne.idProduit() == null ? null : produits.get(ligne.idProduit());
			if (ligne.idProduit() == null || produit == null) {
				erreurs.add("Article inconnu ou non sélectionné. Seuls les articles existants sont acceptés.");
			}
			if (ligne.idProduit() != null && occurrences.getOrDefault(ligne.idProduit(), 0) > 1) {
				erreurs.add("Cet article apparaît plusieurs fois. Regroupez ses quantités sur une seule ligne.");
			}
			if (produit != null && ligne.designation() != null && !ligne.designation().isBlank()
					&& !normaliser(ligne.designation()).equals(normaliser(produit.designation()))) {
				erreurs.add("La désignation ne correspond plus à l’article sélectionné.");
			}
			if (produit != null && !"KG".equals(produit.uniteMesure()) && !"PIECE".equals(produit.uniteMesure())) {
				erreurs.add("L’unité de mesure de cet article n’est pas configurée.");
			}

			BigDecimal quantite = ligne.quantite();
			if (quantite == null || quantite.signum() <= 0) {
				erreurs.add("La quantité doit être supérieure à zéro.");
			} else if (quantite.scale() > 3 || !estRepresentable(quantite, STOCK_MAXIMUM)) {
				erreurs.add("La quantité dépasse la précision autorisée (3 décimales).");
			} else if (produit != null && "PIECE".equals(produit.uniteMesure())
					&& quantite.stripTrailingZeros().scale() > 0) {
				erreurs.add("Un article vendu à la pièce nécessite une quantité entière.");
			}

			BigDecimal nouveauPrix = ligne.nouveauPrixAchat();
			if (nouveauPrix != null && (nouveauPrix.signum() < 0 || nouveauPrix.scale() > 2
					|| !estRepresentable(nouveauPrix, PRIX_MAXIMUM))) {
				erreurs.add("Le nouveau prix d’achat doit être positif ou nul et comporter au plus 2 décimales.");
			}

			String fournisseur = ligne.fournisseur() == null || ligne.fournisseur().isBlank()
					? null
					: ligne.fournisseur().trim();
			if (fournisseur != null && fournisseur.length() > 200) {
				erreurs.add("Le fournisseur ne peut pas dépasser 200 caractères.");
			}

			BigDecimal stockActuel = produit == null ? null : produit.quantiteStock();
			BigDecimal stockApres = stockActuel;
			if (produit != null && quantite != null && quantite.signum() > 0
					&& quantite.scale() <= 3 && estRepresentable(quantite, STOCK_MAXIMUM)) {
				stockApres = stockActuel.add(quantite);
				if (!estRepresentable(stockApres, STOCK_MAXIMUM)) {
					erreurs.add("Le stock après entrée dépasse la capacité autorisée.");
					stockApres = null;
				}
			}
			BigDecimal prixAffiche = nouveauPrix != null && nouveauPrix.signum() >= 0
					&& nouveauPrix.scale() <= 2 && estRepresentable(nouveauPrix, PRIX_MAXIMUM)
					? nouveauPrix
					: produit == null ? null : produit.prixAchat();

			resultat.add(new LigneApercuApprovisionnement(
					index + 1,
					ligne.idProduit(),
					produit == null ? ligne.designation() : produit.designation(),
					produit == null ? null : produit.uniteMesure(),
					quantite,
					stockActuel,
					stockApres,
					produit == null ? null : produit.prixAchat(),
					prixAffiche,
					fournisseur,
					List.copyOf(erreurs)));
		}
		return new ApercuApprovisionnement(
				List.copyOf(resultat),
				resultat.stream().allMatch(LigneApercuApprovisionnement::valide));
	}

	private Map<Integer, ProduitStock> chargerProduits(List<LigneApprovisionnementRequest> lignes, boolean verrouiller) {
		Set<Integer> identifiants = new TreeSet<>();
		for (LigneApprovisionnementRequest ligne : lignes) {
			if (ligne != null && ligne.idProduit() != null && ligne.idProduit() > 0) {
				identifiants.add(ligne.idProduit());
			}
		}
		return stockRepository.chargerProduits(identifiants, verrouiller);
	}

	private boolean estRepresentable(BigDecimal valeur, BigDecimal maximum) {
		return valeur.compareTo(maximum) <= 0;
	}

	private String normaliser(String valeur) {
		return Normalizer.normalize(valeur, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.replace("œ", "oe")
				.replace("Œ", "oe")
				.trim()
				.toLowerCase(Locale.ROOT);
	}
}
