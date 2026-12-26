package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public class LigneVenteDto {
	private Integer idLigneVente;

	private Integer idVente;

	private Integer idProduit;

	private BigDecimal quantite;

	private BigDecimal prixTTC;

	private BigDecimal prixUnitaire;

	private BigDecimal montantLigne;

	private String uniteMesure;

	private String designationProduit;

	public LigneVenteDto() {
	}

	public Integer getIdLigneVente() {
		return idLigneVente;
	}

	public void setIdLigneVente(Integer idLigneVente) {
		this.idLigneVente = idLigneVente;
	}

	public Integer getIdVente() {
		return idVente;
	}

	public void setIdVente(Integer idVente) {
		this.idVente = idVente;
	}

	public Integer getIdProduit() {
		return idProduit;
	}

	public void setIdProduit(Integer idProduit) {
		this.idProduit = idProduit;
	}

	public BigDecimal getQuantite() {
		return quantite;
	}

	public void setQuantite(BigDecimal quantite) {
		this.quantite = quantite;
	}

	public BigDecimal getPrixTTC() {
		return prixTTC;
	}

	public void setPrixTTC(BigDecimal prixTTC) {
		this.prixTTC = prixTTC;
	}

	public BigDecimal getPrixUnitaire() {
		return prixUnitaire;
	}

	public void setPrixUnitaire(BigDecimal prixUnitaire) {
		this.prixUnitaire = prixUnitaire;
	}

	public BigDecimal getMontantLigne() {
		return montantLigne;
	}

	public void setMontantLigne(BigDecimal montantLigne) {
		this.montantLigne = montantLigne;
	}

	public String getUniteMesure() {
		return uniteMesure;
	}

	public void setUniteMesure(String uniteMesure) {
		this.uniteMesure = uniteMesure;
	}

	public String getDesignationProduit() {
		return designationProduit;
	}

	public void setDesignationProduit(String designationProduit) {
		this.designationProduit = designationProduit;
	}
}
