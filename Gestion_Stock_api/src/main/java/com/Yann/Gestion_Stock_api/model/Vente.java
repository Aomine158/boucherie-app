package com.Yann.Gestion_Stock_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "Vente")
public class Vente {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "IdVente")
	private Integer idVente;

	@Column(name = "DateVente")
	private LocalDateTime dateVente;

	@Column(name = "QuantiteVente")
	private Integer quantiteVente;

	@Column(name = "MontantTotal")
	private BigDecimal montantTotal;

	@Column(name = "MontantRecu")
	private BigDecimal montantRecu;

	@Column(name = "MonnaieRendue")
	private BigDecimal monnaieRendue;

	@Column(name = "Client")
	private String client;

	@Column(name = "Caissier")
	private String caissier;

	@Column(name = "ModePaiement")
	private String modePaiement;

	@Column(name = "Statut")
	private String statut;

	public Vente() {
	}

	public Integer getIdVente() {
		return idVente;
	}

	public void setIdVente(Integer idVente) {
		this.idVente = idVente;
	}

	public LocalDateTime getDateVente() {
		return dateVente;
	}

	public void setDateVente(LocalDateTime dateVente) {
		this.dateVente = dateVente;
	}

	public Integer getQuantiteVente() {
		return quantiteVente;
	}

	public void setQuantiteVente(Integer quantiteVente) {
		this.quantiteVente = quantiteVente;
	}

	public BigDecimal getMontantTotal() {
		return montantTotal;
	}

	public void setMontantTotal(BigDecimal montantTotal) {
		this.montantTotal = montantTotal;
	}

	public BigDecimal getMontantRecu() {
		return montantRecu;
	}

	public void setMontantRecu(BigDecimal montantRecu) {
		this.montantRecu = montantRecu;
	}

	public BigDecimal getMonnaieRendue() {
		return monnaieRendue;
	}

	public void setMonnaieRendue(BigDecimal monnaieRendue) {
		this.monnaieRendue = monnaieRendue;
	}

	public String getClient() {
		return client;
	}

	public void setClient(String client) {
		this.client = client;
	}

	public String getCaissier() {
		return caissier;
	}

	public void setCaissier(String caissier) {
		this.caissier = caissier;
	}

	public String getModePaiement() {
		return modePaiement;
	}

	public void setModePaiement(String modePaiement) {
		this.modePaiement = modePaiement;
	}

	public String getStatut() {
		return statut;
	}

	public void setStatut(String statut) {
		this.statut = statut;
	}
}
