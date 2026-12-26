package com.Yann.Gestion_Stock_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "LigneVente")
public class LigneVente {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "IdLigneVente")
	private Integer idLigneVente;

	@Column(name = "IdVente")
	private Integer idVente;

	@Column(name = "IdProduit")
	private Integer idProduit;

	@Column(name = "Quantite")
	private BigDecimal quantite;

	@Column(name = "PrixTTC")
	private BigDecimal prixTTC;

	@Column(name = "PrixUnitaire")
	private BigDecimal prixUnitaire;

	@Column(name = "PrixAchatUnitaire")
	private BigDecimal prixAchatUnitaire;

	@Column(name = "MontantLigne")
	private BigDecimal montantLigne;

	@Column(name = "UniteMesure")
	private String uniteMesure;

	@Column(name = "DesignationProduit")
	private String designationProduit;

	public LigneVente() {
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

	public BigDecimal getPrixAchatUnitaire() {
		return prixAchatUnitaire;
	}

	public void setPrixAchatUnitaire(BigDecimal prixAchatUnitaire) {
		this.prixAchatUnitaire = prixAchatUnitaire;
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
