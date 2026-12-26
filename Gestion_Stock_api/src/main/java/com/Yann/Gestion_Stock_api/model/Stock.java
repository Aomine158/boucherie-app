package com.Yann.Gestion_Stock_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "Stock")
public class Stock {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "IdStock")
	private Integer idStock;

	@Column(name = "IdProduit")
	private Integer idProduit;

	@Column(name = "Quantite")
	private BigDecimal quantite;

	@Column(name = "DateEntree")
	private LocalDate dateEntree;

	@Column(name = "DesignationProduit")
	private String designationProduit;

	@Column(name = "UniteMesure")
	private String uniteMesure;

	@Column(name = "Fournisseur")
	private String fournisseur;

	@Column(name = "AncienPrixAchat")
	private BigDecimal ancienPrixAchat;

	@Column(name = "NouveauPrixAchat")
	private BigDecimal nouveauPrixAchat;

	public Stock() {
	}

	public Integer getIdStock() {
		return idStock;
	}

	public void setIdStock(Integer idStock) {
		this.idStock = idStock;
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

	public LocalDate getDateEntree() {
		return dateEntree;
	}

	public void setDateEntree(LocalDate dateEntree) {
		this.dateEntree = dateEntree;
	}

	public String getDesignationProduit() {
		return designationProduit;
	}

	public void setDesignationProduit(String designationProduit) {
		this.designationProduit = designationProduit;
	}

	public String getUniteMesure() {
		return uniteMesure;
	}

	public void setUniteMesure(String uniteMesure) {
		this.uniteMesure = uniteMesure;
	}

	public String getFournisseur() {
		return fournisseur;
	}

	public void setFournisseur(String fournisseur) {
		this.fournisseur = fournisseur;
	}

	public BigDecimal getAncienPrixAchat() {
		return ancienPrixAchat;
	}

	public void setAncienPrixAchat(BigDecimal ancienPrixAchat) {
		this.ancienPrixAchat = ancienPrixAchat;
	}

	public BigDecimal getNouveauPrixAchat() {
		return nouveauPrixAchat;
	}

	public void setNouveauPrixAchat(BigDecimal nouveauPrixAchat) {
		this.nouveauPrixAchat = nouveauPrixAchat;
	}
}
