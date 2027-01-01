package com.Yann.Gestion_Stock_api.service;

import com.Yann.Gestion_Stock_api.repository.ProduitRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ProduitService {
	private final ProduitRepository produitRepository;

	public ProduitService(ProduitRepository produitRepository) {
		this.produitRepository = produitRepository;
	}

	public List<Map<String, Object>> lister() {
		return produitRepository.lister();
	}

	public List<Map<String, Object>> rechercher(String designation, BigDecimal prixMin, BigDecimal prixMax) {
		return produitRepository.rechercher(designation, prixMin, prixMax);
	}

	public List<Map<String, Object>> commandes(String saisie) {
		return produitRepository.commandes(saisie);
	}

	public List<Map<String, Object>> livres() {
		return produitRepository.livres();
	}

	public List<Map<String, Object>> nonCommandes() {
		return produitRepository.nonCommandes();
	}

	public Integer ajouter(String designation, BigDecimal prix, BigDecimal quantiteStock, String uniteMesure) {
		if (uniteMesure == null) {
			uniteMesure = "PIECE";
		}
		designation = designation == null ? null : designation.trim();
		validerProduit(designation, prix);
		validerMesures(quantiteStock, uniteMesure);
		if ("PIECE".equals(uniteMesure) && quantiteStock.stripTrailingZeros().scale() > 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le stock vendu à la pièce doit être un entier.");
		}
		if (produitRepository.existeParDesignation(designation)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Cet article existe déjà. Sélectionnez-le dans la liste des articles existants.");
		}
		return produitRepository.ajouter(designation, prix, quantiteStock, uniteMesure);
	}

	@Transactional
	public void modifier(Integer id, String designation, BigDecimal prix, String uniteMesure) {
		validerProduit(designation, prix);
		if (uniteMesure != null && !"KG".equals(uniteMesure) && !"PIECE".equals(uniteMesure)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L’unité de mesure est invalide.");
		}
		int modifie = produitRepository.modifier(id, designation, prix, uniteMesure);
		if (modifie == 0) {
			if (!produitRepository.existe(id)) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Produit introuvable.");
			}
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Le stock doit être à zéro avant de changer l’unité de mesure.");
		}
	}

	public void supprimer(Integer id) {
		produitRepository.supprimer(id);
	}

	private void validerMesures(BigDecimal quantiteStock, String uniteMesure) {
		if (quantiteStock == null || quantiteStock.signum() < 0
				|| quantiteStock.scale() > 3 || uniteMesure == null
				|| (!"KG".equals(uniteMesure) && !"PIECE".equals(uniteMesure))) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le stock et l’unité de mesure sont invalides.");
		}
	}

	private void validerProduit(String designation, BigDecimal prix) {
		if (designation == null || designation.isBlank() || prix == null || prix.signum() < 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La désignation et un prix positif ou nul sont requis.");
		}
	}

}
